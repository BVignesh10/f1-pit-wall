package core_services.dto;

import java.math.BigDecimal;
import java.time.Instant;

public final class LiveDtos {

    private LiveDtos() {
    }

    public record LeaderboardEntry(
            int position,
            int driverNumber,
            String nameAcronym,
            String teamName,
            int lapsCompleted,
            Double gapToLeaderSeconds,
            int lapsBehind,
            BigDecimal lastLapTime,
            BigDecimal bestLapTime,
            int pitStops,
            Integer lastPitLap) {
    }

    public record LiveWeather(
            Instant recordedAt,
            Double airTemperature,
            Double trackTemperature,
            Double humidity,
            Double pressure,
            Double windSpeed,
            Integer windDirection,
            Integer rainfall) {
    }
}