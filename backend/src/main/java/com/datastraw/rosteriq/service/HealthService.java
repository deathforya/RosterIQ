package com.datastraw.rosteriq.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.datastraw.rosteriq.dto.HealthResponse;

@Service
public class HealthService {

    private static final String STATUS_UP = "UP";

    private final String applicationName;

    public HealthService(@Value("${spring.application.name}") String applicationName) {
        this.applicationName = applicationName;
    }

    public HealthResponse getHealth() {
        return new HealthResponse(STATUS_UP, applicationName);
    }
}
