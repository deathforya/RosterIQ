package com.datastraw.rosteriq.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.dto.RosterDto;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.CoverageRequirementRepository;
import com.datastraw.rosteriq.repository.EmployeeAssignmentRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.EmployeeWeeklyOffRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.PublicHolidayRepository;
import com.datastraw.rosteriq.repository.RosterEntryRepository;
import com.datastraw.rosteriq.repository.RosterIssueRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.datastraw.rosteriq.security.AccountIdentity;
import com.datastraw.rosteriq.service.RosterService;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService.RosterGenerationResult;

@SpringBootTest
@Transactional
class RosterGenerationValidationConsistencyTest {

    @Autowired MonthlyRosterGenerationService generation;
    @Autowired RosterService rosterService;
    @Autowired PodRepository pods;
    @Autowired EmployeeRepository employees;
    @Autowired BrandRepository brands;
    @Autowired OperationalProcessRepository processes;
    @Autowired EmployeeAssignmentRepository assignments;
    @Autowired BrandProcessRuleRepository rules;
    @Autowired CoverageRequirementRepository coverage;
    @Autowired EmployeeWeeklyOffRepository weeklyOffs;
    @Autowired com.datastraw.rosteriq.repository.LeaveRequestRepository leaves;
    @Autowired com.datastraw.rosteriq.repository.EmployeeAvailabilityRepository availabilities;
    @Autowired PublicHolidayRepository holidays;
    @Autowired RosterRepository rosters;
    @Autowired RosterEntryRepository entries;
    @Autowired RosterIssueRepository issues;
    @Autowired UserAccountRepository accounts;

