package com.datastraw.rosteriq.scheduling.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class DailyAllocation {
    private record EmployeeDay(UUID employeeId, LocalDate date) {}
    private record Shift(LocalTime start, LocalTime end) {
        boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
            return start.isBefore(otherEnd) && otherStart.isBefore(end);
        }
    }

    private final Map<EmployeeDay, Integer> allocated = new HashMap<>();
    private final Map<EmployeeDay, List<Shift>> shifts = new HashMap<>();

    public Optional<SchedulingViolation> conflict(SchedulingFeasibilityResult work) {
        EmployeeDay day = new EmployeeDay(work.employeeId(), work.date());
        if (work.shiftStart() != null && shifts.getOrDefault(day, List.of()).stream()
                .anyMatch(shift -> shift.overlaps(work.shiftStart(), work.shiftEnd()))) {
            return Optional.of(new SchedulingViolation(SchedulingViolationCodes.SHIFT_OVERLAP,
                    ConstraintType.HARD, "Employee already has an overlapping shift on this date."));
        }
        if (allocated.getOrDefault(day, 0) + work.allocationPercentage() > 100) {
            return Optional.of(new SchedulingViolation(SchedulingViolationCodes.DAILY_CAPACITY_EXCEEDED,
                    ConstraintType.HARD, "Employee's scheduled allocation exceeds 100% for this day."));
        }
        return Optional.empty();
    }

    public void add(SchedulingFeasibilityResult work) {
        EmployeeDay day = new EmployeeDay(work.employeeId(), work.date());
        allocated.merge(day, work.allocationPercentage(), Integer::sum);
        if (work.shiftStart() != null) {
            shifts.computeIfAbsent(day, ignored -> new ArrayList<>()).add(new Shift(work.shiftStart(), work.shiftEnd()));
        }
    }
}
