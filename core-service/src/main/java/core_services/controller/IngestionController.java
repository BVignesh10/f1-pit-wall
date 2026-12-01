package core_services.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import core_services.client.OpenF1Client;
import core_services.service.IngestionService;

@RestController
@RequestMapping("/api/ingest")
public class IngestionController {

    private final OpenF1Client client;
    private final IngestionService ingestionService;

    public IngestionController(OpenF1Client client, IngestionService ingestionService) {
        this.client = client;
        this.ingestionService = ingestionService;
    }

    @GetMapping("/preview/{sessionKey}")
    public Map<String, Object> preview(@PathVariable int sessionKey) {
        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("sessionKey", sessionKey);
        counts.put("sessions", client.getSessions(sessionKey).size());
        counts.put("drivers", client.getDrivers(sessionKey).size());
        counts.put("laps", client.getLaps(sessionKey).size());
        counts.put("stints", client.getStints(sessionKey).size());
        counts.put("pitStops", client.getPitStops(sessionKey).size());
        counts.put("weather", client.getWeather(sessionKey).size());
        return counts;
    }

    @PostMapping("/sessions/{sessionKey}")
    public Map<String, Object> ingest(@PathVariable int sessionKey) {
        return ingestionService.ingestSession(sessionKey);
    }
}