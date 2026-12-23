package core_services.replay;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

public final class ReplayTimeline {

    private ReplayTimeline() {
    }

    /** All events of a race, ordered by the time they happened. Events without a timestamp cannot be placed and are skipped. */
    public static List<TimedEvent> build(List<LapEvent> laps, List<PitEvent> pits, List<WeatherEvent> weather) {
        List<TimedEvent> events = new ArrayList<>();
        for (LapEvent lap : laps) {
            if (lap.completedAt() != null) {
                events.add(new TimedEvent(lap.completedAt().toInstant(), lap));
            }
        }
        for (PitEvent pit : pits) {
            if (pit.occurredAt() != null) {
                events.add(new TimedEvent(pit.occurredAt().toInstant(), pit));
            }
        }
        for (WeatherEvent reading : weather) {
            if (reading.recordedAt() != null) {
                events.add(new TimedEvent(reading.recordedAt().toInstant(), reading));
            }
        }
        events.sort(Comparator.comparing(TimedEvent::at));
        return events;
    }

    /** How long to wait (real milliseconds) before publishing an event, given how much real time has already passed. */
    public static long wallDelayMillis(Instant eventTime, Instant raceStart, int speed, long elapsedWallMillis) {
        long raceMillis = Duration.between(raceStart, eventTime).toMillis();
        long dueWallMillis = raceMillis / speed;
        return Math.max(0, dueWallMillis - elapsedWallMillis);
    }
}