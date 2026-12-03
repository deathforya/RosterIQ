package com.datastraw.rosteriq.scheduling.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record SchedulingFeasibilityResult(
        boolean eligible,
        UUID employeeId,
        LocalDate date,
        UUID brandId,
        UUID processId,
        int allocationPercentage,
        LocalTime shiftStart,
        LocalTime shiftEnd,
        List<SchedulingViolation> violations,
        String explanation) {
}
