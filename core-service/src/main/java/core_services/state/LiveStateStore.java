package core_services.state;

import java.util.List;
import java.util.Map;

/** Where the latest race state lives. Redis in production, an in-memory fake in tests. */
public interface LiveStateStore {

    Map<String, String> getDriver(int sessionKey, int driverNumber);

    void putDriver(int sessionKey, int driverNumber, Map<String, String> fields);

    void setLeaderboardScore(int sessionKey, int driverNumber, double score);

    /** Driver numbers, best first. */
    List<Integer> leaderboard(int sessionKey, int limit);

    boolean addPitLap(int sessionKey, int driverNumber, int lapNumber);

    int pitLapCount(int sessionKey, int driverNumber);

    Map<String, String> getWeather(int sessionKey);

    void putWeather(int sessionKey, Map<String, String> fields);

    void clear(int sessionKey);
}