package core_services.replay;

import java.time.Instant;

/** One event with the moment it happened in the real race. */
public record TimedEvent(Instant at, Object payload) {
}