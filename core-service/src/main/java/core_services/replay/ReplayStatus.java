package core_services.replay;

import java.time.Instant;

public record ReplayStatus(
        ReplayState state,
        Integer sessionKey,
        Integer speed,
        int totalEvents,
        int publishedEvents,
        Instant simulatedTime) {
}