    @BeforeEach
    void setup() {
        issues.deleteAll();
        entries.deleteAll();
        rosters.deleteAll();
        accounts.deleteAll();
        leaves.deleteAll();
        availabilities.deleteAll();
        weeklyOffs.deleteAll();
        coverage.deleteAll();
        rules.deleteAll();
        assignments.deleteAll();
        employees.deleteAll();
        brands.deleteAll();
        processes.deleteAll();
        pods.deleteAll();
        holidays.deleteAll();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new AccountIdentity(UUID.randomUUID(), "admin-test", UserRole.ADMIN, null),
                null, List.of()));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private Pod pod() {
        Pod p = new Pod();
        p.setId(UUID.randomUUID());
        p.setName("Pod-" + UUID.randomUUID());
        return p;
    }

    private Employee employee(String code, Pod pod) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode("EMP-" + code);
        e.setFirstName("Emp");
        e.setLastName(code);
        e.setEmail(code + "@consistency.test");
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setPod(pod);
        e.setJoiningDate(LocalDate.of(2024, 1, 1));
        return e;
    }

    private Brand brand() {
        Brand b = new Brand();
        b.setId(UUID.randomUUID());
        b.setName("Brand-" + UUID.randomUUID());
        b.setStatus(BrandStatus.ACTIVE);
        return b;
    }

    private OperationalProcess process() {
        OperationalProcess p = new OperationalProcess();
        p.setId(UUID.randomUUID());
        p.setName("Proc-" + UUID.randomUUID().toString().substring(0, 6));
        p.setCode("P-" + UUID.randomUUID().toString().substring(0, 6));
        p.setStatus(ProcessStatus.ACTIVE);
        return p;
    }

    private void assign(Employee emp, Brand brand, OperationalProcess proc) {
        EmployeeAssignment a = new EmployeeAssignment();
        a.setId(UUID.randomUUID());
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setOperationalProcess(proc);
        a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        a.setEffectiveTo(LocalDate.of(2026, 6, 30));
        a.setAllocationPercentage(100);
        a.setPrimaryAssignment(Boolean.TRUE);
        a.setStatus(AssignmentStatus.ACTIVE);
        assignments.saveAndFlush(a);
    }

    private BrandProcessRule rule(Brand brand, OperationalProcess proc, int defaultMin, HolidayPolicy policy) {
        BrandProcessRule r = new BrandProcessRule();
        r.setId(UUID.randomUUID());
        r.setBrand(brand);
        r.setOperationalProcess(proc);
        r.setOperatingDays(new java.util.HashSet<>(List.of(DayOfWeek.MONDAY)));
        r.setHolidayPolicy(policy);
        r.setActive(Boolean.TRUE);
        r.setDefaultMinimumStaff(defaultMin);
        r.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        r.setEffectiveTo(LocalDate.of(2026, 6, 30));
        return rules.saveAndFlush(r);
    }

    private void coverageRow(BrandProcessRule rule, DayOfWeek day, int minStaff) {
        CoverageRequirement cr = new CoverageRequirement();
        cr.setId(UUID.randomUUID());
        cr.setBrandProcessRule(rule);
        cr.setDayOfWeek(day);
        cr.setMinimumStaff(minStaff);
        cr.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        cr.setEffectiveTo(LocalDate.of(2026, 6, 30));
        coverage.saveAndFlush(cr);
    }

    private Roster generated(RosterGenerationResult result) {
        return rosters.findById(result.rosterId()).orElseThrow();
    }

    @Test
    void coveredRosterValidatesCleanAndPersistsRegion() {
        Pod pod = pod();
        Employee emp = employee("E1", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.uncoveredCount()).isZero();

        Roster roster = generated(result);
        assertThat(roster.getRegion()).isEqualTo("IN");

        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isTrue();
        assertThat(validation.hardConflictCount()).isZero();
        assertThat(rosters.findById(roster.getId()).orElseThrow().getUncoveredCount()).isZero();
        assertThat(rosters.findById(roster.getId()).orElseThrow().getStatus())
                .isEqualTo(RosterStatus.VALIDATED);
    }

    @Test
    void coverageRequirementRowDrivesBothGenerationAndValidation() {
        Pod pod = pod();
        Employee emp = employee("E2", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        BrandProcessRule rule = rule(brand, proc, 3, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        coverageRow(rule, DayOfWeek.MONDAY, 1);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(5);
        assertThat(result.uncoveredCount()).isZero();

        Roster roster = generated(result);
        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isTrue();
        assertThat(validation.hardConflictCount()).isZero();
        assertThat(rosters.findById(roster.getId()).orElseThrow().getUncoveredCount()).isZero();
    }

    @Test
    void higherCoverageRequirementReportedConsistently() {
        Pod pod = pod();
        Employee e1 = employee("E3a", pod);
        Employee e2 = employee("E3b", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(e1);
        employees.saveAndFlush(e2);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(e1, brand, proc);
        assign(e2, brand, proc);
        BrandProcessRule rule = rule(brand, proc, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        coverageRow(rule, DayOfWeek.MONDAY, 2);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(10);
        assertThat(result.uncoveredCount()).isZero();

        Roster roster = generated(result);
        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isTrue();
        assertThat(validation.hardConflictCount()).isZero();
    }

    @Test
    void holidayOffRosterValidatesCleanAgainstRegionalHoliday() {
        Pod pod = pod();
        Employee emp = employee("E4", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 1, HolidayPolicy.HOLIDAYS_OFF);

        PublicHoliday h = new PublicHoliday();
        h.setId(UUID.randomUUID());
        h.setName("Regional Holiday");
        h.setDate(LocalDate.of(2026, 6, 8));
        h.setRegion("IN");
        holidays.saveAndFlush(h);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(4);
        assertThat(result.uncoveredCount()).isZero();

        Roster roster = generated(result);
        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isTrue();
        assertThat(validation.conflicts())
                .noneMatch(c -> LocalDate.of(2026, 6, 8).equals(c.date()));
    }

    @Test
    void uncoveredRosterReportsIdenticalGapOnValidation() {
        Pod pod = pod();
        Employee emp = employee("E5", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 2, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(5);
        assertThat(result.uncoveredCount()).isEqualTo(5);

        Roster roster = generated(result);
        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isFalse();
        assertThat(validation.hardConflictCount()).isEqualTo(5);
        assertThat(validation.conflicts())
                .allSatisfy(c -> assertThat(c.issueCode()).isEqualTo("INSUFFICIENT_COVERAGE"));
        assertThat(rosters.findById(roster.getId()).orElseThrow().getUncoveredCount()).isEqualTo(5);
    }

    @Test
    void weeklyOffGapReportedConsistently() {
        Pod pod = pod();
        Employee emp = employee("E6", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        com.datastraw.rosteriq.entity.EmployeeWeeklyOff wo =
                new com.datastraw.rosteriq.entity.EmployeeWeeklyOff();
        wo.setId(UUID.randomUUID());
        wo.setEmployee(emp);
        wo.setDayOfWeek(DayOfWeek.MONDAY);
        wo.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        wo.setEffectiveTo(LocalDate.of(2026, 6, 30));
        wo.setActive(Boolean.TRUE);
        weeklyOffs.saveAndFlush(wo);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isZero();
        assertThat(result.uncoveredCount()).isEqualTo(5);

        Roster roster = generated(result);
        RosterDto.ValidationResponse validation = rosterService.validate(roster.getId());
        assertThat(validation.valid()).isFalse();
        assertThat(validation.hardConflictCount()).isEqualTo(5);
        assertThat(rosters.findById(roster.getId()).orElseThrow().getUncoveredCount()).isEqualTo(5);
    }

    @Test
    void manualEntryEditTriggersRevalidation() {
        Pod pod = pod();
        Employee emp = employee("E7", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        Roster roster = generated(result);
        RosterDto.ValidationResponse initial = rosterService.validate(roster.getId());
        assertThat(initial.valid()).isTrue();

        List<RosterEntry> current = entries.findByRosterId(roster.getId());
        assertThat(current).hasSize(5);
        rosterService.deleteEntry(roster.getId(), current.get(0).getId());

        Roster reloaded = rosters.findById(roster.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(RosterStatus.DRAFT);
        assertThat(reloaded.getUncoveredCount()).isEqualTo(1);

        RosterDto.ValidationResponse after = rosterService.validate(roster.getId());
        assertThat(after.valid()).isFalse();
        assertThat(after.hardConflictCount()).isEqualTo(1);
        assertThat(after.conflicts())
                .allSatisfy(c -> assertThat(c.issueCode()).isEqualTo("INSUFFICIENT_COVERAGE"));
    }

    @Test
    void generatedEntriesAreScheduledStatus() {
        Pod pod = pod();
        Employee emp = employee("E8", pod);
        Brand brand = brand();
        OperationalProcess proc = process();
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);
        assign(emp, brand, proc);
        rule(brand, proc, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        RosterGenerationResult result = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(entries.findByRosterId(result.rosterId()))
                .allSatisfy(e -> assertThat(e.getStatus()).isEqualTo(RosterEntryStatus.SCHEDULED));
    }
}
