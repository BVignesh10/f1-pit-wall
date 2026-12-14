package core_services.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import core_services.service.SessionEventService;

@RestController
@RequestMapping("/api/events")
public class EventPublishController {

    private final SessionEventService service;

    public EventPublishController(SessionEventService service) {
        this.service = service;
    }

    @PostMapping("/sessions/{sessionKey}/publish")
    public Map<String, Object> publish(@PathVariable Integer sessionKey) {
        return service.publishSession(sessionKey);
    }
}