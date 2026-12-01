package core_services.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class OpenF1Dtos {

    private OpenF1Dtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SessionDto(
            @JsonProperty("session_key") Integer sessionKey,
            @JsonProperty("meeting_key") Integer meetingKey,
            @JsonProperty("session_name") String sessionName,
            @JsonProperty("session_type") String sessionType,
            @JsonProperty("circuit_short_name") String circuitShortName,
            @JsonProperty("country_name") String countryName,
            @JsonProperty("location") String location,
            @JsonProperty("year") Integer year,
            @JsonProperty("date_start") OffsetDateTime dateStart,
            @JsonProperty("date_end") OffsetDateTime dateEnd) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DriverDto(
            @JsonProperty("driver_number") Integer driverNumber,
            @JsonProperty("name_acronym") String nameAcronym,
            @JsonProperty("full_name") String fullName,
            @JsonProperty("team_name") String teamName,
            @JsonProperty("team_colour") String teamColour) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LapDto(
            @JsonProperty("driver_number") Integer driverNumber,
            @JsonProperty("lap_number") Integer lapNumber,
            @JsonProperty("lap_duration") BigDecimal lapDuration,
            @JsonProperty("duration_sector_1") BigDecimal durationSector1,
            @JsonProperty("duration_sector_2") BigDecimal durationSector2,
            @JsonProperty("duration_sector_3") BigDecimal durationSector3,
            @JsonProperty("is_pit_out_lap") Boolean isPitOutLap,
            @JsonProperty("date_start") OffsetDateTime dateStart) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StintDto(
            @JsonProperty("driver_number") Integer driverNumber,
            @JsonProperty("stint_number") Integer stintNumber,
            @JsonProperty("compound") String compound,
            @JsonProperty("lap_start") Integer lapStart,
            @JsonProperty("lap_end") Integer lapEnd,
            @JsonProperty("tyre_age_at_start") Integer tyreAgeAtStart) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PitDto(
            @JsonProperty("driver_number") Integer driverNumber,
            @JsonProperty("lap_number") Integer lapNumber,
            @JsonProperty("pit_duration") BigDecimal pitDuration,
            @JsonProperty("date") OffsetDateTime date) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WeatherDto(
            @JsonProperty("date") OffsetDateTime date,
            @JsonProperty("air_temperature") Double airTemperature,
            @JsonProperty("track_temperature") Double trackTemperature,
            @JsonProperty("humidity") Double humidity,
            @JsonProperty("pressure") Double pressure,
            @JsonProperty("wind_speed") Double windSpeed,
            @JsonProperty("wind_direction") Integer windDirection,
            @JsonProperty("rainfall") Integer rainfall) {
    }
}