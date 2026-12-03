package com.datastraw.rosteriq.scheduling.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.RosterIssue;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;
import com.datastraw.rosteriq.entity.enums.RosterIssueSeverity;
import com.datastraw.rosteriq.entity.enums.RosterIssueStatus;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.CoverageRequirementRepository;
import com.datastraw.rosteriq.repository.EmployeeAssignmentRepository;
import com.datastraw.rosteriq.repository.EmployeeAvailabilityRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.EmployeeWeeklyOffRepository;
import com.datastraw.rosteriq.repository.LeaveRequestRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.PublicHolidayRepository;
import com.datastraw.rosteriq.repository.RosterEntryRepository;
import com.datastraw.rosteriq.repository.RosterIssueRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.scheduling.coverage.CoveragePlanner;
import com.datastraw.rosteriq.scheduling.engine.SchedulingFeasibilityEngine;
import com.datastraw.rosteriq.scheduling.model.DailyAllocation;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityRequest;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;

@Service
@Transactional
public class MonthlyRosterGenerationService {

    public record RosterGenerationResult(UUID rosterId, int totalEntries, int uncoveredCount, int issueCount) {
    }

    private record Candidate(Employee employee, SchedulingFeasibilityResult feasibility) {}

    private static class Requirement {
        final Brand brand;
        final OperationalProcess process;
        final BrandProcessRule rule;
        final LocalDate date;
        final int minimumStaff;
        final List<Candidate> eligible = new ArrayList<>();

        Requirement(Brand brand, OperationalProcess process, BrandProcessRule rule, LocalDate date, int minimumStaff) {
            this.brand = brand;
            this.process = process;
            this.rule = rule;
            this.date = date;
            this.minimumStaff = minimumStaff;
        }
    }

    private final EmployeeRepository employeeRepository;
    private final BrandRepository brandRepository;
    private final OperationalProcessRepository operationalProcessRepository;
    private final PodRepository podRepository;
    private final EmployeeAssignmentRepository employeeAssignmentRepository;
    private final EmployeeWeeklyOffRepository employeeWeeklyOffRepository;
    private final EmployeeAvailabilityRepository employeeAvailabilityRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PublicHolidayRepository publicHolidayRepository;
    private final BrandProcessRuleRepository brandProcessRuleRepository;
    private final CoverageRequirementRepository coverageRequirementRepository;
    private final RosterRepository rosterRepository;
    private final RosterEntryRepository rosterEntryRepository;
    private final RosterIssueRepository rosterIssueRepository;
    private final SchedulingFeasibilityEngine engine;

    public MonthlyRosterGenerationService(EmployeeRepository employeeRepository,
            BrandRepository brandRepository,
            OperationalProcessRepository operationalProcessRepository,
            PodRepository podRepository,
            EmployeeAssignmentRepository employeeAssignmentRepository,
            EmployeeWeeklyOffRepository employeeWeeklyOffRepository,
            EmployeeAvailabilityRepository employeeAvailabilityRepository,
            LeaveRequestRepository leaveRequestRepository,
            PublicHolidayRepository publicHolidayRepository,
            BrandProcessRuleRepository brandProcessRuleRepository,
            CoverageRequirementRepository coverageRequirementRepository,
            RosterRepository rosterRepository,
            RosterEntryRepository rosterEntryRepository,
            RosterIssueRepository rosterIssueRepository) {
        this.employeeRepository = employeeRepository;
        this.brandRepository = brandRepository;
        this.operationalProcessRepository = operationalProcessRepository;
        this.podRepository = podRepository;
        this.employeeAssignmentRepository = employeeAssignmentRepository;
        this.employeeWeeklyOffRepository = employeeWeeklyOffRepository;
        this.employeeAvailabilityRepository = employeeAvailabilityRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.publicHolidayRepository = publicHolidayRepository;
        this.brandProcessRuleRepository = brandProcessRuleRepository;
        this.coverageRequirementRepository = coverageRequirementRepository;
        this.rosterRepository = rosterRepository;
        this.rosterEntryRepository = rosterEntryRepository;
        this.rosterIssueRepository = rosterIssueRepository;
        this.engine = new SchedulingFeasibilityEngine();
    }

