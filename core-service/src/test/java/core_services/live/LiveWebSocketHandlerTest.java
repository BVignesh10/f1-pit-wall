package core_services.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import core_services.exception.ResourceNotFoundException;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class LiveWebSocketHandlerTest {

    @Mock
    private LiveSnapshotService snapshots;
    @Mock
    private WebSocketSession first;
    @Mock
    private WebSocketSession second;

    private LiveWebSocketHandler handler;

    @BeforeEach
    void setUp() {
        handler = new LiveWebSocketHandler(snapshots, JsonMapper.builder().build());
    }

    @Test
    void registersTheClientAndSendsAnInitialSnapshot() throws Exception {
        when(snapshots.build(9912)).thenReturn(LiveSnapshot.of(9912, null, List.of(), null));

        connect(first, "s1", "ws://localhost:8080/ws/live?session=9912");

        assertEquals(Set.of(9912), handler.activeSessionKeys());
        ArgumentCaptor<TextMessage> sent = ArgumentCaptor.forClass(TextMessage.class);
        verify(first).sendMessage(sent.capture());
        assertTrue(sent.getValue().getPayload().contains("\"type\":\"snapshot\""));
    }

    @Test
    void closesTheConnectionWhenTheSessionParameterIsMissing() throws Exception {
        connect(first, "s1", "ws://localhost:8080/ws/live");

        ArgumentCaptor<CloseStatus> status = ArgumentCaptor.forClass(CloseStatus.class);
        verify(first).close(status.capture());
        assertEquals(CloseStatus.BAD_DATA.getCode(), status.getValue().getCode());
        assertEquals(Set.of(), handler.activeSessionKeys());
        verifyNoInteractions(snapshots);
    }

    @Test
    void closesTheConnectionWhenTheSessionIsUnknown() throws Exception {
        when(snapshots.build(1)).thenThrow(new ResourceNotFoundException("Session 1 not found"));

        connect(first, "s1", "ws://localhost:8080/ws/live?session=1");

        ArgumentCaptor<CloseStatus> status = ArgumentCaptor.forClass(CloseStatus.class);
        verify(first).close(status.capture());
        assertEquals(CloseStatus.POLICY_VIOLATION.getCode(), status.getValue().getCode());
        assertEquals(Set.of(), handler.activeSessionKeys());
    }

    @Test
    void broadcastReachesOnlyClientsOfThatSession() throws Exception {
        when(snapshots.build(9912)).thenReturn(LiveSnapshot.of(9912, null, List.of(), null));
        when(snapshots.build(1234)).thenReturn(LiveSnapshot.of(1234, null, List.of(), null));
        connect(first, "s1", "ws://localhost:8080/ws/live?session=9912");
        connect(second, "s2", "ws://localhost:8080/ws/live?session=1234");

        handler.broadcast(9912, "{\"type\":\"snapshot\"}");

        verify(first, times(2)).sendMessage(any(TextMessage.class)); // initial + broadcast
        verify(second, times(1)).sendMessage(any(TextMessage.class)); // initial only
    }

    private void connect(WebSocketSession session, String id, String uri) throws Exception {
        lenient().when(session.getId()).thenReturn(id);
        lenient().when(session.getUri()).thenReturn(URI.create(uri));
        lenient().when(session.isOpen()).thenReturn(true);
        handler.afterConnectionEstablished(session);
    }
}