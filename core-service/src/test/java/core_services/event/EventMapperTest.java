package core_services.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import core_services.entity.Lap;
import core_services.event.RaceEvents.LapEvent;

class EventMapperTest {

    @Test
    void driverKeyCombinesSessionAndDriver() {
        assertEquals("9912:1", EventMapper.driverKey(9912, 1));
    }

    @Test
    void lapCompletionTimeIsStartPlusDuration() {
        Lap lap = new Lap();
        lap.setSessionKey(9912);
        lap.setDriverNumber(1);
        lap.setLapNumber(3);
        lap.setLapDuration(new BigDecimal("82.5"));
        lap.setDateStart(OffsetDateTime.parse("2025-09-07T12:00:00Z"));

        LapEvent event = EventMapper.toLapEvent(lap);

        assertEquals(OffsetDateTime.parse("2025-09-07T12:01:22.500Z"), event.completedAt());
        assertEquals(3, event.lapNumber());
    }

    @Test
    void lapWithoutDurationHasNoCompletionTime() {
        Lap lap = new Lap();
        lap.setDateStart(OffsetDateTime.parse("2025-09-07T12:00:00Z"));

        assertNull(EventMapper.toLapEvent(lap).completedAt());
    }
}