package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.dto.RosterDto;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.RosterIssue;
import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;
import com.datastraw.rosteriq.entity.enums.RosterIssueSeverity;
import com.datastraw.rosteriq.entity.enums.RosterIssueStatus;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.exception.ResourceNotFoundException;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.CoverageRequirementRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.PublicHolidayRepository;
import com.datastraw.rosteriq.repository.RosterEntryRepository;
import com.datastraw.rosteriq.repository.RosterIssueRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.RosterSpecifications;
import com.datastraw.rosteriq.scheduling.coverage.CoveragePlanner;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService.RosterGenerationResult;
import com.datastraw.rosteriq.scheduling.service.SchedulingFeasibilityService;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
public class RosterService {

    private final RosterRepository rosterRepository;
    private final RosterEntryRepository rosterEntryRepository;
    private final RosterIssueRepository rosterIssueRepository;
    private final EmployeeRepository employeeRepository;
    private final BrandRepository brandRepository;
    private final OperationalProcessRepository processRepository;
    private final BrandProcessRuleRepository ruleRepository;
    private final CoverageRequirementRepository coverageRequirementRepository;
    private final PublicHolidayRepository publicHolidayRepository;
    private final MonthlyRosterGenerationService generationService;
    private final SchedulingFeasibilityService feasibilityService;

    public RosterService(RosterRepository rosterRepository,
            RosterEntryRepository rosterEntryRepository,
            RosterIssueRepository rosterIssueRepository,
            EmployeeRepository employeeRepository,
            BrandRepository brandRepository,
            OperationalProcessRepository processRepository,
            BrandProcessRuleRepository ruleRepository,
            CoverageRequirementRepository coverageRequirementRepository,
            PublicHolidayRepository publicHolidayRepository,
            MonthlyRosterGenerationService generationService,
            SchedulingFeasibilityService feasibilityService) {
        this.rosterRepository = rosterRepository;
        this.rosterEntryRepository = rosterEntryRepository;
        this.rosterIssueRepository = rosterIssueRepository;
        this.employeeRepository = employeeRepository;
        this.brandRepository = brandRepository;
        this.processRepository = processRepository;
        this.ruleRepository = ruleRepository;
        this.coverageRequirementRepository = coverageRequirementRepository;
        this.publicHolidayRepository = publicHolidayRepository;
        this.generationService = generationService;
        this.feasibilityService = feasibilityService;
    }

    public Page<RosterDto.Response> list(Integer month, Integer year, UUID brandId, UUID podId,
            RosterStatus status, Pageable pageable) {
        AccountIdentity identity = AccountIdentity.current();
        UUID effectivePodId = podId;
        if (identity.role() == com.datastraw.rosteriq.entity.enums.UserRole.POD_LEAD) {
            UUID leadPodId = podIdOf(identity);
            if (leadPodId == null) {
                return Page.empty(pageable);
            }
            if (podId != null && !leadPodId.equals(podId)) {
                return Page.empty(pageable);
            }
            effectivePodId = leadPodId;
        }
        return rosterRepository
                .findAll(RosterSpecifications.filter(month, year, brandId, effectivePodId, status), pageable)
                .map(this::toResponse);
    }

    private UUID podIdOf(AccountIdentity identity) {
        if (identity.employeeId() == null) {
            return null;
        }
        Employee employee = employeeRepository.findById(identity.employeeId()).orElse(null);
        if (employee == null || employee.getPod() == null) {
            return null;
        }
        return employee.getPod().getId();
    }

