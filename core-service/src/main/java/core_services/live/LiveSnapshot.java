package core_services.live;

import java.util.List;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.dto.LiveDtos.LiveWeather;
import core_services.replay.ReplayStatus;

/** Everything a live dashboard needs, sent as one message. */
public record LiveSnapshot(
        String type,
        int sessionKey,
        ReplayStatus replay,
        List<LeaderboardEntry> leaderboard,
        LiveWeather weather) {

    public static LiveSnapshot of(int sessionKey, ReplayStatus replay,
            List<LeaderboardEntry> leaderboard, LiveWeather weather) {
        return new LiveSnapshot("snapshot", sessionKey, replay, leaderboard, weather);
    }
}