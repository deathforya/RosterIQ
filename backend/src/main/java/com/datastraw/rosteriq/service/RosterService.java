package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.dto.RosterDto;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.RosterIssue;
import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.RosterIssueSeverity;
import com.datastraw.rosteriq.entity.enums.RosterIssueStatus;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.exception.ResourceNotFoundException;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.RosterEntryRepository;
import com.datastraw.rosteriq.repository.RosterIssueRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.RosterSpecifications;
import com.datastraw.rosteriq.scheduling.model.ConstraintType;
import com.datastraw.rosteriq.scheduling.model.DailyAllocation;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;
import com.datastraw.rosteriq.scheduling.model.SchedulingViolationCodes;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService.RosterGenerationResult;
import com.datastraw.rosteriq.scheduling.service.SchedulingFeasibilityService;
import com.datastraw.rosteriq.scheduling.service.SchedulingFeasibilityService.ValidationContext;
import com.datastraw.rosteriq.security.AccountIdentity;

import jakarta.persistence.EntityManager;

@Service
@Transactional(readOnly = true)
public class RosterService {
    private record Slot(UUID brandId, UUID processId, LocalDate date) {}
    private record EmployeeSlot(UUID employeeId, Slot slot) {}

    private final RosterRepository rosterRepository;
    private final RosterEntryRepository rosterEntryRepository;
    private final RosterIssueRepository rosterIssueRepository;
    private final EmployeeRepository employeeRepository;
    private final BrandRepository brandRepository;
    private final OperationalProcessRepository processRepository;
    private final EntityManager entityManager;
    private final MonthlyRosterGenerationService generationService;
    private final SchedulingFeasibilityService feasibilityService;

    public RosterService(RosterRepository rosterRepository,
            RosterEntryRepository rosterEntryRepository,
            RosterIssueRepository rosterIssueRepository,
            EmployeeRepository employeeRepository,
            BrandRepository brandRepository,
            OperationalProcessRepository processRepository,
            EntityManager entityManager,
            MonthlyRosterGenerationService generationService,
            SchedulingFeasibilityService feasibilityService) {
        this.rosterRepository = rosterRepository;
        this.rosterEntryRepository = rosterEntryRepository;
        this.rosterIssueRepository = rosterIssueRepository;
        this.employeeRepository = employeeRepository;
        this.brandRepository = brandRepository;
        this.processRepository = processRepository;
        this.entityManager = entityManager;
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
        checkAdminOrOps();
        return doValidate(lockRoster(rosterId));
    }

    public List<RosterDto.ConflictResponse> conflicts(UUID rosterId) {
        return review(rosterId).conflicts();
    }

    public RosterDto.ReviewResponse review(UUID rosterId) {
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        return inspect(roster, rosterEntryRepository.findByRosterId(rosterId));
    }

    public List<RosterDto.EmployeeOption> staff(UUID rosterId) {
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        checkPodAccess(roster);
        List<Employee> employees = roster.getPod() == null ? employeeRepository.findAll()
                : employeeRepository.findByPodId(roster.getPod().getId());
        return employees.stream().filter(employee -> employee.getStatus() == EmployeeStatus.ACTIVE)
                .map(employee -> new RosterDto.EmployeeOption(employee.getId(),
                        employee.getFirstName() + " " + employee.getLastName(),
                        employee.getPod() == null ? null : employee.getPod().getId()))
                .sorted(Comparator.comparing(RosterDto.EmployeeOption::name).thenComparing(RosterDto.EmployeeOption::id))
                .toList();
    }

    public List<RosterDto.ReplacementCandidate> replacements(UUID rosterId, UUID brandId, UUID processId, LocalDate date) {
        checkAdminOrOps();
        Roster roster = rosterRepository.findById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found: " + brandId));
        OperationalProcess process = processRepository.findById(processId)
                .orElseThrow(() -> new ResourceNotFoundException("Process not found: " + processId));
        if (date.getMonthValue() != roster.getMonth() || date.getYear() != roster.getYear()
                || (roster.getBrand() != null && !roster.getBrand().getId().equals(brandId))) {
            throw new BusinessValidationException("Date and brand must match the roster scope.");
        }
        return feasibilityService.findReplacements(brand, process, date,
                roster.getPod() == null ? null : roster.getPod().getId(), roster.getRegion(),
                rosterEntryRepository.findByRosterId(rosterId));
    }

    @Transactional
    public RosterDto.Response publish(UUID rosterId) {
        checkAdminOrOps();
        Roster roster = lockRoster(rosterId);
        if (!doValidate(roster).valid()) {
            throw new BusinessValidationException("Resolve all blocking conflicts before publishing.");
        }
        roster.setStatus(RosterStatus.PUBLISHED);
        return toResponse(roster);
    }

