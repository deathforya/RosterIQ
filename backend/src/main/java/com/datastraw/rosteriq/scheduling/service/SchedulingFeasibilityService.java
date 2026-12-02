package com.datastraw.rosteriq.scheduling.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.exception.ResourceNotFoundException;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.CoverageRequirementRepository;
import com.datastraw.rosteriq.repository.EmployeeAssignmentRepository;
import com.datastraw.rosteriq.repository.EmployeeAvailabilityRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.EmployeeWeeklyOffRepository;
import com.datastraw.rosteriq.repository.LeaveRequestRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.PublicHolidayRepository;
import com.datastraw.rosteriq.scheduling.engine.SchedulingFeasibilityEngine;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityRequest;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;

@Service
@Transactional(readOnly = true)
public class SchedulingFeasibilityService {

    private final EmployeeRepository employeeRepository;
    private final BrandRepository brandRepository;
    private final OperationalProcessRepository operationalProcessRepository;
    private final EmployeeAssignmentRepository employeeAssignmentRepository;
    private final EmployeeWeeklyOffRepository employeeWeeklyOffRepository;
    private final EmployeeAvailabilityRepository employeeAvailabilityRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PublicHolidayRepository publicHolidayRepository;
    private final BrandProcessRuleRepository brandProcessRuleRepository;
    private final CoverageRequirementRepository coverageRequirementRepository;
    private final SchedulingFeasibilityEngine engine;

    public SchedulingFeasibilityService(EmployeeRepository employeeRepository,
            BrandRepository brandRepository,
            OperationalProcessRepository operationalProcessRepository,
            EmployeeAssignmentRepository employeeAssignmentRepository,
            EmployeeWeeklyOffRepository employeeWeeklyOffRepository,
            EmployeeAvailabilityRepository employeeAvailabilityRepository,
            LeaveRequestRepository leaveRequestRepository,
            PublicHolidayRepository publicHolidayRepository,
            BrandProcessRuleRepository brandProcessRuleRepository,
            CoverageRequirementRepository coverageRequirementRepository) {
        this.employeeRepository = employeeRepository;
        this.brandRepository = brandRepository;
        this.operationalProcessRepository = operationalProcessRepository;
        this.employeeAssignmentRepository = employeeAssignmentRepository;
        this.employeeWeeklyOffRepository = employeeWeeklyOffRepository;
        this.employeeAvailabilityRepository = employeeAvailabilityRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.publicHolidayRepository = publicHolidayRepository;
        this.brandProcessRuleRepository = brandProcessRuleRepository;
        this.coverageRequirementRepository = coverageRequirementRepository;
        this.engine = new SchedulingFeasibilityEngine();
    }

    public SchedulingFeasibilityResult evaluate(UUID employeeId, UUID brandId, UUID processId, LocalDate date) {
        return evaluate(employeeId, brandId, processId, date, null);
    }

    public SchedulingFeasibilityResult evaluate(UUID employeeId, UUID brandId, UUID processId, LocalDate date,
            String region) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found: " + brandId));
        OperationalProcess process = operationalProcessRepository.findById(processId)
                .orElseThrow(() -> new ResourceNotFoundException("Operational process not found: " + processId));

        var activeRule = brandProcessRuleRepository.findActiveRuleOnDate(brandId, processId, date);

        SchedulingFeasibilityRequest request = SchedulingFeasibilityRequest.builder()
                .employeeId(employeeId)
                .brandId(brandId)
                .processId(processId)
                .date(date)
                .employee(employee)
                .brand(brand)
                .process(process)
                .assignments(employeeAssignmentRepository.findByEmployeeId(employeeId))
                .weeklyOffs(employeeWeeklyOffRepository.findByEmployeeId(employeeId))
                .availabilities(employeeAvailabilityRepository.findByEmployeeId(employeeId))
                .leaves(leaveRequestRepository.findByEmployeeId(employeeId))
                .holidays(publicHolidayRepository.findByDate(date))
                .brandProcessRule(activeRule.orElse(null))
                .coverageRequirements(activeRule
                        .map(rule -> coverageRequirementRepository.findByBrandProcessRuleId(rule.getId()))
                        .orElse(List.of()))
                .region(region)
                .availableEligibleStaffCount(null)
                .build();

        return engine.evaluate(request);
    }
}
