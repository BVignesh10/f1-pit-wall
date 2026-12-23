package core_services.replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

class ReplayTimelineTest {

    private static final Instant START = Instant.parse("2025-01-01T12:00:00Z");

    @Test
    void sortsEventsByTimeAndSkipsEventsWithoutATimestamp() {
        LapEvent late = lap("2025-01-01T12:02:00Z");
        LapEvent early = lap("2025-01-01T12:01:00Z");
        LapEvent unplaceable = lap(null);
        PitEvent pit = new PitEvent(1, 1, 5, new BigDecimal("22.0"), OffsetDateTime.parse("2025-01-01T12:01:30Z"));
        WeatherEvent weather = new WeatherEvent(1, OffsetDateTime.parse("2025-01-01T11:59:00Z"),
                26.0, 40.0, 44.0, 997.5, 2.5, 263, 0);

        List<TimedEvent> timeline = ReplayTimeline.build(List.of(late, early, unplaceable), List.of(pit), List.of(weather));

        assertEquals(4, timeline.size());
        assertSame(weather, timeline.get(0).payload());
        assertSame(early, timeline.get(1).payload());
        assertSame(pit, timeline.get(2).payload());
        assertSame(late, timeline.get(3).payload());
    }

    @Test
    void delayIsRaceTimeDividedBySpeedMinusTimeAlreadyElapsed() {
        Instant event = START.plusSeconds(120);

        assertEquals(2000, ReplayTimeline.wallDelayMillis(event, START, 60, 0));
        assertEquals(1500, ReplayTimeline.wallDelayMillis(event, START, 60, 500));
    }

    @Test
    void noDelayWhenAlreadyDueOrBeforeTheRaceStart() {
        assertEquals(0, ReplayTimeline.wallDelayMillis(START.plusSeconds(120), START, 60, 5000));
        assertEquals(0, ReplayTimeline.wallDelayMillis(START.minusSeconds(60), START, 60, 0));
    }

    private LapEvent lap(String completedAt) {
        return new LapEvent(1, 1, 1, new BigDecimal("80"), null, null, null, false, null,
                completedAt == null ? null : OffsetDateTime.parse(completedAt));
    }
}