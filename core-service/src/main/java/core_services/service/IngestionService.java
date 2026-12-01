package core_services.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import core_services.client.OpenF1Client;
import core_services.dto.OpenF1Dtos.DriverDto;
import core_services.dto.OpenF1Dtos.LapDto;
import core_services.dto.OpenF1Dtos.PitDto;
import core_services.dto.OpenF1Dtos.SessionDto;
import core_services.dto.OpenF1Dtos.StintDto;
import core_services.dto.OpenF1Dtos.WeatherDto;
import core_services.entity.Driver;
import core_services.entity.Lap;
import core_services.entity.PitStop;
import core_services.entity.RaceSession;
import core_services.entity.Stint;
import core_services.entity.WeatherReading;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final OpenF1Client client;
    private final RaceSessionRepository sessionRepository;
    private final DriverRepository driverRepository;
    private final LapRepository lapRepository;
    private final StintRepository stintRepository;
    private final PitStopRepository pitStopRepository;
    private final WeatherReadingRepository weatherRepository;

    public IngestionService(OpenF1Client client,
            RaceSessionRepository sessionRepository,
            DriverRepository driverRepository,
            LapRepository lapRepository,
            StintRepository stintRepository,
            PitStopRepository pitStopRepository,
            WeatherReadingRepository weatherRepository) {
        this.client = client;
        this.sessionRepository = sessionRepository;
        this.driverRepository = driverRepository;
        this.lapRepository = lapRepository;
        this.stintRepository = stintRepository;
        this.pitStopRepository = pitStopRepository;
        this.weatherRepository = weatherRepository;
    }

    @Transactional
    public Map<String, Object> ingestSession(int sessionKey) {
        // 1. Fetch everything first. If any API call fails, the database is untouched.
        List<SessionDto> sessions = client.getSessions(sessionKey);
        if (sessions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No session found in OpenF1 for key " + sessionKey);
        }
        List<DriverDto> drivers = client.getDrivers(sessionKey);
        List<LapDto> laps = client.getLaps(sessionKey);
        List<StintDto> stints = client.getStints(sessionKey);
        List<PitDto> pitStops = client.getPitStops(sessionKey);
        List<WeatherDto> weather = client.getWeather(sessionKey);

        // 2. Delete old rows of this session (children first), so re-running is safe.
        weatherRepository.deleteBySessionKey(sessionKey);
        pitStopRepository.deleteBySessionKey(sessionKey);
        stintRepository.deleteBySessionKey(sessionKey);
        lapRepository.deleteBySessionKey(sessionKey);
        driverRepository.deleteBySessionKey(sessionKey);

        // 3. Save the session first (foreign key), then the children.
        sessionRepository.save(toSession(sessions.get(0)));
        driverRepository.saveAll(drivers.stream().map(d -> toDriver(sessionKey, d)).toList());
        lapRepository.saveAll(laps.stream().map(l -> toLap(sessionKey, l)).toList());
        stintRepository.saveAll(stints.stream().map(s -> toStint(sessionKey, s)).toList());
        pitStopRepository.saveAll(pitStops.stream().map(p -> toPitStop(sessionKey, p)).toList());
        weatherRepository.saveAll(weather.stream().map(w -> toWeather(sessionKey, w)).toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionKey", sessionKey);
        result.put("drivers", drivers.size());
        result.put("laps", laps.size());
        result.put("stints", stints.size());
        result.put("pitStops", pitStops.size());
        result.put("weather", weather.size());
        log.info("Ingested session {}: {}", sessionKey, result);
        return result;
    }

    private RaceSession toSession(SessionDto dto) {
        RaceSession s = new RaceSession();
        s.setSessionKey(dto.sessionKey());
        s.setMeetingKey(dto.meetingKey());
        s.setSessionName(dto.sessionName());
        s.setSessionType(dto.sessionType());
        s.setCircuitShortName(dto.circuitShortName());
        s.setCountryName(dto.countryName());
        s.setLocation(dto.location());
        s.setYear(dto.year());
        s.setDateStart(dto.dateStart());
        s.setDateEnd(dto.dateEnd());
        return s;
    }

    private Driver toDriver(int sessionKey, DriverDto dto) {
        Driver d = new Driver();
        d.setSessionKey(sessionKey);
        d.setDriverNumber(dto.driverNumber());
        d.setNameAcronym(dto.nameAcronym());
        d.setFullName(dto.fullName());
        d.setTeamName(dto.teamName());
        d.setTeamColour(dto.teamColour());
        return d;
    }

    private Lap toLap(int sessionKey, LapDto dto) {
        Lap l = new Lap();
        l.setSessionKey(sessionKey);
        l.setDriverNumber(dto.driverNumber());
        l.setLapNumber(dto.lapNumber());
        l.setLapDuration(dto.lapDuration());
        l.setDurationSector1(dto.durationSector1());
        l.setDurationSector2(dto.durationSector2());
        l.setDurationSector3(dto.durationSector3());
        l.setPitOutLap(dto.isPitOutLap());
        l.setDateStart(dto.dateStart());
        return l;
    }

    private Stint toStint(int sessionKey, StintDto dto) {
        Stint s = new Stint();
        s.setSessionKey(sessionKey);
        s.setDriverNumber(dto.driverNumber());
        s.setStintNumber(dto.stintNumber());
        s.setCompound(dto.compound());
        s.setLapStart(dto.lapStart());
        s.setLapEnd(dto.lapEnd());
        s.setTyreAgeAtStart(dto.tyreAgeAtStart());
        return s;
    }

    private PitStop toPitStop(int sessionKey, PitDto dto) {
        PitStop p = new PitStop();
        p.setSessionKey(sessionKey);
        p.setDriverNumber(dto.driverNumber());
        p.setLapNumber(dto.lapNumber());
        p.setPitDuration(dto.pitDuration());
        p.setPitTime(dto.date());
        return p;
    }

    private WeatherReading toWeather(int sessionKey, WeatherDto dto) {
        WeatherReading w = new WeatherReading();
        w.setSessionKey(sessionKey);
        w.setRecordedAt(dto.date());
        w.setAirTemperature(dto.airTemperature());
        w.setTrackTemperature(dto.trackTemperature());
        w.setHumidity(dto.humidity());
        w.setPressure(dto.pressure());
        w.setWindSpeed(dto.windSpeed());
        w.setWindDirection(dto.windDirection());
        w.setRainfall(dto.rainfall());
        return w;
    }
}