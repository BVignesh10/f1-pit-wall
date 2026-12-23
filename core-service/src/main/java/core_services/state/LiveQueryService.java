package core_services.state;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.dto.LiveDtos.LiveWeather;
import core_services.entity.Driver;
import core_services.exception.ResourceNotFoundException;
import core_services.repository.DriverRepository;
import core_services.repository.RaceSessionRepository;

@Service
public class LiveQueryService {

    private final LiveStateStore store;
    private final RaceSessionRepository sessionRepository;
    private final DriverRepository driverRepository;

    public LiveQueryService(LiveStateStore store,
            RaceSessionRepository sessionRepository,
            DriverRepository driverRepository) {
        this.store = store;
        this.sessionRepository = sessionRepository;
        this.driverRepository = driverRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> leaderboard(int sessionKey, int limit) {
        requireSession(sessionKey);
        List<Integer> order = store.leaderboard(sessionKey, limit);
        if (order.isEmpty()) {
            return List.of();
        }

        Map<Integer, Driver> drivers = driverRepository.findBySessionKey(sessionKey).stream()
                .collect(Collectors.toMap(Driver::getDriverNumber, Function.identity(), (a, b) -> a));

        Map<String, String> leader = store.getDriver(sessionKey, order.get(0));
        int leaderLap = toInt(leader.get("lastLap"), 0);
        long leaderTime = toLong(leader.get("completedAtEpochMs"), 0L);

        List<LeaderboardEntry> entries = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            int driverNumber = order.get(i);
            Map<String, String> state = store.getDriver(sessionKey, driverNumber);
            int lap = toInt(state.get("lastLap"), 0);
            long completedAt = toLong(state.get("completedAtEpochMs"), 0L);
            int lapsBehind = Math.max(0, leaderLap - lap);
            Double gap = lapsBehind == 0 ? (completedAt - leaderTime) / 1000.0 : null;
            Driver driver = drivers.get(driverNumber);

            entries.add(new LeaderboardEntry(
                    i + 1,
                    driverNumber,
                    driver == null ? null : driver.getNameAcronym(),
                    driver == null ? null : driver.getTeamName(),
                    lap,
                    gap,
                    lapsBehind,
                    toDecimal(state.get("lastLapTime")),
                    toDecimal(state.get("bestLapTime")),
                    toInt(state.get("pitStops"), 0),
                    state.get("lastPitLap") == null ? null : Integer.valueOf(state.get("lastPitLap"))));
        }
        return entries;
    }

    @Transactional(readOnly = true)
    public LiveWeather weather(int sessionKey) {
        requireSession(sessionKey);
        Map<String, String> w = store.getWeather(sessionKey);
        if (w.isEmpty()) {
            throw new ResourceNotFoundException("No live weather for session " + sessionKey);
        }
        return new LiveWeather(
                Instant.ofEpochMilli(toLong(w.get("recordedAtEpochMs"), 0L)),
                toDouble(w.get("airTemperature")),
                toDouble(w.get("trackTemperature")),
                toDouble(w.get("humidity")),
                toDouble(w.get("pressure")),
                toDouble(w.get("windSpeed")),
                w.get("windDirection") == null ? null : Integer.valueOf(w.get("windDirection")),
                w.get("rainfall") == null ? null : Integer.valueOf(w.get("rainfall")));
    }

    @Transactional(readOnly = true)
    public void clear(int sessionKey) {
        requireSession(sessionKey);
        store.clear(sessionKey);
    }

    private void requireSession(int sessionKey) {
        if (!sessionRepository.existsById(sessionKey)) {
            throw new ResourceNotFoundException("Session " + sessionKey + " not found");
        }
    }

    private static int toInt(String value, int fallback) {
        return value == null ? fallback : Integer.parseInt(value);
    }

    private static long toLong(String value, long fallback) {
        return value == null ? fallback : Long.parseLong(value);
    }

    private static Double toDouble(String value) {
        return value == null ? null : Double.valueOf(value);
    }

    private static BigDecimal toDecimal(String value) {
        return value == null ? null : new BigDecimal(value);
    }
}