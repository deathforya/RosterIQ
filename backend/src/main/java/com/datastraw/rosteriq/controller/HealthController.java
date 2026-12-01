package com.datastraw.rosteriq.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.datastraw.rosteriq.dto.HealthResponse;
import com.datastraw.rosteriq.service.HealthService;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health")
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    public HealthResponse getHealth() {
        return healthService.getHealth();
    }
}
