package core_services.live;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import core_services.exception.ResourceNotFoundException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LiveWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(LiveWebSocketHandler.class);
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_LIMIT_BYTES = 512 * 1024;

    private final LiveSnapshotService snapshots;
    private final JsonMapper jsonMapper;
    private final Map<String, Subscriber> subscribers = new ConcurrentHashMap<>();

    private record Subscriber(int sessionKey, WebSocketSession session) {
    }

    public LiveWebSocketHandler(LiveSnapshotService snapshots, JsonMapper jsonMapper) {
        this.snapshots = snapshots;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Integer sessionKey = sessionKeyOf(session);
        if (sessionKey == null) {
            session.close(CloseStatus.BAD_DATA.withReason("Query parameter 'session' is required"));
            return;
        }

        String initial;
        try {
            initial = jsonMapper.writeValueAsString(snapshots.build(sessionKey));
        } catch (ResourceNotFoundException ex) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Unknown session " + sessionKey));
            return;
        }

        WebSocketSession safeSession = new ConcurrentWebSocketSessionDecorator(session,
                SEND_TIME_LIMIT_MS, BUFFER_LIMIT_BYTES);
        subscribers.put(session.getId(), new Subscriber(sessionKey, safeSession));
        safeSession.sendMessage(new TextMessage(initial));
        log.info("WebSocket client connected to session {} ({} clients)", sessionKey, subscribers.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        if ("ping".equals(message.getPayload())) {
            Subscriber subscriber = subscribers.get(session.getId());
            if (subscriber != null) {
                subscriber.session().sendMessage(new TextMessage("{\"type\":\"pong\"}"));
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (subscribers.remove(session.getId()) != null) {
            log.info("WebSocket client left ({} clients)", subscribers.size());
        }
    }

    /** Sessions that at least one client is watching right now. */
    public Set<Integer> activeSessionKeys() {
        return subscribers.values().stream().map(Subscriber::sessionKey).collect(Collectors.toSet());
    }

    public void broadcast(int sessionKey, String json) {
        TextMessage message = new TextMessage(json);
        subscribers.values().stream()
                .filter(subscriber -> subscriber.sessionKey() == sessionKey)
                .forEach(subscriber -> send(subscriber, message));
    }

    private void send(Subscriber subscriber, TextMessage message) {
        try {
            if (subscriber.session().isOpen()) {
                subscriber.session().sendMessage(message);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("Dropping WebSocket client {}: {}", subscriber.session().getId(), ex.getMessage());
            subscribers.remove(subscriber.session().getId());
            try {
                subscriber.session().close(CloseStatus.SESSION_NOT_RELIABLE);
            } catch (IOException ignored) {
                // already gone
            }
        }
    }

    private Integer sessionKeyOf(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null) {
            return null;
        }
        String value = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("session");
        try {
            return value == null ? null : Integer.valueOf(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}