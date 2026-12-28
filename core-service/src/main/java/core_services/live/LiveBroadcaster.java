package core_services.live;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import core_services.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import tools.jackson.databind.json.JsonMapper;

/**
 * Every 500 ms, builds the current snapshot of each watched session and pushes it only if it changed.
 * This coalesces hundreds of events per second into at most two messages per second.
 */
@Component
public class LiveBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(LiveBroadcaster.class);
    private static final long INTERVAL_MS = 500;

    private final LiveWebSocketHandler handler;
    private final LiveSnapshotService snapshots;
    private final JsonMapper jsonMapper;
    private final Map<Integer, String> lastSent = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "live-broadcaster");
        thread.setDaemon(true);
        return thread;
    });

    public LiveBroadcaster(LiveWebSocketHandler handler, LiveSnapshotService snapshots, JsonMapper jsonMapper) {
        this.handler = handler;
        this.snapshots = snapshots;
        this.jsonMapper = jsonMapper;
    }

    @PostConstruct
    void start() {
        scheduler.scheduleWithFixedDelay(this::tickSafely, INTERVAL_MS, INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    void stop() {
        scheduler.shutdownNow();
    }

    private void tickSafely() {
        try {
            tick();
        } catch (RuntimeException ex) {
            log.warn("Live broadcast tick failed", ex); // an uncaught error would silently stop the scheduler
        }
    }

    void tick() {
        Set<Integer> watched = handler.activeSessionKeys();
        lastSent.keySet().retainAll(watched); // forget sessions nobody watches any more
        for (int sessionKey : watched) {
            try {
                String json = jsonMapper.writeValueAsString(snapshots.build(sessionKey));
                if (!json.equals(lastSent.get(sessionKey))) {
                    lastSent.put(sessionKey, json);
                    handler.broadcast(sessionKey, json);
                }
            } catch (ResourceNotFoundException ex) {
                log.debug("Session {} disappeared", sessionKey);
            }
        }
    }
}