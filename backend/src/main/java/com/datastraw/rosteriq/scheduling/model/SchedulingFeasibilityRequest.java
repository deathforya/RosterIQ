package com.datastraw.rosteriq.scheduling.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.EmployeeAvailability;
import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;
import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.PublicHoliday;

public record SchedulingFeasibilityRequest(
        UUID employeeId,
        UUID brandId,
        UUID processId,
        LocalDate date,
        Employee employee,
        Brand brand,
        OperationalProcess process,
        List<EmployeeAssignment> assignments,
        List<EmployeeWeeklyOff> weeklyOffs,
        List<EmployeeAvailability> availabilities,
        List<LeaveRequest> leaves,
        List<PublicHoliday> holidays,
        BrandProcessRule brandProcessRule,
        List<CoverageRequirement> coverageRequirements,
        String region,
        Integer availableEligibleStaffCount) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private UUID employeeId;
        private UUID brandId;
        private UUID processId;
        private LocalDate date;
        private Employee employee;
        private Brand brand;
        private OperationalProcess process;
        private List<EmployeeAssignment> assignments;
        private List<EmployeeWeeklyOff> weeklyOffs;
        private List<EmployeeAvailability> availabilities;
        private List<LeaveRequest> leaves;
        private List<PublicHoliday> holidays;
        private BrandProcessRule brandProcessRule;
        private List<CoverageRequirement> coverageRequirements;
        private String region;
        private Integer availableEligibleStaffCount;

        public Builder employeeId(UUID employeeId) {
            this.employeeId = employeeId;
            return this;
        }

        public Builder brandId(UUID brandId) {
            this.brandId = brandId;
            return this;
        }

        public Builder processId(UUID processId) {
            this.processId = processId;
            return this;
        }

        public Builder date(LocalDate date) {
            this.date = date;
            return this;
        }

        public Builder employee(Employee employee) {
            this.employee = employee;
            return this;
        }

        public Builder brand(Brand brand) {
            this.brand = brand;
            return this;
        }

        public Builder process(OperationalProcess process) {
            this.process = process;
            return this;
        }

        public Builder assignments(List<EmployeeAssignment> assignments) {
            this.assignments = assignments;
            return this;
        }

        public Builder weeklyOffs(List<EmployeeWeeklyOff> weeklyOffs) {
            this.weeklyOffs = weeklyOffs;
            return this;
        }

        public Builder availabilities(List<EmployeeAvailability> availabilities) {
            this.availabilities = availabilities;
            return this;
        }

        public Builder leaves(List<LeaveRequest> leaves) {
            this.leaves = leaves;
            return this;
        }

        public Builder holidays(List<PublicHoliday> holidays) {
            this.holidays = holidays;
            return this;
        }

        public Builder brandProcessRule(BrandProcessRule brandProcessRule) {
            this.brandProcessRule = brandProcessRule;
            return this;
        }

        public Builder coverageRequirements(List<CoverageRequirement> coverageRequirements) {
            this.coverageRequirements = coverageRequirements;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder availableEligibleStaffCount(Integer count) {
            this.availableEligibleStaffCount = count;
            return this;
        }

        public SchedulingFeasibilityRequest build() {
            return new SchedulingFeasibilityRequest(
                    employeeId, brandId, processId, date, employee, brand, process,
                    assignments, weeklyOffs, availabilities, leaves, holidays,
                    brandProcessRule, coverageRequirements, region, availableEligibleStaffCount);
        }
    }
}
