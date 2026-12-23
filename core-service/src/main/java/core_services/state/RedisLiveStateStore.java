package core_services.state;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisLiveStateStore implements LiveStateStore {

    private final StringRedisTemplate redis;

    public RedisLiveStateStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private static String prefix(int sessionKey) {
        return "pitwall:" + sessionKey + ":";
    }

    private static String driverKey(int sessionKey, int driverNumber) {
        return prefix(sessionKey) + "driver:" + driverNumber;
    }

    private static String leaderboardKey(int sessionKey) {
        return prefix(sessionKey) + "leaderboard";
    }

    private static String pitLapsKey(int sessionKey, int driverNumber) {
        return prefix(sessionKey) + "pitlaps:" + driverNumber;
    }

    private static String weatherKey(int sessionKey) {
        return prefix(sessionKey) + "weather";
    }

    private Map<String, String> readHash(String key) {
        Map<String, String> result = new HashMap<>();
        redis.opsForHash().entries(key).forEach((field, value) -> result.put(field.toString(), value.toString()));
        return result;
    }

    @Override
    public Map<String, String> getDriver(int sessionKey, int driverNumber) {
        return readHash(driverKey(sessionKey, driverNumber));
    }

    @Override
    public void putDriver(int sessionKey, int driverNumber, Map<String, String> fields) {
        redis.opsForHash().putAll(driverKey(sessionKey, driverNumber), fields);
    }

    @Override
    public void setLeaderboardScore(int sessionKey, int driverNumber, double score) {
        redis.opsForZSet().add(leaderboardKey(sessionKey), String.valueOf(driverNumber), score);
    }

    @Override
    public List<Integer> leaderboard(int sessionKey, int limit) {
        Set<String> members = redis.opsForZSet().reverseRange(leaderboardKey(sessionKey), 0, limit - 1);
        if (members == null) {
            return List.of();
        }
        return members.stream().map(Integer::valueOf).toList();
    }

    @Override
    public boolean addPitLap(int sessionKey, int driverNumber, int lapNumber) {
        Long added = redis.opsForSet().add(pitLapsKey(sessionKey, driverNumber), String.valueOf(lapNumber));
        return added != null && added > 0;
    }

    @Override
    public int pitLapCount(int sessionKey, int driverNumber) {
        Long size = redis.opsForSet().size(pitLapsKey(sessionKey, driverNumber));
        return size == null ? 0 : size.intValue();
    }

    @Override
    public Map<String, String> getWeather(int sessionKey) {
        return readHash(weatherKey(sessionKey));
    }

    @Override
    public void putWeather(int sessionKey, Map<String, String> fields) {
        redis.opsForHash().putAll(weatherKey(sessionKey), fields);
    }

    @Override
    public void clear(int sessionKey) {
        // KEYS is fine for a dev dataset; use SCAN in production.
        Set<String> keys = redis.keys(prefix(sessionKey) + "*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
    }
}