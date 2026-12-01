package com.datastraw.rosteriq.scheduling.model;

import java.util.UUID;

public record SchedulingViolation(
        String code,
        ConstraintType constraintType,
        String message) {
}
