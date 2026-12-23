package core_services.replay;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import core_services.entity.RaceSession;
import core_services.event.EventMapper;
import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;
import core_services.exception.InvalidRequestException;
import core_services.exception.ResourceNotFoundException;
import core_services.messaging.RaceEventPublisher;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.WeatherReadingRepository;
import core_services.state.LiveStateStore;
import jakarta.annotation.PreDestroy;

@Service
public class ReplayService {

    private static final Logger log = LoggerFactory.getLogger(ReplayService.class);

    private final RaceSessionRepository sessionRepository;
    private final LapRepository lapRepository;
    private final PitStopRepository pitStopRepository;
    private final WeatherReadingRepository weatherRepository;
    private final RaceEventPublisher publisher;
    private final LiveStateStore liveState;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "race-replay");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicReference<Run> current = new AtomicReference<>();

    public ReplayService(RaceSessionRepository sessionRepository,
            LapRepository lapRepository,
            PitStopRepository pitStopRepository,
            WeatherReadingRepository weatherRepository,
            RaceEventPublisher publisher,
            LiveStateStore liveState) {
        this.sessionRepository = sessionRepository;
        this.lapRepository = lapRepository;
        this.pitStopRepository = pitStopRepository;
        this.weatherRepository = weatherRepository;
        this.publisher = publisher;
        this.liveState = liveState;
    }

    public synchronized ReplayStatus start(int sessionKey, int speed) {
        Run running = current.get();
        if (running != null && running.state == ReplayState.RUNNING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A replay is already running for session " + running.sessionKey + ". Stop it first.");
        }
        RaceSession session = sessionRepository.findById(sessionKey)
                .orElseThrow(() -> new ResourceNotFoundException("Session " + sessionKey + " not found"));

        List<LapEvent> laps = lapRepository.findBySessionKey(sessionKey).stream().map(EventMapper::toLapEvent).toList();
        List<PitEvent> pits = pitStopRepository.findBySessionKeyOrderByLapNumber(sessionKey).stream()
                .map(EventMapper::toPitEvent).toList();
        List<WeatherEvent> weather = weatherRepository.findBySessionKeyOrderByRecordedAt(sessionKey).stream()
                .map(EventMapper::toWeatherEvent).toList();

        List<TimedEvent> timeline = ReplayTimeline.build(laps, pits, weather);
        if (timeline.isEmpty()) {
            throw new InvalidRequestException("Session " + sessionKey + " has no events to replay");
        }

        // Events before the official start (early weather readings) are published immediately.
        Instant raceStart = session.getDateStart() != null ? session.getDateStart().toInstant() : timeline.get(0).at();

        liveState.clear(sessionKey);
        Run run = new Run(sessionKey, speed, timeline.size(), raceStart);
        current.set(run);
        run.future = executor.submit(() -> play(run, timeline));
        log.info("Replay started: session {} at {}x, {} events", sessionKey, speed, timeline.size());
        return run.status();
    }

    public synchronized ReplayStatus stop() {
        Run run = current.get();
        if (run == null || run.state != ReplayState.RUNNING) {
            throw new InvalidRequestException("No replay is running");
        }
        run.future.cancel(true);
        run.state = ReplayState.STOPPED;
        log.info("Replay stopped: session {}", run.sessionKey);
        return run.status();
    }

    public ReplayStatus status() {
        Run run = current.get();
        if (run == null) {
            return new ReplayStatus(ReplayState.IDLE, null, null, 0, 0, null);
        }
        return run.status();
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    private void play(Run run, List<TimedEvent> timeline) {
        long startNanos = System.nanoTime();
        try {
            for (TimedEvent event : timeline) {
                long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000;
                long wait = ReplayTimeline.wallDelayMillis(event.at(), run.raceStart, run.speed, elapsedMillis);
                if (wait > 0) {
                    Thread.sleep(wait);
                }
                send(event.payload());
                run.published.incrementAndGet();
                run.simulatedTime = event.at();
            }
            run.state = ReplayState.FINISHED;
            log.info("Replay finished: session {}, {} events", run.sessionKey, run.total);
        } catch (InterruptedException ex) {
            run.state = ReplayState.STOPPED;
            Thread.currentThread().interrupt();
        } catch (RuntimeException ex) {
            run.state = ReplayState.FAILED;
            log.error("Replay failed for session {}", run.sessionKey, ex);
        }
    }

    private void send(Object payload) {
        CompletableFuture<?> result = switch (payload) {
            case LapEvent event -> publisher.publishLap(event);
            case PitEvent event -> publisher.publishPit(event);
            case WeatherEvent event -> publisher.publishWeather(event);
            default -> throw new IllegalStateException("Unknown event type: " + payload);
        };
        result.whenComplete((ok, error) -> {
            if (error != null) {
                log.warn("Kafka publish failed during replay", error);
            }
        });
    }

    private static final class Run {
        final int sessionKey;
        final int speed;
        final int total;
        final Instant raceStart;
        final AtomicInteger published = new AtomicInteger();
        volatile ReplayState state = ReplayState.RUNNING;
        volatile Instant simulatedTime;
        volatile Future<?> future;

        Run(int sessionKey, int speed, int total, Instant raceStart) {
            this.sessionKey = sessionKey;
            this.speed = speed;
            this.total = total;
            this.raceStart = raceStart;
        }

        ReplayStatus status() {
            return new ReplayStatus(state, sessionKey, speed, total, published.get(),
                    simulatedTime == null ? raceStart : simulatedTime);
        }
    }
}