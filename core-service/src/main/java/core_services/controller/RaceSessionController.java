package core_services.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import core_services.dto.ApiDtos.DriverResponse;
import core_services.dto.ApiDtos.LapResponse;
import core_services.dto.ApiDtos.PitStopResponse;
import core_services.dto.ApiDtos.SessionResponse;
import core_services.dto.ApiDtos.StintResponse;
import core_services.dto.ApiDtos.WeatherResponse;
import core_services.dto.PageResponse;
import core_services.service.RaceDataService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/sessions")
public class RaceSessionController {

    private final RaceDataService service;

    public RaceSessionController(RaceDataService service) {
        this.service = service;
    }

    @GetMapping
    public List<SessionResponse> getSessions(@RequestParam(required = false) Integer year) {
        return service.getSessions(year);
    }

    @GetMapping("/{sessionKey}")
    public SessionResponse getSession(@PathVariable Integer sessionKey) {
        return service.getSession(sessionKey);
    }

    @GetMapping("/{sessionKey}/drivers")
    public List<DriverResponse> getDrivers(@PathVariable Integer sessionKey) {
        return service.getDrivers(sessionKey);
    }

    @GetMapping("/{sessionKey}/drivers/{driverNumber}/laps")
    public PageResponse<LapResponse> getLaps(@PathVariable Integer sessionKey,
            @PathVariable Integer driverNumber,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.getLapsPage(sessionKey, driverNumber, page, size);
    }

    @GetMapping("/{sessionKey}/drivers/{driverNumber}/stints")
    public List<StintResponse> getDriverStints(@PathVariable Integer sessionKey,
            @PathVariable Integer driverNumber) {
        return service.getStints(sessionKey, driverNumber);
    }

    @GetMapping("/{sessionKey}/stints")
    public List<StintResponse> getAllStints(@PathVariable Integer sessionKey) {
        return service.getAllStints(sessionKey);
    }

    @GetMapping("/{sessionKey}/pit-stops")
    public List<PitStopResponse> getPitStops(@PathVariable Integer sessionKey) {
        return service.getPitStops(sessionKey);
    }

    @GetMapping("/{sessionKey}/weather")
    public List<WeatherResponse> getWeather(@PathVariable Integer sessionKey) {
        return service.getWeather(sessionKey);
    }
}