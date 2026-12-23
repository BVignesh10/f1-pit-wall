package core_services.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

class LiveStateServiceTest {

    private static final int SESSION = 9912;

    private FakeLiveStateStore store;
    private LiveStateService service;

    @BeforeEach
    void setUp() {
        store = new FakeLiveStateStore();
        service = new LiveStateService(store);
    }

    @Test
    void tracksLastAndBestLapTime() {
        service.applyLap(lap(1, 1, "82.5", "2025-09-07T12:01:22Z"));
        service.applyLap(lap(1, 2, "81.0", "2025-09-07T12:02:43Z"));
        service.applyLap(lap(1, 3, "83.0", "2025-09-07T12:04:06Z"));

        var driver = store.getDriver(SESSION, 1);
        assertEquals("3", driver.get("lastLap"));
        assertEquals("83.0", driver.get("lastLapTime"));
        assertEquals("81.0", driver.get("bestLapTime"));
    }

    @Test
    void olderEventDoesNotMoveStateBackwards() {
        service.applyLap(lap(1, 5, "80.0", "2025-09-07T12:07:00Z"));
        service.applyLap(lap(1, 3, "70.0", "2025-09-07T12:04:00Z"));

        var driver = store.getDriver(SESSION, 1);
        assertEquals("5", driver.get("lastLap"));
        assertEquals("80.0", driver.get("bestLapTime"));
    }

    @Test
    void lapWithoutCompletionTimeIsIgnored() {
        service.applyLap(new LapEvent(SESSION, 1, 1, null, null, null, null, false, null, null));

        assertEquals(List.of(), store.leaderboard(SESSION, 10));
        assertNull(store.getDriver(SESSION, 1).get("lastLap"));
    }

    @Test
    void leaderboardOrdersByLapsThenCompletionTime() {
        service.applyLap(lap(11, 10, "80.0", "2025-09-07T12:00:00Z"));
        service.applyLap(lap(44, 10, "80.0", "2025-09-07T12:00:02Z"));
        service.applyLap(lap(16, 9, "80.0", "2025-09-07T11:59:59Z"));

        assertEquals(List.of(11, 44, 16), store.leaderboard(SESSION, 10));
    }

    @Test
    void pitStopsAreCountedOncePerLap() {
        service.applyPit(pit(1, 20));
        service.applyPit(pit(1, 20)); // duplicate delivery
        assertEquals("1", store.getDriver(SESSION, 1).get("pitStops"));

        service.applyPit(pit(1, 38));
        var driver = store.getDriver(SESSION, 1);
        assertEquals("2", driver.get("pitStops"));
        assertEquals("38", driver.get("lastPitLap"));
    }

    @Test
    void newerWeatherWinsAndOlderIsIgnored() {
        service.applyWeather(weather("2025-09-07T12:00:00Z", 40.0));
        service.applyWeather(weather("2025-09-07T12:10:00Z", 41.0));
        service.applyWeather(weather("2025-09-07T12:05:00Z", 30.0)); // late, older reading

        assertEquals("41.0", store.getWeather(SESSION).get("trackTemperature"));
    }

    private LapEvent lap(int driver, int lapNumber, String duration, String completedAt) {
        OffsetDateTime completed = OffsetDateTime.parse(completedAt);
        return new LapEvent(SESSION, driver, lapNumber, new BigDecimal(duration), null, null, null,
                false, null, completed);
    }

    private PitEvent pit(int driver, int lapNumber) {
        return new PitEvent(SESSION, driver, lapNumber, new BigDecimal("22.4"),
                OffsetDateTime.parse("2025-09-07T12:20:00Z"));
    }

    private WeatherEvent weather(String recordedAt, double trackTemperature) {
        return new WeatherEvent(SESSION, OffsetDateTime.parse(recordedAt), 26.0, trackTemperature,
                44.0, 997.5, 2.5, 263, 0);
    }
}