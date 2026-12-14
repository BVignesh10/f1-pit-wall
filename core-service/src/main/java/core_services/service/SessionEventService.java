package core_services.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import core_services.event.EventMapper;
import core_services.exception.ResourceNotFoundException;
import core_services.messaging.RaceEventPublisher;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.WeatherReadingRepository;

@Service
@Transactional(readOnly = true)
public class SessionEventService {

    private static final Logger log = LoggerFactory.getLogger(SessionEventService.class);

    private final RaceSessionRepository sessionRepository;
    private final LapRepository lapRepository;
    private final PitStopRepository pitStopRepository;
    private final WeatherReadingRepository weatherRepository;
    private final RaceEventPublisher publisher;

    public SessionEventService(RaceSessionRepository sessionRepository,
            LapRepository lapRepository,
            PitStopRepository pitStopRepository,
            WeatherReadingRepository weatherRepository,
            RaceEventPublisher publisher) {
        this.sessionRepository = sessionRepository;
        this.lapRepository = lapRepository;
        this.pitStopRepository = pitStopRepository;
        this.weatherRepository = weatherRepository;
        this.publisher = publisher;
    }

    /** Publishes every stored event of a session at once (no timing). Replay with real timing comes later. */
    public Map<String, Object> publishSession(Integer sessionKey) {
        if (!sessionRepository.existsById(sessionKey)) {
            throw new ResourceNotFoundException("Session " + sessionKey + " not found");
        }

        List<CompletableFuture<?>> futures = new ArrayList<>();
        int laps = 0;
        int pitStops = 0;
        int weather = 0;
        try {
            for (var lap : lapRepository.findBySessionKey(sessionKey)) {
                futures.add(publisher.publishLap(EventMapper.toLapEvent(lap)));
                laps++;
            }
            for (var pit : pitStopRepository.findBySessionKeyOrderByLapNumber(sessionKey)) {
                futures.add(publisher.publishPit(EventMapper.toPitEvent(pit)));
                pitStops++;
            }
            for (var reading : weatherRepository.findBySessionKeyOrderByRecordedAt(sessionKey)) {
                futures.add(publisher.publishWeather(EventMapper.toWeatherEvent(reading)));
                weather++;
            }
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(30, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable(ex);
        } catch (ExecutionException | TimeoutException | RuntimeException ex) {
            throw unavailable(ex);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionKey", sessionKey);
        result.put("laps", laps);
        result.put("pitStops", pitStops);
        result.put("weather", weather);
        log.info("Published session {} to Kafka: {}", sessionKey, result);
        return result;
    }

    private ResponseStatusException unavailable(Exception cause) {
        log.warn("Publishing to Kafka failed", cause);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "The event stream (Kafka) is currently unavailable. Please try again later.", cause);
    }
}