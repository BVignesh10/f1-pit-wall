package core_services.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import core_services.dto.StrategyDtos.StrategyRecommendation;
import core_services.service.StrategyService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/sessions")
public class StrategyController {

    private final StrategyService service;

    public StrategyController(StrategyService service) {
        this.service = service;
    }

    @GetMapping("/{sessionKey}/drivers/{driverNumber}/strategy")
    public StrategyRecommendation getStrategy(@PathVariable Integer sessionKey,
            @PathVariable Integer driverNumber,
            @RequestParam @Min(1) int lap,
            @RequestParam(required = false) @DecimalMin("1.0") @DecimalMax("60.0") Double pitLoss) {
        return service.recommend(sessionKey, driverNumber, lap, pitLoss);
    }
}