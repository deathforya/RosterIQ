package com.datastraw.rosteriq.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.support.DomainFixtures;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class EntityValidationTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static Set<String> properties(Object entity) {
        return VALIDATOR.validate(entity).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void validatesEmployeeIdentityFields() {
        Pod pod = DomainFixtures.pod("Validation Pod");
        Employee employee = DomainFixtures.employee("E-1", "Asha", "asha@example.com", pod);
        employee.setEmployeeCode("!");
        employee.setEmail("not-an-email");
        employee.setFirstName("  ");
        employee.setLastName("");

        assertThat(properties(employee)).contains(
                "employeeCode", "email", "firstName", "lastName");
    }

    @Test
    void rejectsRelievingDateBeforeJoiningDate() {
        Employee employee = DomainFixtures.employee(
                "EMP-100", "Ravi", "ravi@example.com", DomainFixtures.pod("Validation Pod"));
        employee.setJoiningDate(LocalDate.of(2024, 6, 1));
        employee.setRelievingDate(LocalDate.of(2024, 5, 31));

        assertThat(properties(employee)).contains("employmentPeriodValid");

        employee.setRelievingDate(LocalDate.of(2024, 6, 1));
        assertThat(properties(employee)).doesNotContain("employmentPeriodValid");
    }

    @Test
    void requiresAllocationPercentageBetweenOneAndHundred() {
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setEmployee(DomainFixtures.employee(
                "EMP-101", "Meera", "meera@example.com", DomainFixtures.pod("Validation Pod")));
        assignment.setBrand(DomainFixtures.brand("Validation Brand"));
        assignment.setOperationalProcess(DomainFixtures.process("Validation Process", "VP"));
        assignment.setAllocationPercentage(0);
        assignment.setPrimaryAssignment(Boolean.TRUE);
        assignment.setStatus(AssignmentStatus.ACTIVE);
        assignment.setEffectiveFrom(LocalDate.of(2024, 1, 1));

        assertThat(properties(assignment)).contains("allocationPercentage");

        assignment.setAllocationPercentage(101);
        assertThat(properties(assignment)).contains("allocationPercentage");

        assignment.setAllocationPercentage(100);
        assertThat(properties(assignment)).doesNotContain("allocationPercentage");
    }

    @Test
    void rejectsAssignmentEndDateBeforeStartDate() {
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setEmployee(DomainFixtures.employee(
                "EMP-102", "Arjun", "arjun@example.com", DomainFixtures.pod("Validation Pod")));
        assignment.setBrand(DomainFixtures.brand("Validation Brand"));
        assignment.setOperationalProcess(DomainFixtures.process("Validation Process", "VP"));
        assignment.setAllocationPercentage(50);
        assignment.setPrimaryAssignment(Boolean.FALSE);
        assignment.setStatus(AssignmentStatus.ACTIVE);
        assignment.setEffectiveFrom(LocalDate.of(2024, 5, 1));
        assignment.setEffectiveTo(LocalDate.of(2024, 4, 30));

        assertThat(properties(assignment)).contains("effectivePeriodValid");
    }

    @Test
    void requiresPositiveMinimumStaffing() {
        BrandProcessRule rule = new BrandProcessRule();
        rule.setBrand(DomainFixtures.brand("Validation Brand"));
        rule.setOperationalProcess(DomainFixtures.process("Validation Process", "VP"));
        rule.setOperatingDays(Set.of(DayOfWeek.MONDAY));
        rule.setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        rule.setActive(Boolean.TRUE);
        rule.setDefaultMinimumStaff(0);
        rule.setEffectiveFrom(LocalDate.of(2024, 1, 1));

        assertThat(properties(rule)).contains("defaultMinimumStaff");

        CoverageRequirement coverage = new CoverageRequirement();
        coverage.setBrandProcessRule(rule);
        coverage.setDayOfWeek(DayOfWeek.MONDAY);
        coverage.setMinimumStaff(0);
        coverage.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        coverage.setEffectiveTo(LocalDate.of(2023, 12, 31));

        assertThat(properties(coverage))
                .contains("minimumStaff", "effectivePeriodValid");
    }

    @Test
    void rejectsLeaveEndDateBeforeStartDate() {
        LeaveRequest leave = new LeaveRequest();
        leave.setEmployee(DomainFixtures.employee(
                "EMP-103", "Neha", "neha@example.com", DomainFixtures.pod("Validation Pod")));
        leave.setLeaveType(LeaveType.PLANNED_LEAVE);
        leave.setStatus(LeaveStatus.APPROVED);
        leave.setStartDate(LocalDate.of(2024, 8, 10));
        leave.setEndDate(LocalDate.of(2024, 8, 9));

        assertThat(properties(leave)).contains("leavePeriodValid");

        leave.setEndDate(LocalDate.of(2024, 8, 12));
        assertThat(properties(leave)).doesNotContain("leavePeriodValid");
    }

    @Test
    void rejectsWeeklyOffWithEndDateBeforeStartDate() {
        EmployeeWeeklyOff weeklyOff = new EmployeeWeeklyOff();
        weeklyOff.setEmployee(DomainFixtures.employee(
                "EMP-104", "Kiran", "kiran@example.com", DomainFixtures.pod("Validation Pod")));
        weeklyOff.setDayOfWeek(DayOfWeek.SUNDAY);
        weeklyOff.setActive(Boolean.TRUE);
        weeklyOff.setEffectiveFrom(LocalDate.of(2024, 3, 1));
        weeklyOff.setEffectiveTo(LocalDate.of(2024, 2, 29));

        assertThat(properties(weeklyOff)).contains("effectivePeriodValid");

        weeklyOff.setEffectiveTo(null);
        assertThat(properties(weeklyOff)).doesNotContain("effectivePeriodValid");
    }

    @Test
    void rejectsPodLeadWhoBelongsToAnotherPod() {
        Pod ownPod = DomainFixtures.pod("Own Pod");
        ownPod.setId(UUID.randomUUID());
        Pod otherPod = DomainFixtures.pod("Other Pod");
        Employee lead = DomainFixtures.employee(
                "EMP-105", "Suresh", "suresh@example.com", otherPod);

        ownPod.setLead(lead);
        assertThat(properties(ownPod)).contains("leadValid");

        lead.setPod(ownPod);
        assertThat(properties(ownPod)).doesNotContain("leadValid");
    }

    @Test
    void acceptsPodWithoutLeadDuringBootstrap() {
        Pod pod = DomainFixtures.pod("New Pod");
        assertThat(properties(pod)).doesNotContain("leadValid");
    }

    @Test
    void validatesRequiredNamesAndStatuses() {
        Pod pod = DomainFixtures.pod("Pod");
        pod.setName("");
        Brand brand = DomainFixtures.brand("Brand");
        brand.setName(" ");
        brand.setStatus(BrandStatus.ACTIVE);
        OperationalProcess process = DomainFixtures.process("Process", "PC");
        process.setCode("!");
        process.setStatus(ProcessStatus.ACTIVE);
        Employee employee = DomainFixtures.employee("EMP-106", "Anil", "anil@example.com", pod);
        employee.setStatus(EmployeeStatus.ACTIVE);

        assertThat(properties(pod)).contains("name");
        assertThat(properties(brand)).contains("name");
        assertThat(properties(process)).contains("code");
        assertThat(properties(employee)).doesNotContain("status");
    }
}
