package core_services.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import core_services.dto.ApiDtos.DriverResponse;
import core_services.dto.ApiDtos.LapResponse;
import core_services.dto.ApiDtos.PitStopResponse;
import core_services.dto.ApiDtos.SessionResponse;
import core_services.dto.ApiDtos.StintResponse;
import core_services.dto.ApiDtos.WeatherResponse;
import core_services.dto.PageResponse;
import core_services.entity.Driver;
import core_services.exception.ResourceNotFoundException;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@Service
@Transactional(readOnly = true)
public class RaceDataService {

    private final RaceSessionRepository sessionRepository;
    private final DriverRepository driverRepository;
    private final LapRepository lapRepository;
    private final StintRepository stintRepository;
    private final PitStopRepository pitStopRepository;
    private final WeatherReadingRepository weatherRepository;

    public RaceDataService(RaceSessionRepository sessionRepository,
            DriverRepository driverRepository,
            LapRepository lapRepository,
            StintRepository stintRepository,
            PitStopRepository pitStopRepository,
            WeatherReadingRepository weatherRepository) {
        this.sessionRepository = sessionRepository;
        this.driverRepository = driverRepository;
        this.lapRepository = lapRepository;
        this.stintRepository = stintRepository;
        this.pitStopRepository = pitStopRepository;
        this.weatherRepository = weatherRepository;
    }

    public List<SessionResponse> getSessions(Integer year) {
        var sessions = (year == null)
                ? sessionRepository.findAllByOrderByDateStart()
                : sessionRepository.findByYearOrderByDateStart(year);
        return sessions.stream().map(SessionResponse::from).toList();
    }

    public SessionResponse getSession(Integer sessionKey) {
        return sessionRepository.findById(sessionKey)
                .map(SessionResponse::from)
                .orElseThrow(() -> sessionNotFound(sessionKey));
    }

    public List<DriverResponse> getDrivers(Integer sessionKey) {
        requireSession(sessionKey);
        return driverRepository.findBySessionKey(sessionKey).stream()
                .sorted(Comparator.comparing(Driver::getDriverNumber))
                .map(DriverResponse::from)
                .toList();
    }

    public List<LapResponse> getLaps(Integer sessionKey, Integer driverNumber) {
        requireDriver(sessionKey, driverNumber);
        return lapRepository.findBySessionKeyAndDriverNumberOrderByLapNumber(sessionKey, driverNumber)
                .stream().map(LapResponse::from).toList();
    }

    public PageResponse<LapResponse> getLapsPage(Integer sessionKey, Integer driverNumber, int page, int size) {
        requireDriver(sessionKey, driverNumber);
        Pageable pageable = PageRequest.of(page, size, Sort.by("lapNumber"));
        return PageResponse.from(
                lapRepository.findBySessionKeyAndDriverNumber(sessionKey, driverNumber, pageable)
                        .map(LapResponse::from));
    }

    public List<StintResponse> getStints(Integer sessionKey, Integer driverNumber) {
        requireDriver(sessionKey, driverNumber);
        return stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(sessionKey, driverNumber)
                .stream().map(StintResponse::from).toList();
    }

    public List<StintResponse> getAllStints(Integer sessionKey) {
        requireSession(sessionKey);
        return stintRepository.findBySessionKeyOrderByDriverNumberAscStintNumberAsc(sessionKey)
                .stream().map(StintResponse::from).toList();
    }

    public List<PitStopResponse> getPitStops(Integer sessionKey) {
        requireSession(sessionKey);
        return pitStopRepository.findBySessionKeyOrderByLapNumber(sessionKey)
                .stream().map(PitStopResponse::from).toList();
    }

    public List<WeatherResponse> getWeather(Integer sessionKey) {
        requireSession(sessionKey);
        return weatherRepository.findBySessionKeyOrderByRecordedAt(sessionKey)
                .stream().map(WeatherResponse::from).toList();
    }

    private void requireSession(Integer sessionKey) {
        if (!sessionRepository.existsById(sessionKey)) {
            throw sessionNotFound(sessionKey);
        }
    }

    private void requireDriver(Integer sessionKey, Integer driverNumber) {
        requireSession(sessionKey);
        if (!driverRepository.existsBySessionKeyAndDriverNumber(sessionKey, driverNumber)) {
            throw new ResourceNotFoundException(
                    "Driver " + driverNumber + " not found in session " + sessionKey);
        }
    }

    private ResourceNotFoundException sessionNotFound(Integer sessionKey) {
        return new ResourceNotFoundException("Session " + sessionKey + " not found");
    }
}