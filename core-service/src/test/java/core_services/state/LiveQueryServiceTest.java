package core_services.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.entity.Driver;
import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;
import core_services.exception.ResourceNotFoundException;
import core_services.repository.DriverRepository;
import core_services.repository.RaceSessionRepository;

class LiveQueryServiceTest {

    private static final int SESSION = 9912;

    private FakeLiveStateStore store;
    private LiveStateService writer;
    private RaceSessionRepository sessionRepository;
    private LiveQueryService service;

    @BeforeEach
    void setUp() {
        store = new FakeLiveStateStore();
        writer = new LiveStateService(store);
        sessionRepository = mock(RaceSessionRepository.class);
        DriverRepository driverRepository = mock(DriverRepository.class);
        when(sessionRepository.existsById(SESSION)).thenReturn(true);
        when(driverRepository.findBySessionKey(SESSION)).thenReturn(List.of(
                driver(1, "VER", "Red Bull Racing"),
                driver(44, "HAM", "Ferrari"),
                driver(16, "LEC", "Ferrari")));
        service = new LiveQueryService(store, sessionRepository, driverRepository);
    }

    @Test
    void leaderboardHasPositionsGapsAndLapsBehind() {
        writer.applyLap(lap(1, 10, "2025-09-07T12:00:00Z"));
        writer.applyLap(lap(44, 10, "2025-09-07T12:00:02.500Z"));
        writer.applyLap(lap(16, 9, "2025-09-07T11:59:59Z"));

        List<LeaderboardEntry> entries = service.leaderboard(SESSION, 20);

        assertEquals(3, entries.size());
        assertEquals(1, entries.get(0).position());
        assertEquals("VER", entries.get(0).nameAcronym());
        assertEquals(0.0, entries.get(0).gapToLeaderSeconds());
        assertEquals(44, entries.get(1).driverNumber());
        assertEquals(2.5, entries.get(1).gapToLeaderSeconds());
        assertEquals(1, entries.get(2).lapsBehind());
        assertNull(entries.get(2).gapToLeaderSeconds());
    }

    @Test
    void leaderboardIncludesPitStopCount() {
        writer.applyLap(lap(1, 10, "2025-09-07T12:00:00Z"));
        writer.applyPit(new PitEvent(SESSION, 1, 8, new BigDecimal("22.4"),
                OffsetDateTime.parse("2025-09-07T11:50:00Z")));

        LeaderboardEntry entry = service.leaderboard(SESSION, 20).get(0);

        assertEquals(1, entry.pitStops());
        assertEquals(8, entry.lastPitLap());
    }

    @Test
    void unknownSessionIsNotFound() {
        when(sessionRepository.existsById(1)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.leaderboard(1, 20));
    }

    @Test
    void weatherIsNotFoundUntilAReadingArrives_thenReturnsIt() {
        assertThrows(ResourceNotFoundException.class, () -> service.weather(SESSION));

        writer.applyWeather(new WeatherEvent(SESSION, OffsetDateTime.parse("2025-09-07T12:06:03Z"),
                26.0, 43.5, 44.0, 997.5, 2.5, 263, 0));

        assertEquals(43.5, service.weather(SESSION).trackTemperature());
    }

    private LapEvent lap(int driver, int lapNumber, String completedAt) {
        return new LapEvent(SESSION, driver, lapNumber, new BigDecimal("80.0"), null, null, null,
                false, null, OffsetDateTime.parse(completedAt));
    }

    private Driver driver(int number, String acronym, String team) {
        Driver d = new Driver();
        d.setDriverNumber(number);
        d.setNameAcronym(acronym);
        d.setTeamName(team);
        return d;
    }
}