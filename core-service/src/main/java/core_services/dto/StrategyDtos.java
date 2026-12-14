package core_services.dto;

import java.util.List;

public final class StrategyDtos {

    private StrategyDtos() {
    }

    public record StrategyOption(Integer pitLap, String compound, Double deltaVsBestSeconds) {
    }

    public record StrategyRecommendation(
            Integer sessionKey,
            Integer driverNumber,
            Integer lap,
            Integer totalLaps,
            String currentCompound,
            Integer tyreAge,
            Double trackTemperature,
            Boolean stopRequired,
            Boolean pitRecommended,
            Integer recommendedLap,
            String recommendedCompound,
            Double degradationSecondsPerLap,
            List<StrategyOption> options,
            Integer actualNextPitLap,
            String modelVersion,
            Double modelMaeSeconds) {
    }
}