package com.datastraw.rosteriq.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.EmployeeAvailability;
import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;
import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.scheduling.engine.SchedulingFeasibilityEngine;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityRequest;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;
import com.datastraw.rosteriq.scheduling.model.SchedulingViolationCodes;
import com.datastraw.rosteriq.support.DomainFixtures;

class SchedulingFeasibilityEngineTest {

    private final SchedulingFeasibilityEngine engine = new SchedulingFeasibilityEngine();
    private final LocalDate date = LocalDate.of(2026, 6, 15); // Monday

    private Scenario base() {
        Pod pod = DomainFixtures.pod("Pod A");
        Employee employee = DomainFixtures.employee("E001", "Alice", "alice@test.com", pod);
        Brand brand = DomainFixtures.brand("Brand A");
        OperationalProcess process = DomainFixtures.process("Support", "SUP");
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setEmployee(employee);
        assignment.setBrand(brand);
        assignment.setOperationalProcess(process);
        assignment.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        assignment.setEffectiveTo(null);
        assignment.setAllocationPercentage(100);
        assignment.setPrimaryAssignment(Boolean.TRUE);
        assignment.setStatus(AssignmentStatus.ACTIVE);

        BrandProcessRule rule = new BrandProcessRule();
        rule.setId(UUID.randomUUID());
        rule.setBrand(brand);
        rule.setOperationalProcess(process);
        rule.setOperatingDays(new java.util.HashSet<>(List.of(DayOfWeek.MONDAY)));
        rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule.setActive(Boolean.TRUE);
        rule.setDefaultMinimumStaff(1);
        rule.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        rule.setEffectiveTo(null);

        return new Scenario(employee, brand, process, assignment, rule);
    }

    private record Scenario(Employee employee, Brand brand, OperationalProcess process,
            EmployeeAssignment assignment, BrandProcessRule rule) {
    }

    private SchedulingFeasibilityRequest request(Scenario s, List<EmployeeWeeklyOff> weeklyOffs,
            List<EmployeeAvailability> availabilities, List<LeaveRequest> leaves,
            List<PublicHoliday> holidays, List<CoverageRequirement> coverage, Integer availableCount) {
        return SchedulingFeasibilityRequest.builder()
                .employeeId(s.employee().getId())
                .brandId(s.brand().getId())
                .processId(s.process().getId())
                .date(date)
                .employee(s.employee())
                .brand(s.brand())
                .process(s.process())
                .assignments(List.of(s.assignment()))
                .weeklyOffs(weeklyOffs)
                .availabilities(availabilities)
                .leaves(leaves)
                .holidays(holidays)
                .brandProcessRule(s.rule())
                .coverageRequirements(coverage)
                .region("IN")
                .availableEligibleStaffCount(availableCount)
                .build();
    }

    @Test
    void activeEligibleEmployee() {
        Scenario s = base();
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertTrue(result.eligible());
        assertTrue(result.violations().isEmpty());
    }

