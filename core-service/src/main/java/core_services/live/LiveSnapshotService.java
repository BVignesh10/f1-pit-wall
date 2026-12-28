package core_services.live;

import java.util.List;

import org.springframework.stereotype.Service;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.dto.LiveDtos.LiveWeather;
import core_services.exception.ResourceNotFoundException;
import core_services.replay.ReplayService;
import core_services.replay.ReplayStatus;
import core_services.state.LiveQueryService;

@Service
public class LiveSnapshotService {

    private final LiveQueryService liveQuery;
    private final ReplayService replayService;

    public LiveSnapshotService(LiveQueryService liveQuery, ReplayService replayService) {
        this.liveQuery = liveQuery;
        this.replayService = replayService;
    }

    /** Throws ResourceNotFoundException when the session does not exist. */
    public LiveSnapshot build(int sessionKey) {
        List<LeaderboardEntry> leaderboard = liveQuery.leaderboard(sessionKey, 20);

        LiveWeather weather = null;
        try {
            weather = liveQuery.weather(sessionKey);
        } catch (ResourceNotFoundException ex) {
            // no weather reading has arrived yet
        }

        ReplayStatus replay = replayService.status();
        if (!Integer.valueOf(sessionKey).equals(replay.sessionKey())) {
            replay = null; // idle, or a different session is being replayed
        }
        return LiveSnapshot.of(sessionKey, replay, leaderboard, weather);
    }
}