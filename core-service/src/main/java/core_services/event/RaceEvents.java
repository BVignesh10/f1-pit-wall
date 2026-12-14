package core_services.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class RaceEvents {

    private RaceEvents() {
    }

    public record LapEvent(Integer sessionKey, Integer driverNumber, Integer lapNumber,
            BigDecimal lapDuration, BigDecimal sector1, BigDecimal sector2, BigDecimal sector3,
            Boolean pitOutLap, OffsetDateTime startedAt, OffsetDateTime completedAt) {
    }

    public record PitEvent(Integer sessionKey, Integer driverNumber, Integer lapNumber,
            BigDecimal pitDuration, OffsetDateTime occurredAt) {
    }

    public record WeatherEvent(Integer sessionKey, OffsetDateTime recordedAt, Double airTemperature,
            Double trackTemperature, Double humidity, Double pressure, Double windSpeed,
            Integer windDirection, Integer rainfall) {
    }
}