    public RosterDto.Response get(UUID id) {
        Roster roster = rosterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + id));
        checkPodAccess(roster);
        return toResponse(roster);
    }

    public Page<RosterDto.EntryResponse> entries(UUID rosterId, Pageable pageable) {
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        return rosterEntryRepository.findByRosterId(rosterId, pageable).map(this::toEntryResponse);
    }

    @Transactional
    public RosterDto.GenerateResponse generate(RosterDto.GenerateRequest request) {
        checkAdminOrOps();
        RosterGenerationResult result = generationService.generate(
                request.year(), request.month(), request.brandId(), request.podId(), request.region());
        Roster roster = rosterRepository.findById(result.rosterId())
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found after generation"));
        return new RosterDto.GenerateResponse(
                roster.getId(), roster.getMonth(), roster.getYear(), roster.getStatus(),
                result.totalEntries(), result.uncoveredCount(), result.issueCount(),
                "Roster generated successfully");
    }

    @Transactional
    public RosterDto.ValidationResponse validate(UUID rosterId) {
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        checkAdminOrOps();
        return doValidate(roster, true);
    }

    public List<RosterDto.ConflictResponse> conflicts(UUID rosterId) {
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        return doValidate(roster, false).conflicts();
    }

    @Transactional
    public RosterDto.EntryResponse createEntry(UUID rosterId, RosterDto.EntryCreateRequest request) {
        checkAdminOrOps();
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        ensureEditable(roster);

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found: " + request.brandId()));
        OperationalProcess process = processRepository.findById(request.processId())
                .orElseThrow(() -> new ResourceNotFoundException("Process not found: " + request.processId()));
        checkPodAccess(employee);

        validateFeasibility(employee.getId(), brand.getId(), process.getId(), request.scheduledDate(),
                roster.getRegion());

        RosterEntry entry = new RosterEntry();
        entry.setId(UUID.randomUUID());
        entry.setRoster(roster);
        entry.setEmployee(employee);
        entry.setBrand(brand);
        entry.setOperationalProcess(process);
        entry.setScheduledDate(request.scheduledDate());
        entry.setStatus(RosterEntryStatus.SCHEDULED);
        rosterEntryRepository.save(entry);

        doValidate(roster, true);
        return toEntryResponse(entry);
    }

    @Transactional
    public RosterDto.EntryResponse updateEntry(UUID rosterId, UUID entryId, RosterDto.EntryUpdateRequest request) {
        checkAdminOrOps();
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        ensureEditable(roster);
        RosterEntry entry = rosterEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster entry not found: " + entryId));
        if (!entry.getRoster().getId().equals(rosterId)) {
            throw new BusinessValidationException("Entry does not belong to roster");
        }

        Employee employee = request.employeeId() == null ? entry.getEmployee()
                : employeeRepository.findById(request.employeeId())
                        .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        Brand brand = request.brandId() == null ? entry.getBrand()
                : brandRepository.findById(request.brandId())
                        .orElseThrow(() -> new ResourceNotFoundException("Brand not found: " + request.brandId()));
        OperationalProcess process = request.processId() == null ? entry.getOperationalProcess()
                : processRepository.findById(request.processId())
                        .orElseThrow(() -> new ResourceNotFoundException("Process not found: " + request.processId()));
        LocalDate date = request.scheduledDate() == null ? entry.getScheduledDate() : request.scheduledDate();

        checkPodAccess(employee);
        validateFeasibility(employee.getId(), brand.getId(), process.getId(), date, roster.getRegion());

        entry.setEmployee(employee);
        entry.setBrand(brand);
        entry.setOperationalProcess(process);
        entry.setScheduledDate(date);
        rosterEntryRepository.save(entry);

        doValidate(roster, true);
        return toEntryResponse(entry);
    }

    @Transactional
    public void deleteEntry(UUID rosterId, UUID entryId) {
        checkAdminOrOps();
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        ensureEditable(roster);
        RosterEntry entry = rosterEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster entry not found: " + entryId));
        if (!entry.getRoster().getId().equals(rosterId)) {
            throw new BusinessValidationException("Entry does not belong to roster");
        }
        rosterEntryRepository.delete(entry);
        doValidate(roster, true);
    }

    private void validateFeasibility(UUID employeeId, UUID brandId, UUID processId, LocalDate date, String region) {
        SchedulingFeasibilityResult result = feasibilityService.evaluate(employeeId, brandId, processId, date, region);
        if (!result.eligible()) {
            StringBuilder sb = new StringBuilder("Entry violates scheduling constraints: ");
            for (var v : result.violations()) {
                sb.append(v.code()).append(" - ").append(v.message()).append("; ");
            }
            throw new BusinessValidationException(sb.toString());
        }
    }

    private RosterDto.ValidationResponse doValidate(Roster roster, boolean persist) {
        List<RosterEntry> entries = rosterEntryRepository.findByRosterId(roster.getId());
        List<RosterDto.ConflictResponse> conflicts = new ArrayList<>();

        // Per-entry feasibility
        for (RosterEntry entry : entries) {
            SchedulingFeasibilityResult result = feasibilityService.evaluate(
                    entry.getEmployee().getId(), entry.getBrand().getId(),
                    entry.getOperationalProcess().getId(), entry.getScheduledDate(), roster.getRegion());
            if (!result.eligible()) {
                for (var v : result.violations()) {
                    conflicts.add(new RosterDto.ConflictResponse(
                            v.code(), mapSeverity(v.constraintType().name()),
                            entry.getScheduledDate(), entry.getEmployee().getId(),
                            entry.getBrand().getId(), entry.getOperationalProcess().getId(),
                            v.message(), true));
                }
            }
        }

        // Coverage gaps: same source of truth as generation (CoveragePlanner)
        List<com.datastraw.rosteriq.entity.BrandProcessRule> rules = roster.getBrand() == null
                ? ruleRepository.findAll()
                : ruleRepository.findByBrandId(roster.getBrand().getId());
        LocalDate firstDay = LocalDate.of(roster.getYear(), roster.getMonth(), 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());

        Map<UUID, List<CoverageRequirement>> coverageByRule = new HashMap<>();
        for (com.datastraw.rosteriq.entity.BrandProcessRule rule : rules) {
            if (rule.getId() != null) {
                coverageByRule.put(rule.getId(), coverageRequirementRepository
                        .findByBrandProcessRuleId(rule.getId()));
            }
        }
        List<PublicHoliday> holidays = publicHolidayRepository.findAll();

        Map<String, Long> scheduledBySlot = new HashMap<>();
        for (RosterEntry entry : entries) {
            scheduledBySlot.merge(
                    entry.getBrand().getId() + "|" + entry.getOperationalProcess().getId()
                            + "|" + entry.getScheduledDate(),
                    1L, Long::sum);
        }

        for (CoveragePlanner.CoverageSlot slot : CoveragePlanner.build(
                rules, firstDay, lastDay, holidays, roster.getRegion(), coverageByRule)) {
            long scheduled = scheduledBySlot.getOrDefault(
                    slot.brand().getId() + "|" + slot.process().getId() + "|" + slot.date(), 0L);
            if (scheduled < slot.minimumStaff()) {
                conflicts.add(new RosterDto.ConflictResponse(
                        "INSUFFICIENT_COVERAGE", RosterIssueSeverity.HARD, slot.date(), null,
                        slot.brand().getId(), slot.process().getId(),
                        "Required " + slot.minimumStaff() + " employees but " + scheduled + " scheduled.",
                        true));
            }
        }

        int hardCount = (int) conflicts.stream().filter(RosterDto.ConflictResponse::blocking).count();
        int softCount = conflicts.size() - hardCount;

        if (persist) {
            rosterIssueRepository.deleteAll(rosterIssueRepository.findByRosterId(roster.getId()));
            Map<UUID, com.datastraw.rosteriq.entity.Brand> brandCache = new HashMap<>();
            Map<UUID, com.datastraw.rosteriq.entity.OperationalProcess> processCache = new HashMap<>();
            for (com.datastraw.rosteriq.entity.BrandProcessRule rule : rules) {
                brandCache.put(rule.getBrand().getId(), rule.getBrand());
                processCache.put(rule.getOperationalProcess().getId(), rule.getOperationalProcess());
            }
            for (RosterDto.ConflictResponse c : conflicts) {
                RosterIssue issue = new RosterIssue();
                issue.setId(UUID.randomUUID());
                issue.setRoster(roster);
                issue.setIssueDate(c.date());
                issue.setBrand(c.brandId() == null ? null
                        : brandCache.computeIfAbsent(c.brandId(),
                                id -> brandRepository.findById(id).orElse(null)));
                issue.setOperationalProcess(c.processId() == null ? null
                        : processCache.computeIfAbsent(c.processId(),
                                id -> processRepository.findById(id).orElse(null)));
                issue.setIssueCode(c.issueCode());
                issue.setSeverity(c.severity() == null ? RosterIssueSeverity.HARD : c.severity());
                issue.setMessage(c.message());
                issue.setResolutionStatus(RosterIssueStatus.OPEN);
                rosterIssueRepository.save(issue);
            }
            roster.setIssueCount(conflicts.size());
            roster.setUncoveredCount((int) conflicts.stream()
                    .filter(c -> "INSUFFICIENT_COVERAGE".equals(c.issueCode())).count());
            if (hardCount == 0) {
                roster.setStatus(RosterStatus.VALIDATED);
            } else {
                roster.setStatus(RosterStatus.DRAFT);
            }
            rosterRepository.save(roster);
        }

        boolean valid = hardCount == 0;
        String message = valid ? "Roster is valid" : "Roster has " + hardCount + " blocking conflicts";
        return new RosterDto.ValidationResponse(valid, hardCount, softCount, conflicts, message);
    }

    private RosterIssueSeverity mapSeverity(String name) {
        try {
            return RosterIssueSeverity.valueOf(name);
        } catch (Exception e) {
            return RosterIssueSeverity.HARD;
        }
    }

    private void ensureEditable(Roster roster) {
        if (roster.getStatus() == RosterStatus.PUBLISHED) {
            throw new BusinessValidationException("Published rosters cannot be modified");
        }
    }

    private void checkAdminOrOps() {
        AccountIdentity identity = AccountIdentity.current();
        if (!identity.role().name().equals("ADMIN") && !identity.role().name().equals("OPERATIONS_MANAGER")) {
            throw new org.springframework.security.access.AccessDeniedException("Insufficient role");
        }
    }

    private void checkPodAccess(Roster roster) {
        AccountIdentity identity = AccountIdentity.current();
        if (identity.role() == com.datastraw.rosteriq.entity.enums.UserRole.POD_LEAD) {
            com.datastraw.rosteriq.entity.Pod pod = roster.getPod();
            if (pod == null || pod.getLead() == null || !pod.getLead().getId().equals(identity.employeeId())) {
                throw new org.springframework.security.access.AccessDeniedException("Roster outside your pod");
            }
        }
    }

    private void checkPodAccess(Employee employee) {
        AccountIdentity.current().checkEmployee(employee);
    }

    private RosterDto.Response toResponse(Roster roster) {
        return new RosterDto.Response(
                roster.getId(), roster.getMonth(), roster.getYear(),
                roster.getBrand() == null ? null : roster.getBrand().getId(),
                roster.getBrand() == null ? null : roster.getBrand().getName(),
                roster.getPod() == null ? null : roster.getPod().getId(),
                roster.getPod() == null ? null : roster.getPod().getName(),
                roster.getStatus(), roster.getGeneratedAt(),
                roster.getTotalEntries(), roster.getUncoveredCount(), roster.getIssueCount());
    }

    private RosterDto.EntryResponse toEntryResponse(RosterEntry entry) {
        return new RosterDto.EntryResponse(
                entry.getId(), entry.getRoster().getId(),
                entry.getEmployee().getId(),
                entry.getEmployee().getFirstName() + " " + entry.getEmployee().getLastName(),
                entry.getBrand().getId(), entry.getBrand().getName(),
                entry.getOperationalProcess().getId(), entry.getOperationalProcess().getName(),
                entry.getScheduledDate(), entry.getStatus());
    }
}