    @Transactional
    public RosterDto.EntryResponse createEntry(UUID rosterId, RosterDto.EntryCreateRequest request) {
        checkAdminOrOps();
        Roster roster = lockRoster(rosterId);
        ensureEditable(roster);

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found: " + request.brandId()));
        OperationalProcess process = processRepository.findById(request.processId())
                .orElseThrow(() -> new ResourceNotFoundException("Process not found: " + request.processId()));
        checkPodAccess(employee);

        ensureInScope(roster, employee, brand, request.scheduledDate());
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

        rejectOverbooking(entry, doValidate(roster));
        return toEntryResponse(entry);
    }

    @Transactional
    public RosterDto.EntryResponse updateEntry(UUID rosterId, UUID entryId, RosterDto.EntryUpdateRequest request) {
        checkAdminOrOps();
        Roster roster = lockRoster(rosterId);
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
        ensureInScope(roster, employee, brand, date);
        validateFeasibility(employee.getId(), brand.getId(), process.getId(), date, roster.getRegion());

        entry.setEmployee(employee);
        entry.setBrand(brand);
        entry.setOperationalProcess(process);
        entry.setScheduledDate(date);
        rosterEntryRepository.save(entry);

        rejectOverbooking(entry, doValidate(roster));
        return toEntryResponse(entry);
    }

    @Transactional
    public void deleteEntry(UUID rosterId, UUID entryId) {
        checkAdminOrOps();
        Roster roster = lockRoster(rosterId);
        ensureEditable(roster);
        RosterEntry entry = rosterEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster entry not found: " + entryId));
        if (!entry.getRoster().getId().equals(rosterId)) {
            throw new BusinessValidationException("Entry does not belong to roster");
        }
        rosterEntryRepository.delete(entry);
        doValidate(roster);
    }

    private Roster lockRoster(UUID rosterId) {
        return rosterRepository.findLockedById(rosterId)
                .orElseThrow(() -> new ResourceNotFoundException("Roster not found: " + rosterId));
    }

