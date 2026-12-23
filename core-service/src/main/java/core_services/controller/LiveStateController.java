package core_services.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import core_services.dto.LiveDtos.LeaderboardEntry;
import core_services.dto.LiveDtos.LiveWeather;
import core_services.state.LiveQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/live/sessions/{sessionKey}")
public class LiveStateController {

    private final LiveQueryService service;

    public LiveStateController(LiveQueryService service) {
        this.service = service;
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(@PathVariable Integer sessionKey,
            @RequestParam(defaultValue = "20") @Min(1) @Max(30) int limit) {
        return service.leaderboard(sessionKey, limit);
    }

    @GetMapping("/weather")
    public LiveWeather weather(@PathVariable Integer sessionKey) {
        return service.weather(sessionKey);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@PathVariable Integer sessionKey) {
        service.clear(sessionKey);
    }
}