    public RosterGenerationResult generate(int year, int month, UUID brandId, UUID podId, String region) {
        if (month < 1 || month > 12) {
            throw new BusinessValidationException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new BusinessValidationException("Year is out of supported range");
        }

        if (rosterRepository.existsByYearAndMonthAndBrandIdAndPodId(year, month, brandId, podId)) {
            throw new BusinessValidationException("A roster already exists for the requested scope and period");
        }

        List<Employee> allEmployees = employeeRepository.findAll();
        List<Employee> employees = new ArrayList<>();
        for (Employee e : allEmployees) {
            if (e.getStatus() != EmployeeStatus.ACTIVE) {
                continue;
            }
            if (podId != null && (e.getPod() == null || !podId.equals(e.getPod().getId()))) {
                continue;
            }
            employees.add(e);
        }

        List<BrandProcessRule> rules = brandProcessRuleRepository.findAll();
        List<BrandProcessRule> scopedRules = new ArrayList<>();
        for (BrandProcessRule r : rules) {
            if (brandId != null && (r.getBrand() == null || !brandId.equals(r.getBrand().getId()))) {
                continue;
            }
            scopedRules.add(r);
        }

        List<EmployeeAssignment> allAssignments = employeeAssignmentRepository.findAll();
        List<EmployeeWeeklyOff> allWeeklyOffs = employeeWeeklyOffRepository.findAll();
        List<EmployeeAvailability> allAvailabilities = employeeAvailabilityRepository.findAll();
        List<LeaveRequest> allLeaves = leaveRequestRepository.findAll();
        List<PublicHoliday> allHolidays = publicHolidayRepository.findAll();

        Map<UUID, List<EmployeeAssignment>> assignmentsByEmployee = groupAssignments(allAssignments);
        Map<UUID, List<EmployeeWeeklyOff>> weeklyOffsByEmployee = groupWeeklyOffs(allWeeklyOffs);
        Map<UUID, List<EmployeeAvailability>> availabilitiesByEmployee = groupAvailabilities(allAvailabilities);
        Map<UUID, List<LeaveRequest>> leavesByEmployee = groupLeaves(allLeaves);

        LocalDate firstDay = LocalDate.of(year, month, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());

        Map<UUID, List<CoverageRequirement>> coverageByRule = new HashMap<>();
        for (BrandProcessRule rule : scopedRules) {
            if (rule.getId() != null) {
                coverageByRule.put(rule.getId(), coverageRequirementsFor(rule));
            }
        }

        List<CoveragePlanner.CoverageSlot> slots = CoveragePlanner.build(
                scopedRules, firstDay, lastDay, allHolidays, region, coverageByRule);
        if (podId != null) {
            List<EmployeeAssignment> podAssignments = employees.stream()
                    .flatMap(employee -> assignmentsByEmployee.getOrDefault(employee.getId(), List.of()).stream())
                    .toList();
            slots = CoveragePlanner.forPod(slots, podAssignments, firstDay, lastDay);
        }

        List<Requirement> requirements = new ArrayList<>();
        for (CoveragePlanner.CoverageSlot slot : slots) {
            requirements.add(new Requirement(slot.brand(), slot.process(), slot.rule(),
                    slot.date(), slot.minimumStaff()));
        }

        for (Requirement req : requirements) {
            for (Employee emp : employees) {
                SchedulingFeasibilityRequest request = SchedulingFeasibilityRequest.builder()
                        .employeeId(emp.getId())
                        .brandId(req.brand.getId())
                        .processId(req.process.getId())
                        .date(req.date)
                        .employee(emp)
                        .brand(req.brand)
                        .process(req.process)
                        .assignments(assignmentsByEmployee.getOrDefault(emp.getId(), List.of()))
                        .weeklyOffs(weeklyOffsByEmployee.getOrDefault(emp.getId(), List.of()))
                        .availabilities(availabilitiesByEmployee.getOrDefault(emp.getId(), List.of()))
                        .leaves(leavesByEmployee.getOrDefault(emp.getId(), List.of()))
                        .holidays(allHolidays)
                        .brandProcessRule(req.rule)
                        .coverageRequirements(coverageByRule.getOrDefault(req.rule.getId(), List.of()))
                        .region(region)
                        .availableEligibleStaffCount(null)
                        .build();
                SchedulingFeasibilityResult result = engine.evaluate(request);
                if (result.eligible()) {
                    req.eligible.add(new Candidate(emp, result));
                }
            }
        }

        requirements.sort(Comparator
                .comparingInt((Requirement r) -> r.eligible.size())
                .thenComparing(r -> r.date)
                .thenComparing(r -> r.brand.getId().toString())
                .thenComparing(r -> r.process.getId().toString()));

        Map<UUID, Integer> workload = new HashMap<>();
        for (Employee e : employees) {
            workload.put(e.getId(), 0);
        }

        Roster roster = new Roster();
        roster.setId(UUID.randomUUID());
        roster.setMonth(month);
        roster.setYear(year);
        roster.setRegion(region);
        roster.setBrand(brandId == null ? null : brandRepository.findById(brandId).orElse(null));
        roster.setPod(podId == null ? null : podRepository.findById(podId).orElse(null));
        roster.setStatus(RosterStatus.DRAFT);
        roster.setGeneratedAt(LocalDateTime.now());
        roster.setTotalEntries(0);
        roster.setUncoveredCount(0);
        roster.setIssueCount(0);
        rosterRepository.save(roster);

        List<RosterEntry> entries = new ArrayList<>();
        List<RosterIssue> issues = new ArrayList<>();
        DailyAllocation dailyAllocation = new DailyAllocation();
        int uncoveredCount = 0;

        for (Requirement req : requirements) {
            List<Candidate> candidates = new ArrayList<>(req.eligible.stream()
                    .filter(candidate -> dailyAllocation.conflict(candidate.feasibility()).isEmpty())
                    .toList());
            candidates.sort(Comparator
                    .comparingInt((Candidate candidate) -> candidate.feasibility().violations().size())
                    .thenComparingInt(candidate -> workload.getOrDefault(candidate.employee().getId(), 0))
                    .thenComparing(candidate -> candidate.employee().getEmployeeCode()));

            int toAssign = Math.min(req.minimumStaff, candidates.size());
            for (Candidate candidate : candidates.subList(0, toAssign)) {
                Employee emp = candidate.employee();
                RosterEntry entry = new RosterEntry();
                entry.setId(UUID.randomUUID());
                entry.setRoster(roster);
                entry.setEmployee(emp);
                entry.setBrand(req.brand);
                entry.setOperationalProcess(req.process);
                entry.setScheduledDate(req.date);
                entry.setStatus(RosterEntryStatus.SCHEDULED);
                entries.add(entry);
                workload.put(emp.getId(), workload.getOrDefault(emp.getId(), 0) + 1);
                dailyAllocation.add(candidate.feasibility());
                for (var violation : candidate.feasibility().violations()) {
                    issues.add(issue(roster, req, violation.code(), RosterIssueSeverity.SOFT,
                            emp.getFirstName() + " " + emp.getLastName() + ": " + violation.message()));
                }
            }
            if (toAssign < req.minimumStaff) {
                uncoveredCount++;
                issues.add(issue(roster, req, "INSUFFICIENT_COVERAGE", RosterIssueSeverity.HARD,
                        "Required " + req.minimumStaff + " employees for " + req.brand.getName() + "/"
                                + req.process.getName() + " on " + req.date + " but only " + toAssign
                                + " eligible employees fit the shift and remaining daily capacity."));
            }
        }

        for (RosterEntry entry : entries) {
            rosterEntryRepository.save(entry);
        }
        for (RosterIssue issue : issues) {
            rosterIssueRepository.save(issue);
        }

        roster.setTotalEntries(entries.size());
        roster.setUncoveredCount(uncoveredCount);
        roster.setIssueCount(issues.size());
        rosterRepository.save(roster);

        return new RosterGenerationResult(roster.getId(), entries.size(), uncoveredCount, issues.size());
    }

