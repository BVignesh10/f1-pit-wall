package core_services.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import core_services.entity.Driver;
import core_services.entity.Lap;
import core_services.entity.PitStop;
import core_services.entity.RaceSession;
import core_services.entity.Stint;
import core_services.entity.WeatherReading;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record SessionResponse(Integer sessionKey, Integer meetingKey, String sessionName,
            String circuitShortName, String countryName, String location, Integer year,
            OffsetDateTime dateStart, OffsetDateTime dateEnd) {

        public static SessionResponse from(RaceSession s) {
            return new SessionResponse(s.getSessionKey(), s.getMeetingKey(), s.getSessionName(),
                    s.getCircuitShortName(), s.getCountryName(), s.getLocation(), s.getYear(),
                    s.getDateStart(), s.getDateEnd());
        }
    }

    public record DriverResponse(Integer driverNumber, String nameAcronym, String fullName,
            String teamName, String teamColour) {

        public static DriverResponse from(Driver d) {
            return new DriverResponse(d.getDriverNumber(), d.getNameAcronym(), d.getFullName(),
                    d.getTeamName(), d.getTeamColour());
        }
    }

    public record LapResponse(Integer driverNumber, Integer lapNumber, BigDecimal lapDuration,
            BigDecimal durationSector1, BigDecimal durationSector2, BigDecimal durationSector3,
            Boolean pitOutLap) {

        public static LapResponse from(Lap l) {
            return new LapResponse(l.getDriverNumber(), l.getLapNumber(), l.getLapDuration(),
                    l.getDurationSector1(), l.getDurationSector2(), l.getDurationSector3(),
                    l.getPitOutLap());
        }
    }

    public record StintResponse(Integer driverNumber, Integer stintNumber, String compound,
            Integer lapStart, Integer lapEnd, Integer tyreAgeAtStart) {

        public static StintResponse from(Stint s) {
            return new StintResponse(s.getDriverNumber(), s.getStintNumber(), s.getCompound(),
                    s.getLapStart(), s.getLapEnd(), s.getTyreAgeAtStart());
        }
    }

    public record PitStopResponse(Integer driverNumber, Integer lapNumber, BigDecimal pitDuration,
            OffsetDateTime pitTime) {

        public static PitStopResponse from(PitStop p) {
            return new PitStopResponse(p.getDriverNumber(), p.getLapNumber(), p.getPitDuration(),
                    p.getPitTime());
        }
    }

    public record WeatherResponse(OffsetDateTime recordedAt, Double airTemperature,
            Double trackTemperature, Double humidity, Double pressure, Double windSpeed,
            Integer windDirection, Integer rainfall) {

        public static WeatherResponse from(WeatherReading w) {
            return new WeatherResponse(w.getRecordedAt(), w.getAirTemperature(),
                    w.getTrackTemperature(), w.getHumidity(), w.getPressure(), w.getWindSpeed(),
                    w.getWindDirection(), w.getRainfall());
        }
    }
}