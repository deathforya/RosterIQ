package com.datastraw.rosteriq.scheduling.engine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.scheduling.model.ConstraintType;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityRequest;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;
import com.datastraw.rosteriq.scheduling.model.SchedulingViolation;
import com.datastraw.rosteriq.scheduling.model.SchedulingViolationCodes;
import com.datastraw.rosteriq.scheduling.validation.SchedulingFeasibilityValidator;

public class SchedulingFeasibilityEngine implements SchedulingFeasibilityValidator {

    @Override
    public SchedulingFeasibilityResult validate(SchedulingFeasibilityRequest request) {
        return evaluate(request);
    }

    public SchedulingFeasibilityResult evaluate(SchedulingFeasibilityRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        LocalDate date = request.date();
        Objects.requireNonNull(date, "date must not be null");

        UUID employeeId = request.employeeId();
        if (employeeId == null && request.employee() != null) {
            employeeId = request.employee().getId();
        }
        UUID brandId = request.brandId();
        if (brandId == null && request.brand() != null) {
            brandId = request.brand().getId();
        }
        UUID processId = request.processId();
        if (processId == null && request.process() != null) {
            processId = request.process().getId();
        }

        List<SchedulingViolation> violations = new ArrayList<>();

        Employee employee = request.employee();
        if (employee == null) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.EMPLOYEE_MISSING,
                    ConstraintType.HARD, "Employee is required for feasibility evaluation."));
        } else {
            if (employee.getStatus() != EmployeeStatus.ACTIVE) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.EMPLOYEE_INACTIVE,
                        ConstraintType.HARD, "Employee is not active."));
            }
            if (employee.getJoiningDate() != null && date.isBefore(employee.getJoiningDate())) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.EMPLOYEE_NOT_EMPLOYED,
                        ConstraintType.HARD, "Date is before employee joining date."));
            }
            if (employee.getRelievingDate() != null && date.isAfter(employee.getRelievingDate())) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.EMPLOYEE_NOT_EMPLOYED,
                        ConstraintType.HARD, "Date is after employee relieving date."));
            }
        }

        Brand brand = request.brand();
        if (brand != null && brand.getStatus() != BrandStatus.ACTIVE) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.BRAND_INACTIVE,
                    ConstraintType.HARD, "Brand is not active."));
        }
        OperationalProcess process = request.process();
        if (process != null && process.getStatus() != ProcessStatus.ACTIVE) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.PROCESS_INACTIVE,
                    ConstraintType.HARD, "Operational process is not active."));
        }

        List<com.datastraw.rosteriq.entity.EmployeeAssignment> assignments =
                request.assignments() == null ? List.of() : request.assignments();
        List<com.datastraw.rosteriq.entity.EmployeeAssignment> applicable = new ArrayList<>();
        for (com.datastraw.rosteriq.entity.EmployeeAssignment assignment : assignments) {
            if (assignment == null) {
                continue;
            }
            if (employee != null && assignment.getEmployee() != null
                    && !Objects.equals(assignment.getEmployee().getId(), employee.getId())) {
                continue;
            }
            if (brandId != null && assignment.getBrand() != null
                    && !Objects.equals(assignment.getBrand().getId(), brandId)) {
                continue;
            }
            if (processId != null && assignment.getOperationalProcess() != null
                    && !Objects.equals(assignment.getOperationalProcess().getId(), processId)) {
                continue;
            }
            if (assignment.getStatus() != AssignmentStatus.ACTIVE) {
                continue;
            }
            if (!coversDate(assignment.getEffectiveFrom(), assignment.getEffectiveTo(), date)) {
                continue;
            }
            applicable.add(assignment);
        }
        if (applicable.isEmpty()) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.ASSIGNMENT_MISSING,
                    ConstraintType.HARD, "Employee has no active applicable assignment for the requested brand and process on the date."));
        } else if (applicable.size() > 1) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.DUPLICATE_ASSIGNMENT,
                    ConstraintType.HARD, "Employee has multiple overlapping active assignments for the same brand and process."));
        }

        List<com.datastraw.rosteriq.entity.EmployeeWeeklyOff> weeklyOffs =
                request.weeklyOffs() == null ? List.of() : request.weeklyOffs();
        for (com.datastraw.rosteriq.entity.EmployeeWeeklyOff weeklyOff : weeklyOffs) {
            if (weeklyOff == null || !Boolean.TRUE.equals(weeklyOff.getActive())) {
                continue;
            }
            if (employee != null && weeklyOff.getEmployee() != null
                    && !Objects.equals(weeklyOff.getEmployee().getId(), employee.getId())) {
                continue;
            }
            if (weeklyOff.getDayOfWeek() != date.getDayOfWeek()) {
                continue;
            }
            if (!coversDate(weeklyOff.getEffectiveFrom(), weeklyOff.getEffectiveTo(), date)) {
                continue;
            }
            if (weeklyOff.isPreferred()) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.PREFERRED_WEEKLY_OFF,
                        ConstraintType.SOFT, "Scheduled on a preferred weekly off to maintain coverage."));
            } else {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.WEEKLY_OFF_CONFLICT,
                        ConstraintType.HARD, "Date falls on an applicable weekly off."));
                break;
            }
        }

        List<com.datastraw.rosteriq.entity.EmployeeAvailability> availabilities =
                request.availabilities() == null ? List.of() : request.availabilities();
        for (com.datastraw.rosteriq.entity.EmployeeAvailability availability : availabilities) {
            if (availability == null) {
                continue;
            }
            if (employee != null && availability.getEmployee() != null
                    && !Objects.equals(availability.getEmployee().getId(), employee.getId())) {
                continue;
            }
            if (!date.equals(availability.getDate())) {
                continue;
            }
            if (availability.getStatus() == AvailabilityStatus.UNAVAILABLE) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.AVAILABILITY_UNAVAILABLE,
                        ConstraintType.HARD, "Employee is marked unavailable on the date."));
            }
        }

        List<com.datastraw.rosteriq.entity.LeaveRequest> leaves =
                request.leaves() == null ? List.of() : request.leaves();
        for (com.datastraw.rosteriq.entity.LeaveRequest leave : leaves) {
            if (leave == null || leave.getStatus() != LeaveStatus.APPROVED) {
                continue;
            }
            if (employee != null && leave.getEmployee() != null
                    && !Objects.equals(leave.getEmployee().getId(), employee.getId())) {
                continue;
            }
            if (!date.isBefore(leave.getStartDate()) && !date.isAfter(leave.getEndDate())) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.LEAVE_CONFLICT,
                        ConstraintType.HARD, "Employee is on approved leave on the date."));
                break;
            }
        }

        com.datastraw.rosteriq.entity.BrandProcessRule rule = request.brandProcessRule();
        if (rule == null) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.RULE_MISSING,
                    ConstraintType.HARD, "No brand-process rule applies to the requested brand and process on the date."));
        } else {
            if (!Boolean.TRUE.equals(rule.getActive())) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.RULE_INACTIVE,
                        ConstraintType.HARD, "Brand-process rule is inactive."));
            }
            if (!coversDate(rule.getEffectiveFrom(), rule.getEffectiveTo(), date)) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.RULE_EXPIRED,
                        ConstraintType.HARD, "Brand-process rule is not effective on the date."));
            }
            if (rule.getOperatingDays() == null || !rule.getOperatingDays().contains(date.getDayOfWeek())) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.NON_OPERATING_DAY,
                        ConstraintType.HARD, "Date is not an operating day for the brand-process rule."));
            }
            boolean holiday = isHoliday(request.holidays(), request.region(), date);
            if (holiday && rule.getHolidayPolicy() == HolidayPolicy.HOLIDAYS_OFF) {
                violations.add(new SchedulingViolation(SchedulingViolationCodes.HOLIDAY_CONFLICT,
                        ConstraintType.HARD, "Date is a public holiday and the process is off on holidays."));
            }
        }

        int minimumStaff = resolveMinimumStaff(rule, request.coverageRequirements(), date);
        Integer availableCount = request.availableEligibleStaffCount();
        if (availableCount != null && availableCount < minimumStaff) {
            violations.add(new SchedulingViolation(SchedulingViolationCodes.INSUFFICIENT_COVERAGE,
                    ConstraintType.HARD, "Available eligible staff (" + availableCount
                            + ") is below the required minimum (" + minimumStaff + ")."));
        }

        boolean eligible = violations.stream().noneMatch(v -> v.constraintType() == ConstraintType.HARD);
        String explanation;
        if (eligible) {
            explanation = "Employee is eligible for the requested brand and process on " + date + ".";
        } else {
            StringBuilder sb = new StringBuilder("Employee is not eligible: ");
            for (int i = 0; i < violations.size(); i++) {
                if (i > 0) {
                    sb.append("; ");
                }
                sb.append(violations.get(i).message());
            }
            sb.append(".");
            explanation = sb.toString();
        }

        return new SchedulingFeasibilityResult(
                eligible, employeeId, date, brandId, processId,
                applicable.size() == 1 ? Objects.requireNonNullElse(applicable.getFirst().getAllocationPercentage(), 100) : 0,
                rule == null ? null : rule.getShiftStart(), rule == null ? null : rule.getShiftEnd(),
                List.copyOf(violations), explanation);
    }

    private boolean coversDate(LocalDate from, LocalDate to, LocalDate date) {
        if (from == null) {
            return false;
        }
        if (date.isBefore(from)) {
            return false;
        }
        if (to != null && date.isAfter(to)) {
            return false;
        }
        return true;
    }

    private boolean isHoliday(List<com.datastraw.rosteriq.entity.PublicHoliday> holidays, String region, LocalDate date) {
        if (holidays == null) {
            return false;
        }
        String normalizedRegion = normalize(region);
        for (com.datastraw.rosteriq.entity.PublicHoliday holiday : holidays) {
            if (holiday == null || holiday.getDate() == null || !holiday.getDate().equals(date)) {
                continue;
            }
            String holidayRegion = normalize(holiday.getRegion());
            if (holidayRegion == null) {
                return true;
            }
            if (normalizedRegion != null && holidayRegion.equals(normalizedRegion)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.toUpperCase();
    }

    private int resolveMinimumStaff(com.datastraw.rosteriq.entity.BrandProcessRule rule,
            List<com.datastraw.rosteriq.entity.CoverageRequirement> requirements, LocalDate date) {
        if (rule == null) {
            return 0;
        }
        int minimum = rule.getDefaultMinimumStaff() == null ? 0 : rule.getDefaultMinimumStaff();
        if (requirements == null) {
            return minimum;
        }
        com.datastraw.rosteriq.entity.CoverageRequirement selected = null;
        for (com.datastraw.rosteriq.entity.CoverageRequirement requirement : requirements) {
            if (requirement == null || requirement.getBrandProcessRule() == null
                    || !Objects.equals(requirement.getBrandProcessRule().getId(), rule.getId())) {
                continue;
            }
            if (requirement.getDayOfWeek() != date.getDayOfWeek()) {
                continue;
            }
            if (!coversDate(requirement.getEffectiveFrom(), requirement.getEffectiveTo(), date)) {
                continue;
            }
            if (selected == null || (requirement.getEffectiveFrom() != null
                    && (selected.getEffectiveFrom() == null
                            || requirement.getEffectiveFrom().isAfter(selected.getEffectiveFrom())))) {
                selected = requirement;
            }
        }
        if (selected != null) {
            minimum = selected.getMinimumStaff();
        }
        return minimum;
    }
}
