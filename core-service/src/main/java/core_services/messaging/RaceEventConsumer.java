package core_services.messaging;

import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;
import core_services.state.LiveStateService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class RaceEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(RaceEventConsumer.class);

    private final LiveStateService liveState;
    private final JsonMapper jsonMapper;
    private final AtomicInteger laps = new AtomicInteger();
    private final AtomicInteger pits = new AtomicInteger();
    private final AtomicInteger weather = new AtomicInteger();

    public RaceEventConsumer(LiveStateService liveState, JsonMapper jsonMapper) {
        this.liveState = liveState;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = RaceEventPublisher.LAP_TOPIC)
    public void onLap(String payload) {
        LapEvent event = parse(payload, LapEvent.class);
        if (event == null) {
            return;
        }
        int n = laps.incrementAndGet();
        if (n <= 3 || n % 500 == 0) {
            log.info("LAP EVENT #{}: {}", n, event);
        }
        liveState.applyLap(event);
    }

    @KafkaListener(topics = RaceEventPublisher.PIT_TOPIC)
    public void onPit(String payload) {
        PitEvent event = parse(payload, PitEvent.class);
        if (event == null) {
            return;
        }
        int n = pits.incrementAndGet();
        if (n <= 3 || n % 20 == 0) {
            log.info("PIT EVENT #{}: {}", n, event);
        }
        liveState.applyPit(event);
    }

    @KafkaListener(topics = RaceEventPublisher.WEATHER_TOPIC)
    public void onWeather(String payload) {
        WeatherEvent event = parse(payload, WeatherEvent.class);
        if (event == null) {
            return;
        }
        int n = weather.incrementAndGet();
        if (n <= 3 || n % 100 == 0) {
            log.info("WEATHER EVENT #{}: {}", n, event);
        }
        liveState.applyWeather(event);
    }

    /** A malformed message is logged with its payload and skipped, so one bad message never blocks the stream. */
    private <T> T parse(String payload, Class<T> type) {
        try {
            return jsonMapper.readValue(payload, type);
        } catch (JacksonException ex) {
            log.error("Skipping malformed {} message: {}", type.getSimpleName(), payload, ex);
            return null;
        }
    }
}