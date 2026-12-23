package core_services.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import core_services.replay.ReplayService;
import core_services.replay.ReplayStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/replay")
public class ReplayController {

    private final ReplayService service;

    public ReplayController(ReplayService service) {
        this.service = service;
    }

    @PostMapping("/sessions/{sessionKey}/start")
    public ReplayStatus start(@PathVariable Integer sessionKey,
            @RequestParam(defaultValue = "60") @Min(1) @Max(1000) int speed) {
        return service.start(sessionKey, speed);
    }

    @PostMapping("/stop")
    public ReplayStatus stop() {
        return service.stop();
    }

    @GetMapping("/status")
    public ReplayStatus status() {
        return service.status();
    }
}