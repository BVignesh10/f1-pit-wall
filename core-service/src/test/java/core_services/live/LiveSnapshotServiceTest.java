package core_services.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.dto.LiveDtos.LiveWeather;
import core_services.exception.ResourceNotFoundException;
import core_services.replay.ReplayService;
import core_services.replay.ReplayState;
import core_services.replay.ReplayStatus;
import core_services.state.LiveQueryService;

@ExtendWith(MockitoExtension.class)
class LiveSnapshotServiceTest {

    @Mock
    private LiveQueryService liveQuery;
    @Mock
    private ReplayService replayService;

    @InjectMocks
    private LiveSnapshotService service;

    @Test
    void includesLeaderboardWeatherAndReplayOfTheSameSession() {
        LiveWeather weather = new LiveWeather(Instant.parse("2025-09-07T12:06:03Z"), 26.0, 43.5, 44.0, 997.5, 2.5, 263, 0);
        ReplayStatus replay = new ReplayStatus(ReplayState.RUNNING, 9912, 60, 1000, 10,
                Instant.parse("2025-09-07T13:10:00Z"));
        when(liveQuery.leaderboard(9912, 20)).thenReturn(List.of(entry(1, "VER")));
        when(liveQuery.weather(9912)).thenReturn(weather);
        when(replayService.status()).thenReturn(replay);

        LiveSnapshot snapshot = service.build(9912);

        assertEquals("snapshot", snapshot.type());
        assertEquals(9912, snapshot.sessionKey());
        assertEquals("VER", snapshot.leaderboard().get(0).nameAcronym());
        assertSame(weather, snapshot.weather());
        assertSame(replay, snapshot.replay());
    }

    @Test
    void weatherAndReplayAreNullWhenThereIsNothingYet() {
        when(liveQuery.leaderboard(9912, 20)).thenReturn(List.of());
        when(liveQuery.weather(9912)).thenThrow(new ResourceNotFoundException("No live weather"));
        when(replayService.status()).thenReturn(new ReplayStatus(ReplayState.IDLE, null, null, 0, 0, null));

        LiveSnapshot snapshot = service.build(9912);

        assertNull(snapshot.weather());
        assertNull(snapshot.replay());
    }

    @Test
    void replayOfAnotherSessionIsNotShown() {
        when(liveQuery.leaderboard(9912, 20)).thenReturn(List.of());
        when(liveQuery.weather(9912)).thenThrow(new ResourceNotFoundException("No live weather"));
        when(replayService.status()).thenReturn(new ReplayStatus(ReplayState.RUNNING, 1234, 60, 10, 1, null));

        assertNull(service.build(9912).replay());
    }

    private LeaderboardEntry entry(int position, String acronym) {
        return new LeaderboardEntry(position, position, acronym, "Team", 10, 0.0, 0,
                new BigDecimal("80.0"), new BigDecimal("79.5"), 0, null);
    }
}