package com.datastraw.rosteriq.scheduling.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SchedulingFeasibilityResult(
        boolean eligible,
        UUID employeeId,
        LocalDate date,
        UUID brandId,
        UUID processId,
        List<SchedulingViolation> violations,
        String explanation) {
}
