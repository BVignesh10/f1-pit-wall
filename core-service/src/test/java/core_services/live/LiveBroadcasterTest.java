package core_services.live;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.dto.LiveDtos.LeaderboardEntry;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class LiveBroadcasterTest {

    @Mock
    private LiveWebSocketHandler handler;
    @Mock
    private LiveSnapshotService snapshots;

    private LiveBroadcaster broadcaster;

    @BeforeEach
    void setUp() {
        broadcaster = new LiveBroadcaster(handler, snapshots, JsonMapper.builder().build());
    }

    @Test
    void sendsTheFirstSnapshotToWatchers() {
        when(handler.activeSessionKeys()).thenReturn(Set.of(9912));
        when(snapshots.build(9912)).thenReturn(snapshot("VER"));

        broadcaster.tick();

        verify(handler).broadcast(eq(9912), contains("\"nameAcronym\":\"VER\""));
    }

    @Test
    void doesNotResendAnUnchangedSnapshot() {
        when(handler.activeSessionKeys()).thenReturn(Set.of(9912));
        when(snapshots.build(9912)).thenReturn(snapshot("VER"));

        broadcaster.tick();
        broadcaster.tick();

        verify(handler, times(1)).broadcast(anyInt(), anyString());
    }

    @Test
    void sendsAgainWhenTheSnapshotChanges() {
        when(handler.activeSessionKeys()).thenReturn(Set.of(9912));
        when(snapshots.build(9912)).thenReturn(snapshot("VER"), snapshot("NOR"));

        broadcaster.tick();
        broadcaster.tick();

        verify(handler, times(2)).broadcast(anyInt(), anyString());
    }

    @Test
    void doesNothingWhenNobodyIsWatching() {
        when(handler.activeSessionKeys()).thenReturn(Set.of());

        broadcaster.tick();

        verifyNoInteractions(snapshots);
    }

    private LiveSnapshot snapshot(String acronym) {
        LeaderboardEntry entry = new LeaderboardEntry(1, 1, acronym, "Team", 10, 0.0, 0,
                new BigDecimal("80.0"), new BigDecimal("79.5"), 0, null);
        return LiveSnapshot.of(9912, null, List.of(entry), null);
    }
}