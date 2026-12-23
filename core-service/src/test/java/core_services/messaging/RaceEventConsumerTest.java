package core_services.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;
import core_services.state.LiveStateService;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class RaceEventConsumerTest {

    @Mock
    private LiveStateService liveState;

    private RaceEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new RaceEventConsumer(liveState, JsonMapper.builder().build());
    }

    @Test
    void parsesALapMessage() {
        consumer.onLap("{\"sessionKey\":9912,\"driverNumber\":1,\"lapNumber\":2,\"lapDuration\":81.5,"
                + "\"sector1\":25.1,\"sector2\":30.2,\"sector3\":26.2,\"pitOutLap\":false,"
                + "\"startedAt\":\"2025-09-07T12:01:00Z\",\"completedAt\":\"2025-09-07T12:02:21.500Z\"}");

        ArgumentCaptor<LapEvent> captor = ArgumentCaptor.forClass(LapEvent.class);
        verify(liveState).applyLap(captor.capture());
        LapEvent event = captor.getValue();
        assertEquals(9912, event.sessionKey());
        assertEquals(1, event.driverNumber());
        assertEquals(2, event.lapNumber());
        assertEquals(0, event.lapDuration().compareTo(new BigDecimal("81.5")));
        assertEquals(Instant.parse("2025-09-07T12:02:21.500Z"), event.completedAt().toInstant());
    }

    @Test
    void parsesAPitMessage() {
        consumer.onPit("{\"sessionKey\":9912,\"driverNumber\":1,\"lapNumber\":20,\"pitDuration\":22.4,"
                + "\"occurredAt\":\"2025-09-07T12:30:00Z\"}");

        ArgumentCaptor<PitEvent> captor = ArgumentCaptor.forClass(PitEvent.class);
        verify(liveState).applyPit(captor.capture());
        assertEquals(20, captor.getValue().lapNumber());
        assertEquals(0, captor.getValue().pitDuration().compareTo(new BigDecimal("22.4")));
    }

    @Test
    void parsesTheRealWeatherMessageFromKafka() {
        consumer.onWeather("{\"sessionKey\":9912,\"recordedAt\":\"2025-09-07T12:06:03.272Z\",\"airTemperature\":26.0,"
                + "\"trackTemperature\":43.5,\"humidity\":44.0,\"pressure\":997.5,\"windSpeed\":2.5,"
                + "\"windDirection\":263,\"rainfall\":0}");

        ArgumentCaptor<WeatherEvent> captor = ArgumentCaptor.forClass(WeatherEvent.class);
        verify(liveState).applyWeather(captor.capture());
        assertEquals(9912, captor.getValue().sessionKey());
        assertEquals(43.5, captor.getValue().trackTemperature());
    }

    @Test
    void malformedMessageIsSkippedWithoutTouchingState() {
        consumer.onLap("this is not json");

        verifyNoInteractions(liveState);
    }
}