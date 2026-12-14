package core_services.messaging;

import java.util.concurrent.CompletableFuture;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import core_services.event.EventMapper;
import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

@Component
public class RaceEventPublisher {

    public static final String LAP_TOPIC = "lap-events";
    public static final String PIT_TOPIC = "pit-events";
    public static final String WEATHER_TOPIC = "weather-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public RaceEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, Object>> publishLap(LapEvent event) {
        return kafkaTemplate.send(LAP_TOPIC, EventMapper.driverKey(event.sessionKey(), event.driverNumber()), event);
    }

    public CompletableFuture<SendResult<String, Object>> publishPit(PitEvent event) {
        return kafkaTemplate.send(PIT_TOPIC, EventMapper.driverKey(event.sessionKey(), event.driverNumber()), event);
    }

    public CompletableFuture<SendResult<String, Object>> publishWeather(WeatherEvent event) {
        return kafkaTemplate.send(WEATHER_TOPIC, String.valueOf(event.sessionKey()), event);
    }
}