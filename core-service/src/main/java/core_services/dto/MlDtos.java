package core_services.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class MlDtos {

    private MlDtos() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MlStrategyRequest(
            @JsonProperty("session_key") Integer sessionKey,
            @JsonProperty("driver_number") Integer driverNumber,
            @JsonProperty("lap_number") Integer lapNumber,
            @JsonProperty("total_laps") Integer totalLaps,
            @JsonProperty("compound") String compound,
            @JsonProperty("tyre_age") Integer tyreAge,
            @JsonProperty("track_temperature") Double trackTemperature,
            @JsonProperty("stop_required") Boolean stopRequired,
            @JsonProperty("pit_loss_s") Double pitLossSeconds) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MlPlanOption(
            @JsonProperty("pit_lap") Integer pitLap,
            @JsonProperty("compound") String compound,
            @JsonProperty("delta_vs_best_s") Double deltaVsBestSeconds) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MlStrategyResponse(
            @JsonProperty("pit_recommended") Boolean pitRecommended,
            @JsonProperty("recommended_lap") Integer recommendedLap,
            @JsonProperty("recommended_compound") String recommendedCompound,
            @JsonProperty("estimated_degradation_s_per_lap") Double degradationSecondsPerLap,
            @JsonProperty("options") List<MlPlanOption> options,
            @JsonProperty("model_version") String modelVersion,
            @JsonProperty("model_mae_s") Double modelMaeSeconds) {
    }
}