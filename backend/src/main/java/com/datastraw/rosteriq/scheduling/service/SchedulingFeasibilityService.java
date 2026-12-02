package com.datastraw.rosteriq.scheduling.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.support.DataAccessUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.datastraw.rosteriq.entity.RosterEntry;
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
import com.datastraw.rosteriq.scheduling.coverage.CoveragePlanner;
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

        return loadContext(Set.of(employeeId), Set.of(brandId), false, date, date, region)
                .evaluate(employee, brand, process, date);
    }

    public ValidationContext buildContext(List<RosterEntry> entries, UUID rosterBrandId,
            LocalDate firstDay, LocalDate lastDay, String region) {
        Set<UUID> employeeIds = new HashSet<>();
        Set<UUID> brandIds = new HashSet<>();
        if (rosterBrandId != null) {
            brandIds.add(rosterBrandId);
        }
        LocalDate from = firstDay;
        LocalDate to = lastDay;
        for (RosterEntry entry : entries) {
            employeeIds.add(entry.getEmployee().getId());
            brandIds.add(entry.getBrand().getId());
            LocalDate date = entry.getScheduledDate();
            if (date.isBefore(from)) from = date;
            if (date.isAfter(to)) to = date;
        }
        return loadContext(employeeIds, brandIds, rosterBrandId == null, from, to, region);
    }

    private ValidationContext loadContext(Set<UUID> employeeIds, Set<UUID> brandIds, boolean allBrands,
            LocalDate from, LocalDate to, String region) {
        List<BrandProcessRule> rules = brandProcessRuleRepository.findActiveForValidation(allBrands, brandIds, from, to);
        Set<UUID> ruleIds = rules.stream().map(BrandProcessRule::getId).collect(Collectors.toSet());
        return new ValidationContext(region, rules,
                ruleIds.isEmpty() ? List.of() : coverageRequirementRepository.findForValidation(ruleIds, from, to),
                publicHolidayRepository.findByDateBetween(from, to),
                employeeIds.isEmpty() ? List.of() : employeeAssignmentRepository.findForValidation(employeeIds, from, to),
                employeeIds.isEmpty() ? List.of() : employeeWeeklyOffRepository.findForValidation(employeeIds, from, to),
                employeeIds.isEmpty() ? List.of() : employeeAvailabilityRepository.findByEmployeeIdInAndDateBetween(employeeIds, from, to),
                employeeIds.isEmpty() ? List.of() : leaveRequestRepository.findForValidation(employeeIds, from, to));
    }

    public record RequiredCoverage(UUID brandId, UUID processId, LocalDate date, int minimumStaff) {}

    public static final class ValidationContext {
        private record BrandProcess(UUID brandId, UUID processId) {}

        private final SchedulingFeasibilityEngine engine = new SchedulingFeasibilityEngine();
        private final String region;
        private final List<BrandProcessRule> rules;
        private final List<PublicHoliday> holidays;
        private final Map<BrandProcess, List<BrandProcessRule>> rulesByPair;
        private final Map<UUID, List<CoverageRequirement>> coverageByRule;
        private final Map<LocalDate, List<PublicHoliday>> holidaysByDate;
        private final Map<UUID, List<EmployeeAssignment>> assignmentsByEmployee;
        private final Map<UUID, List<EmployeeWeeklyOff>> weeklyOffsByEmployee;
        private final Map<UUID, List<EmployeeAvailability>> availabilityByEmployee;
        private final Map<UUID, List<LeaveRequest>> leavesByEmployee;

        private ValidationContext(String region, List<BrandProcessRule> rules, List<CoverageRequirement> coverage,
                List<PublicHoliday> holidays, List<EmployeeAssignment> assignments, List<EmployeeWeeklyOff> weeklyOffs,
                List<EmployeeAvailability> availability, List<LeaveRequest> leaves) {
            this.region = region;
            this.rules = List.copyOf(rules);
            this.holidays = List.copyOf(holidays);
            rulesByPair = index(rules, r -> new BrandProcess(r.getBrand().getId(), r.getOperationalProcess().getId()));
            coverageByRule = index(coverage, c -> c.getBrandProcessRule().getId());
            holidaysByDate = index(holidays, PublicHoliday::getDate);
            assignmentsByEmployee = index(assignments, a -> a.getEmployee().getId());
            weeklyOffsByEmployee = index(weeklyOffs, w -> w.getEmployee().getId());
            availabilityByEmployee = index(availability, a -> a.getEmployee().getId());
            leavesByEmployee = index(leaves, l -> l.getEmployee().getId());
        }

        private static <K, V> Map<K, List<V>> index(List<V> rows, Function<V, K> key) {
            return Map.copyOf(rows.stream().collect(Collectors.groupingBy(key, Collectors.toUnmodifiableList())));
        }

        public SchedulingFeasibilityResult evaluate(RosterEntry entry) {
            return evaluate(entry.getEmployee(), entry.getBrand(), entry.getOperationalProcess(), entry.getScheduledDate());
        }

        private SchedulingFeasibilityResult evaluate(Employee employee, Brand brand, OperationalProcess process, LocalDate date) {
            UUID employeeId = employee.getId();
            BrandProcess pair = new BrandProcess(brand.getId(), process.getId());
            BrandProcessRule rule = DataAccessUtils.singleResult(rulesByPair.getOrDefault(pair, List.of()).stream()
                    .filter(r -> !date.isBefore(r.getEffectiveFrom())
                            && (r.getEffectiveTo() == null || !date.isAfter(r.getEffectiveTo())))
                    .toList());
            return engine.evaluate(SchedulingFeasibilityRequest.builder()
                    .employeeId(employeeId).brandId(brand.getId()).processId(process.getId()).date(date)
                    .employee(employee).brand(brand).process(process)
                    .assignments(assignmentsByEmployee.getOrDefault(employeeId, List.of()))
                    .weeklyOffs(weeklyOffsByEmployee.getOrDefault(employeeId, List.of()))
                    .availabilities(availabilityByEmployee.getOrDefault(employeeId, List.of()))
                    .leaves(leavesByEmployee.getOrDefault(employeeId, List.of()))
                    .holidays(holidaysByDate.getOrDefault(date, List.of()))
                    .brandProcessRule(rule)
                    .coverageRequirements(rule == null ? List.of() : coverageByRule.getOrDefault(rule.getId(), List.of()))
                    .region(region)
                    .build());
        }

        public List<RequiredCoverage> requiredCoverage(UUID rosterBrandId, LocalDate firstDay, LocalDate lastDay) {
            List<BrandProcessRule> coverageRules = rosterBrandId == null ? rules : rules.stream()
                    .filter(r -> r.getBrand().getId().equals(rosterBrandId)).toList();
            return CoveragePlanner.build(coverageRules, firstDay, lastDay, holidays, region, coverageByRule).stream()
                    .map(s -> new RequiredCoverage(s.brand().getId(), s.process().getId(), s.date(), s.minimumStaff()))
                    .toList();
        }
    }
}