    private RosterIssue issue(Roster roster, Requirement requirement, String code, RosterIssueSeverity severity,
            String message) {
        RosterIssue issue = new RosterIssue();
        issue.setId(UUID.randomUUID());
        issue.setRoster(roster);
        issue.setIssueDate(requirement.date);
        issue.setBrand(requirement.brand);
        issue.setOperationalProcess(requirement.process);
        issue.setIssueCode(code);
        issue.setSeverity(severity);
        issue.setMessage(message);
        issue.setResolutionStatus(RosterIssueStatus.OPEN);
        return issue;
    }

    private List<CoverageRequirement> coverageRequirementsFor(BrandProcessRule rule) {
        if (rule == null || rule.getId() == null) {
            return List.of();
        }
        return coverageRequirementRepository.findByBrandProcessRuleId(rule.getId());
    }

    private Map<UUID, List<EmployeeAssignment>> groupAssignments(List<EmployeeAssignment> all) {
        Map<UUID, List<EmployeeAssignment>> map = new HashMap<>();
        for (EmployeeAssignment a : all) {
            if (a.getEmployee() == null) {
                continue;
            }
            map.computeIfAbsent(a.getEmployee().getId(), k -> new ArrayList<>()).add(a);
        }
        return map;
    }

    private Map<UUID, List<EmployeeWeeklyOff>> groupWeeklyOffs(List<EmployeeWeeklyOff> all) {
        Map<UUID, List<EmployeeWeeklyOff>> map = new HashMap<>();
        for (EmployeeWeeklyOff w : all) {
            if (w.getEmployee() == null) {
                continue;
            }
            map.computeIfAbsent(w.getEmployee().getId(), k -> new ArrayList<>()).add(w);
        }
        return map;
    }

    private Map<UUID, List<EmployeeAvailability>> groupAvailabilities(List<EmployeeAvailability> all) {
        Map<UUID, List<EmployeeAvailability>> map = new HashMap<>();
        for (EmployeeAvailability a : all) {
            if (a.getEmployee() == null) {
                continue;
            }
            map.computeIfAbsent(a.getEmployee().getId(), k -> new ArrayList<>()).add(a);
        }
        return map;
    }

    private Map<UUID, List<LeaveRequest>> groupLeaves(List<LeaveRequest> all) {
        Map<UUID, List<LeaveRequest>> map = new HashMap<>();
        for (LeaveRequest l : all) {
            if (l.getEmployee() == null) {
                continue;
            }
            map.computeIfAbsent(l.getEmployee().getId(), k -> new ArrayList<>()).add(l);
        }
        return map;
    }
}