    @Test
    void inactiveEmployee() {
        Scenario s = base();
        s.employee().setStatus(EmployeeStatus.INACTIVE);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.EMPLOYEE_INACTIVE)));
    }

    @Test
    void employeeWithoutApplicableAssignment() {
        Scenario s = base();
        SchedulingFeasibilityRequest req = SchedulingFeasibilityRequest.builder()
                .employeeId(s.employee().getId())
                .brandId(s.brand().getId())
                .processId(s.process().getId())
                .date(date)
                .employee(s.employee())
                .brand(s.brand())
                .process(s.process())
                .assignments(List.of())
                .weeklyOffs(List.of())
                .availabilities(List.of())
                .leaves(List.of())
                .holidays(List.of())
                .brandProcessRule(s.rule())
                .coverageRequirements(List.of())
                .region("IN")
                .availableEligibleStaffCount(1)
                .build();
        SchedulingFeasibilityResult result = engine.evaluate(req);
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.ASSIGNMENT_MISSING)));
    }

    @Test
    void assignmentOutsideEffectivePeriod() {
        Scenario s = base();
        s.assignment().setEffectiveFrom(LocalDate.of(2027, 1, 1));
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.ASSIGNMENT_MISSING)));
    }

    @Test
    void weeklyOffConflict() {
        Scenario s = base();
        EmployeeWeeklyOff wo = new EmployeeWeeklyOff();
        wo.setId(UUID.randomUUID());
        wo.setEmployee(s.employee());
        wo.setDayOfWeek(DayOfWeek.MONDAY);
        wo.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        wo.setEffectiveTo(null);
        wo.setActive(Boolean.TRUE);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(wo), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.WEEKLY_OFF_CONFLICT)));
    }

    @Test
    void unavailableEmployee() {
        Scenario s = base();
        EmployeeAvailability avail = new EmployeeAvailability();
        avail.setId(UUID.randomUUID());
        avail.setEmployee(s.employee());
        avail.setDate(date);
        avail.setStatus(AvailabilityStatus.UNAVAILABLE);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(avail), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.AVAILABILITY_UNAVAILABLE)));
    }

    @Test
    void approvedLeaveConflict() {
        Scenario s = base();
        LeaveRequest leave = new LeaveRequest();
        leave.setId(UUID.randomUUID());
        leave.setEmployee(s.employee());
        leave.setLeaveType(LeaveType.PLANNED_LEAVE);
        leave.setStartDate(date);
        leave.setEndDate(date);
        leave.setStatus(LeaveStatus.APPROVED);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(leave), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.LEAVE_CONFLICT)));
    }

    @Test
    void pendingLeaveDoesNotBlock() {
        Scenario s = base();
        LeaveRequest leave = new LeaveRequest();
        leave.setId(UUID.randomUUID());
        leave.setEmployee(s.employee());
        leave.setLeaveType(LeaveType.PLANNED_LEAVE);
        leave.setStartDate(date);
        leave.setEndDate(date);
        leave.setStatus(LeaveStatus.PENDING);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(leave), List.of(), List.of(), 1));
        assertTrue(result.eligible());
    }

    @Test
    void rejectedAndCancelledLeaveDoNotBlock() {
        Scenario s = base();
        LeaveRequest rejected = new LeaveRequest();
        rejected.setId(UUID.randomUUID());
        rejected.setEmployee(s.employee());
        rejected.setLeaveType(LeaveType.PLANNED_LEAVE);
        rejected.setStartDate(date);
        rejected.setEndDate(date);
        rejected.setStatus(LeaveStatus.REJECTED);
        LeaveRequest cancelled = new LeaveRequest();
        cancelled.setId(UUID.randomUUID());
        cancelled.setEmployee(s.employee());
        cancelled.setLeaveType(LeaveType.PLANNED_LEAVE);
        cancelled.setStartDate(date);
        cancelled.setEndDate(date);
        cancelled.setStatus(LeaveStatus.CANCELLED);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(rejected, cancelled), List.of(), List.of(), 1));
        assertTrue(result.eligible());
    }

    @Test
    void publicHolidayConflict() {
        Scenario s = base();
        s.rule().setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Holiday");
        holiday.setDate(date);
        holiday.setRegion("IN");
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(holiday), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.HOLIDAY_CONFLICT)));
    }

    @Test
    void globalHolidayAppliesRegardlessOfRegion() {
        Scenario s = base();
        s.rule().setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Global");
        holiday.setDate(date);
        holiday.setRegion(null);
        SchedulingFeasibilityRequest req = request(s, List.of(), List.of(), List.of(), List.of(holiday), List.of(), 1);
        // override region to a different one
        req = SchedulingFeasibilityRequest.builder()
                .employeeId(req.employeeId()).brandId(req.brandId()).processId(req.processId()).date(req.date())
                .employee(req.employee()).brand(req.brand()).process(req.process())
                .assignments(req.assignments()).weeklyOffs(req.weeklyOffs()).availabilities(req.availabilities())
                .leaves(req.leaves()).holidays(req.holidays()).brandProcessRule(req.brandProcessRule())
                .coverageRequirements(req.coverageRequirements()).region("US").availableEligibleStaffCount(1).build();
        SchedulingFeasibilityResult result = engine.evaluate(req);
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.HOLIDAY_CONFLICT)));
    }

    @Test
    void regionSpecificHolidayDoesNotApplyToOtherRegion() {
        Scenario s = base();
        s.rule().setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Regional");
        holiday.setDate(date);
        holiday.setRegion("US");
        SchedulingFeasibilityRequest req = request(s, List.of(), List.of(), List.of(), List.of(holiday), List.of(), 1);
        // region IN -> holiday region US should not apply
        SchedulingFeasibilityResult result = engine.evaluate(req);
        assertTrue(result.eligible());
    }

    @Test
    void nonOperatingDay() {
        Scenario s = base();
        s.rule().setOperatingDays(new java.util.HashSet<>(List.of(DayOfWeek.TUESDAY)));
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.NON_OPERATING_DAY)));
    }

    @Test
    void expiredOrInactiveRule() {
        Scenario s = base();
        s.rule().setActive(Boolean.FALSE);
        SchedulingFeasibilityResult inactive = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(inactive.eligible());
        assertTrue(inactive.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.RULE_INACTIVE)));

        Scenario s2 = base();
        s2.rule().setEffectiveTo(LocalDate.of(2025, 12, 31));
        SchedulingFeasibilityResult expired = engine.evaluate(request(s2, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(expired.eligible());
        assertTrue(expired.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.RULE_EXPIRED)));
    }

    @Test
    void insufficientCoverage() {
        Scenario s = base();
        s.rule().setDefaultMinimumStaff(2);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.INSUFFICIENT_COVERAGE)));
    }

    @Test
    void coverageRequirementOverride() {
        Scenario s = base();
        CoverageRequirement cr = new CoverageRequirement();
        cr.setId(UUID.randomUUID());
        cr.setBrandProcessRule(s.rule());
        cr.setDayOfWeek(DayOfWeek.MONDAY);
        cr.setMinimumStaff(3);
        cr.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        cr.setEffectiveTo(null);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(cr), 2));
        assertFalse(result.eligible());
        assertTrue(result.violations().stream().anyMatch(v -> v.code().equals(SchedulingViolationCodes.INSUFFICIENT_COVERAGE)));
    }

    @Test
    void multipleSimultaneousConflicts() {
        Scenario s = base();
        s.employee().setStatus(EmployeeStatus.INACTIVE);
        EmployeeWeeklyOff wo = new EmployeeWeeklyOff();
        wo.setId(UUID.randomUUID());
        wo.setEmployee(s.employee());
        wo.setDayOfWeek(DayOfWeek.MONDAY);
        wo.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        wo.setEffectiveTo(null);
        wo.setActive(Boolean.TRUE);
        EmployeeAvailability avail = new EmployeeAvailability();
        avail.setId(UUID.randomUUID());
        avail.setEmployee(s.employee());
        avail.setDate(date);
        avail.setStatus(AvailabilityStatus.UNAVAILABLE);
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(wo), List.of(avail), List.of(), List.of(), List.of(), 1));
        assertFalse(result.eligible());
        assertTrue(result.violations().size() >= 3);
    }

    @Test
    void deterministicResultsAcrossRepeatedExecutions() {
        Scenario s = base();
        SchedulingFeasibilityResult r1 = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        SchedulingFeasibilityResult r2 = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(), List.of(), 1));
        assertEquals(r1.eligible(), r2.eligible());
        assertEquals(r1.violations().size(), r2.violations().size());
        assertEquals(r1.explanation(), r2.explanation());
    }

    @Test
    void workOnPublicHolidaysAllowsHoliday() {
        Scenario s = base();
        s.rule().setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Holiday");
        holiday.setDate(date);
        holiday.setRegion("IN");
        SchedulingFeasibilityResult result = engine.evaluate(request(s, List.of(), List.of(), List.of(), List.of(holiday), List.of(), 1));
        assertTrue(result.eligible());
    }
}