    private void rejectOverbooking(RosterEntry entry, RosterDto.ValidationResponse validation) {
        for (RosterDto.ConflictResponse conflict : validation.conflicts()) {
            if (entry.getEmployee().getId().equals(conflict.employeeId())
                    && entry.getScheduledDate().equals(conflict.date())
                    && (SchedulingViolationCodes.DAILY_CAPACITY_EXCEEDED.equals(conflict.issueCode())
                            || SchedulingViolationCodes.SHIFT_OVERLAP.equals(conflict.issueCode())
                            || ("DUPLICATE_ROSTER_ENTRY".equals(conflict.issueCode())
                                && entry.getBrand().getId().equals(conflict.brandId())
                                && entry.getOperationalProcess().getId().equals(conflict.processId())))) {
                throw new BusinessValidationException(conflict.message());
            }
        }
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

    private RosterDto.ReviewResponse inspect(Roster roster, List<RosterEntry> entries) {
        LocalDate firstDay = LocalDate.of(roster.getYear(), roster.getMonth(), 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
        UUID rosterBrandId = roster.getBrand() == null ? null : roster.getBrand().getId();
        UUID rosterPodId = roster.getPod() == null ? null : roster.getPod().getId();
        ValidationContext context = feasibilityService.buildContext(entries, rosterBrandId, rosterPodId,
                firstDay, lastDay, roster.getRegion());
        List<RosterDto.ConflictResponse> conflicts = new ArrayList<>();
        List<RosterDto.CoverageResponse> coverage = new ArrayList<>();
        Map<Slot, Integer> scheduledBySlot = new HashMap<>();
        Set<EmployeeSlot> staffBySlot = new HashSet<>();
        DailyAllocation dailyAllocation = new DailyAllocation();

        for (RosterEntry entry : entries.stream()
                .filter(item -> item.getStatus() == RosterEntryStatus.SCHEDULED)
                .sorted(Comparator.comparing(RosterEntry::getId)).toList()) {
            UUID employeeId = entry.getEmployee().getId();
            UUID brandId = entry.getBrand().getId();
            UUID processId = entry.getOperationalProcess().getId();
            LocalDate date = entry.getScheduledDate();
            if (!inScope(roster, entry.getEmployee(), entry.getBrand(), date)) {
                conflicts.add(new RosterDto.ConflictResponse("ENTRY_OUTSIDE_SCOPE", RosterIssueSeverity.HARD,
                        date, employeeId, brandId, processId, "Entry is outside the roster month, pod or brand.", true));
                continue;
            }
            SchedulingFeasibilityResult result = context.evaluate(entry);
            for (var violation : result.violations()) {
                conflicts.add(new RosterDto.ConflictResponse(violation.code(),
                        RosterIssueSeverity.valueOf(violation.constraintType().name()), date, employeeId, brandId,
                        processId, violation.message(), violation.constraintType() == ConstraintType.HARD));
            }
            if (!result.eligible()) continue;
            Slot slot = new Slot(brandId, processId, date);
            EmployeeSlot employeeSlot = new EmployeeSlot(employeeId, slot);
            if (staffBySlot.contains(employeeSlot)) {
                conflicts.add(new RosterDto.ConflictResponse("DUPLICATE_ROSTER_ENTRY", RosterIssueSeverity.HARD,
                        date, employeeId, brandId, processId, "Employee is already rostered for this slot.", true));
                continue;
            }
            var overbooking = dailyAllocation.conflict(result);
            if (overbooking.isPresent()) {
                var violation = overbooking.get();
                conflicts.add(new RosterDto.ConflictResponse(violation.code(),
                        RosterIssueSeverity.HARD, date, employeeId, brandId, processId,
                        violation.message(), true));
                continue;
            }
            dailyAllocation.add(result);
            staffBySlot.add(employeeSlot);
            scheduledBySlot.merge(slot, 1, Integer::sum);
        }

        for (var slot : context.requiredCoverage(rosterBrandId, rosterPodId, firstDay, lastDay)) {
            UUID brandId = slot.brand().getId();
            UUID processId = slot.process().getId();
            int scheduled = scheduledBySlot.getOrDefault(new Slot(brandId, processId, slot.date()), 0);
            coverage.add(new RosterDto.CoverageResponse(brandId, slot.brand().getName(),
                    processId, slot.process().getName(), slot.date(), slot.minimumStaff(), scheduled,
                    slot.rule().getShiftStart(), slot.rule().getShiftEnd()));
            if (scheduled < slot.minimumStaff()) {
                conflicts.add(new RosterDto.ConflictResponse(
                        SchedulingViolationCodes.INSUFFICIENT_COVERAGE, RosterIssueSeverity.HARD, slot.date(), null,
                        brandId, processId, slot.brand().getName() + " / " + slot.process().getName()
                                + ": " + scheduled + " eligible staff covering " + slot.minimumStaff() + " required.",
                        true));
            }
        }
        return new RosterDto.ReviewResponse(conflicts, coverage);
    }

    private RosterDto.ValidationResponse doValidate(Roster roster) {
        List<RosterEntry> entries = rosterEntryRepository.findByRosterId(roster.getId());
        List<RosterDto.ConflictResponse> conflicts = inspect(roster, entries).conflicts();

        int hardCount = (int) conflicts.stream().filter(RosterDto.ConflictResponse::blocking).count();
        int softCount = conflicts.size() - hardCount;

        rosterIssueRepository.deleteAll(rosterIssueRepository.findByRosterId(roster.getId()));
        for (RosterDto.ConflictResponse conflict : conflicts) {
            RosterIssue issue = new RosterIssue();
            issue.setId(UUID.randomUUID());
            issue.setRoster(roster);
            issue.setIssueDate(conflict.date());
            issue.setBrand(conflict.brandId() == null ? null : entityManager.getReference(Brand.class, conflict.brandId()));
            issue.setOperationalProcess(conflict.processId() == null ? null
                    : entityManager.getReference(OperationalProcess.class, conflict.processId()));
            issue.setIssueCode(conflict.issueCode());
            issue.setSeverity(conflict.severity());
            issue.setMessage(conflict.message());
            issue.setResolutionStatus(RosterIssueStatus.OPEN);
            entityManager.persist(issue);
        }
        roster.setIssueCount(conflicts.size());
        roster.setUncoveredCount((int) conflicts.stream()
                .filter(conflict -> SchedulingViolationCodes.INSUFFICIENT_COVERAGE.equals(conflict.issueCode())).count());
        roster.setTotalEntries(entries.size());
        if (roster.getStatus() != RosterStatus.PUBLISHED) {
            roster.setStatus(hardCount == 0 ? RosterStatus.VALIDATED : RosterStatus.DRAFT);
        }

        boolean valid = hardCount == 0;
        String message = valid ? "Roster is valid" : "Roster has " + hardCount + " blocking conflicts";
        return new RosterDto.ValidationResponse(valid, hardCount, softCount, conflicts, message);
    }

    private void ensureInScope(Roster roster, Employee employee, Brand brand, LocalDate date) {
        if (!inScope(roster, employee, brand, date)) {
            throw new BusinessValidationException("Entry must match the roster month, pod and brand.");
        }
    }

    private boolean inScope(Roster roster, Employee employee, Brand brand, LocalDate date) {
        return date.getMonthValue() == roster.getMonth() && date.getYear() == roster.getYear()
                && (roster.getBrand() == null || roster.getBrand().getId().equals(brand.getId()))
                && (roster.getPod() == null
                        || (employee.getPod() != null && roster.getPod().getId().equals(employee.getPod().getId())));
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
                roster.getRegion(),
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
