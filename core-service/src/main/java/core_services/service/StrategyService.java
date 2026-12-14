package core_services.service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import core_services.client.MlClient;
import core_services.dto.MlDtos.MlStrategyRequest;
import core_services.dto.MlDtos.MlStrategyResponse;
import core_services.dto.StrategyDtos.StrategyOption;
import core_services.dto.StrategyDtos.StrategyRecommendation;
import core_services.entity.Lap;
import core_services.entity.PitStop;
import core_services.entity.Stint;
import core_services.entity.WeatherReading;
import core_services.exception.InvalidRequestException;
import core_services.exception.ResourceNotFoundException;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@Service
@Transactional(readOnly = true)
public class StrategyService {

    private static final Set<String> DRY_COMPOUNDS = Set.of("SOFT", "MEDIUM", "HARD");

    private final RaceSessionRepository sessionRepository;
    private final DriverRepository driverRepository;
    private final LapRepository lapRepository;
    private final StintRepository stintRepository;
    private final PitStopRepository pitStopRepository;
    private final WeatherReadingRepository weatherRepository;
    private final MlClient mlClient;

    public StrategyService(RaceSessionRepository sessionRepository,
            DriverRepository driverRepository,
            LapRepository lapRepository,
            StintRepository stintRepository,
            PitStopRepository pitStopRepository,
            WeatherReadingRepository weatherRepository,
            MlClient mlClient) {
        this.sessionRepository = sessionRepository;
        this.driverRepository = driverRepository;
        this.lapRepository = lapRepository;
        this.stintRepository = stintRepository;
        this.pitStopRepository = pitStopRepository;
        this.weatherRepository = weatherRepository;
        this.mlClient = mlClient;
    }

    public StrategyRecommendation recommend(Integer sessionKey, Integer driverNumber, int lap, Double pitLoss) {
        if (!sessionRepository.existsById(sessionKey)) {
            throw new ResourceNotFoundException("Session " + sessionKey + " not found");
        }
        if (!driverRepository.existsBySessionKeyAndDriverNumber(sessionKey, driverNumber)) {
            throw new ResourceNotFoundException(
                    "Driver " + driverNumber + " not found in session " + sessionKey);
        }

        Integer totalLaps = lapRepository.findMaxLapNumber(sessionKey);
        if (totalLaps == null) {
            throw new ResourceNotFoundException("No laps found for session " + sessionKey);
        }
        if (lap > totalLaps) {
            throw new InvalidRequestException(
                    "Lap " + lap + " is after the end of the race (" + totalLaps + " laps)");
        }

        List<Stint> stints = stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(sessionKey,
                driverNumber);
        Stint current = stints.stream()
                .filter(s -> covers(s, lap))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No tyre stint found for driver " + driverNumber + " on lap " + lap));

        String compound = current.getCompound();
        if (compound == null || !DRY_COMPOUNDS.contains(compound)) {
            throw new InvalidRequestException(
                    "Strategy supports dry compounds only, but the driver is on " + compound);
        }
        int tyreAge = (current.getTyreAgeAtStart() == null ? 0 : current.getTyreAgeAtStart())
                + (lap - current.getLapStart());

        long dryCompoundsUsed = stints.stream()
                .filter(s -> s.getLapStart() != null && s.getLapStart() <= lap)
                .map(Stint::getCompound)
                .filter(DRY_COMPOUNDS::contains)
                .distinct()
                .count();
        boolean stopRequired = dryCompoundsUsed < 2 && lap < totalLaps;

        double trackTemperature = trackTemperature(sessionKey, driverNumber, lap);

        MlStrategyResponse ml = mlClient.predictStrategy(new MlStrategyRequest(
                sessionKey, driverNumber, lap, totalLaps, compound, tyreAge,
                trackTemperature, stopRequired, pitLoss));

        Integer actualNextPitLap = pitStopRepository.findBySessionKeyOrderByLapNumber(sessionKey).stream()
                .filter(p -> driverNumber.equals(p.getDriverNumber())
                        && p.getLapNumber() != null && p.getLapNumber() >= lap)
                .map(PitStop::getLapNumber)
                .findFirst()
                .orElse(null);

        List<StrategyOption> options = ml.options() == null ? List.of()
                : ml.options().stream()
                        .map(o -> new StrategyOption(o.pitLap(), o.compound(), o.deltaVsBestSeconds()))
                        .toList();

        return new StrategyRecommendation(sessionKey, driverNumber, lap, totalLaps, compound, tyreAge,
                trackTemperature, stopRequired, ml.pitRecommended(), ml.recommendedLap(),
                ml.recommendedCompound(), ml.degradationSecondsPerLap(), options, actualNextPitLap,
                ml.modelVersion(), ml.modelMaeSeconds());
    }

    private boolean covers(Stint stint, int lap) {
        return stint.getLapStart() != null && stint.getLapStart() <= lap
                && (stint.getLapEnd() == null || lap <= stint.getLapEnd());
    }

    /** Track temperature at the moment of the lap (nearest weather reading), or the race average. */
    private double trackTemperature(Integer sessionKey, Integer driverNumber, int lap) {
        List<WeatherReading> readings = weatherRepository.findBySessionKeyOrderByRecordedAt(sessionKey).stream()
                .filter(w -> w.getTrackTemperature() != null && w.getRecordedAt() != null)
                .toList();
        if (readings.isEmpty()) {
            throw new InvalidRequestException("No weather data available for session " + sessionKey);
        }

        OffsetDateTime lapStart = lapRepository
                .findBySessionKeyAndDriverNumberAndLapNumber(sessionKey, driverNumber, lap)
                .map(Lap::getDateStart)
                .orElse(null);
        if (lapStart == null) {
            return readings.stream().mapToDouble(WeatherReading::getTrackTemperature).average().orElseThrow();
        }
        return readings.stream()
                .min(Comparator.comparingLong(w -> Math.abs(Duration.between(lapStart, w.getRecordedAt()).toMillis())))
                .orElseThrow()
                .getTrackTemperature();
    }
}