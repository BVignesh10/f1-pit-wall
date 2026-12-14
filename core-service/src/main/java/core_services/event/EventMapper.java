package core_services.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import core_services.entity.Lap;
import core_services.entity.PitStop;
import core_services.entity.WeatherReading;
import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

public final class EventMapper {

    private static final BigDecimal NANOS_PER_SECOND = BigDecimal.valueOf(1_000_000_000L);

    private EventMapper() {
    }

    /** Same driver always gets the same key, so Kafka keeps that driver's events in order. */
    public static String driverKey(Integer sessionKey, Integer driverNumber) {
        return sessionKey + ":" + driverNumber;
    }

    public static LapEvent toLapEvent(Lap lap) {
        OffsetDateTime completedAt = null;
        if (lap.getDateStart() != null && lap.getLapDuration() != null) {
            completedAt = lap.getDateStart()
                    .plusNanos(lap.getLapDuration().multiply(NANOS_PER_SECOND).longValue());
        }
        return new LapEvent(lap.getSessionKey(), lap.getDriverNumber(), lap.getLapNumber(),
                lap.getLapDuration(), lap.getDurationSector1(), lap.getDurationSector2(),
                lap.getDurationSector3(), lap.getPitOutLap(), lap.getDateStart(), completedAt);
    }

    public static PitEvent toPitEvent(PitStop pit) {
        return new PitEvent(pit.getSessionKey(), pit.getDriverNumber(), pit.getLapNumber(),
                pit.getPitDuration(), pit.getPitTime());
    }

    public static WeatherEvent toWeatherEvent(WeatherReading w) {
        return new WeatherEvent(w.getSessionKey(), w.getRecordedAt(), w.getAirTemperature(),
                w.getTrackTemperature(), w.getHumidity(), w.getPressure(), w.getWindSpeed(),
                w.getWindDirection(), w.getRainfall());
    }
}