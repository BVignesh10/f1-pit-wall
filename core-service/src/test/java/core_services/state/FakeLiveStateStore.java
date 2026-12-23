package core_services.state;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class FakeLiveStateStore implements LiveStateStore {

    private final Map<String, Map<String, String>> drivers = new HashMap<>();
    private final Map<Integer, Map<Integer, Double>> scores = new HashMap<>();
    private final Map<String, Set<Integer>> pitLaps = new HashMap<>();
    private final Map<Integer, Map<String, String>> weather = new HashMap<>();

    @Override
    public Map<String, String> getDriver(int sessionKey, int driverNumber) {
        return new HashMap<>(drivers.getOrDefault(sessionKey + ":" + driverNumber, Map.of()));
    }

    @Override
    public void putDriver(int sessionKey, int driverNumber, Map<String, String> fields) {
        drivers.computeIfAbsent(sessionKey + ":" + driverNumber, k -> new HashMap<>()).putAll(fields);
    }

    @Override
    public void setLeaderboardScore(int sessionKey, int driverNumber, double score) {
        scores.computeIfAbsent(sessionKey, k -> new HashMap<>()).put(driverNumber, score);
    }

    @Override
    public List<Integer> leaderboard(int sessionKey, int limit) {
        return scores.getOrDefault(sessionKey, Map.of()).entrySet().stream()
                .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    @Override
    public boolean addPitLap(int sessionKey, int driverNumber, int lapNumber) {
        return pitLaps.computeIfAbsent(sessionKey + ":" + driverNumber, k -> new HashSet<>()).add(lapNumber);
    }

    @Override
    public int pitLapCount(int sessionKey, int driverNumber) {
        return pitLaps.getOrDefault(sessionKey + ":" + driverNumber, Set.of()).size();
    }

    @Override
    public Map<String, String> getWeather(int sessionKey) {
        return new HashMap<>(weather.getOrDefault(sessionKey, Map.of()));
    }

    @Override
    public void putWeather(int sessionKey, Map<String, String> fields) {
        weather.computeIfAbsent(sessionKey, k -> new HashMap<>()).putAll(fields);
    }

    @Override
    public void clear(int sessionKey) {
        drivers.keySet().removeIf(key -> key.startsWith(sessionKey + ":"));
        scores.remove(sessionKey);
        pitLaps.keySet().removeIf(key -> key.startsWith(sessionKey + ":"));
        weather.remove(sessionKey);
    }
}