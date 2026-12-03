package com.datastraw.rosteriq.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.hibernate.BaseSessionEventListener;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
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
import com.datastraw.rosteriq.entity.EmployeeAvailability;
import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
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

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class RosterGenerationValidationConsistencyTest {

    @Autowired MonthlyRosterGenerationService generation;
    @Autowired RosterService rosterService;
    @Autowired EntityManager entityManager;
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
        leaves.deleteAllInBatch();
        accounts.deleteAll();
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

        LocalDate deletedDate = current.get(0).getScheduledDate();
        var restored = rosterService.createEntry(roster.getId(),
                new RosterDto.EntryCreateRequest(emp.getId(), brand.getId(), proc.getId(), deletedDate));
        assertThat(reloaded.getStatus()).isEqualTo(RosterStatus.VALIDATED);
        rosterService.deleteEntry(roster.getId(), current.get(1).getId());
        rosterService.updateEntry(roster.getId(), restored.id(),
                new RosterDto.EntryUpdateRequest(emp.getId(), brand.getId(), proc.getId(), current.get(1).getScheduledDate()));
        assertThat(reloaded.getUncoveredCount()).isOne();
        assertThat(rosterService.conflicts(roster.getId())).singleElement()
                .satisfies(c -> assertThat(c.date()).isEqualTo(deletedDate));
    }

    @Test
    void unavailableEmployeeStopsCountingAndCanBeReplaced() {
        Pod pod = pods.saveAndFlush(pod());
        Employee employee = employees.saveAndFlush(employee("original", pod));
        Employee backup = employees.saveAndFlush(employee("backup", pod));
        Brand brand = brands.saveAndFlush(brand());
        OperationalProcess process = processes.saveAndFlush(process());
        assign(employee, brand, process);
        rule(brand, process, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        UUID rosterId = generation.generate(2026, 6, brand.getId(), null, "IN").rosterId();
        RosterEntry original = entries.findByRosterId(rosterId).getFirst();
        LocalDate date = original.getScheduledDate();

        EmployeeAvailability change = new EmployeeAvailability();
        change.setId(UUID.randomUUID());
        change.setEmployee(employee);
        change.setDate(date);
        change.setStatus(AvailabilityStatus.UNAVAILABLE);
        availabilities.saveAndFlush(change);

        var review = rosterService.review(rosterId);
        assertThat(review.coverage()).filteredOn(slot -> slot.date().equals(date))
                .singleElement().satisfies(slot -> assertThat(slot.covered()).isZero());
        assertThat(review.conflicts()).extracting(RosterDto.ConflictResponse::issueCode)
                .containsExactlyInAnyOrder("AVAILABILITY_UNAVAILABLE", "INSUFFICIENT_COVERAGE");
        assertThat(rosterService.replacements(rosterId, brand.getId(), process.getId(), date)).isEmpty();

        assign(backup, brand, process);
        assertThat(rosterService.replacements(rosterId, brand.getId(), process.getId(), date))
                .extracting(RosterDto.ReplacementCandidate::id).containsExactly(backup.getId());
        rosterService.updateEntry(rosterId, original.getId(),
                new RosterDto.EntryUpdateRequest(backup.getId(), brand.getId(), process.getId(), date));
        assertThat(rosterService.review(rosterId).conflicts()).isEmpty();
    }

    @Test
    void podRosterIgnoresOtherPodsAndCoverageCanOverrideAPreference() {
        Pod pod = pods.saveAndFlush(pod());
        Pod otherPod = pods.saveAndFlush(pod());
        Employee employee = employees.saveAndFlush(employee("preferred", pod));
        Employee otherEmployee = employees.saveAndFlush(employee("other-pod", otherPod));
        Brand brand = brands.saveAndFlush(brand());
        Brand otherBrand = brands.saveAndFlush(brand());
        OperationalProcess process = processes.saveAndFlush(process());
        rule(brand, process, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule(otherBrand, process, 1, HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        assign(employee, brand, process);
        assign(otherEmployee, otherBrand, process);

        EmployeeWeeklyOff preference = new EmployeeWeeklyOff();
        preference.setId(UUID.randomUUID());
        preference.setEmployee(employee);
        preference.setDayOfWeek(DayOfWeek.MONDAY);
        preference.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        preference.setActive(true);
        preference.setPreferred(true);
        weeklyOffs.saveAndFlush(preference);

        var generated = generation.generate(2026, 6, null, pod.getId(), "IN");
        assertThat(generated.totalEntries()).isEqualTo(5);
        assertThat(generated.uncoveredCount()).isZero();
        assertThat(generated.issueCount()).isEqualTo(5);
        var review = rosterService.review(generated.rosterId());
        assertThat(review.coverage()).hasSize(5).allSatisfy(slot -> assertThat(slot.brandId()).isEqualTo(brand.getId()));
        var validation = rosterService.validate(generated.rosterId());
        assertThat(validation.valid()).isTrue();
        assertThat(validation.softConflictCount()).isEqualTo(5);
        assertThat(validation.conflicts()).allSatisfy(conflict -> assertThat(conflict.issueCode()).isEqualTo("PREFERRED_WEEKLY_OFF"));
    }

    @Test
    void validationSelectsTheRuleEffectiveOnEachEntryDate() {
        Pod pod = pods.saveAndFlush(pod());
        Employee employee = employees.saveAndFlush(employee("periods", pod));
        Brand brand = brands.saveAndFlush(brand());
        OperationalProcess process = processes.saveAndFlush(process());
        assign(employee, brand, process);
        BrandProcessRule first = rule(brand, process, 1, HolidayPolicy.HOLIDAYS_OFF);
        UUID rosterId = generation.generate(2026, 6, brand.getId(), null, "IN").rosterId();

        LocalDate june = LocalDate.of(2026, 6, 1);
        first.setEffectiveTo(june.withDayOfMonth(8));
        BrandProcessRule second = rule(brand, process, 1, HolidayPolicy.HOLIDAYS_OFF);
        second.setEffectiveFrom(june.withDayOfMonth(22));
        second.setOperatingDays(EnumSet.of(DayOfWeek.TUESDAY));
        entityManager.flush();
        entityManager.clear();

        var conflicts = rosterService.conflicts(rosterId);
        assertThat(conflicts).extracting(RosterDto.ConflictResponse::date, RosterDto.ConflictResponse::issueCode)
                .containsExactlyInAnyOrder(
                        org.assertj.core.api.Assertions.tuple(june.withDayOfMonth(15), "RULE_MISSING"),
                        org.assertj.core.api.Assertions.tuple(june.withDayOfMonth(22), "NON_OPERATING_DAY"),
                        org.assertj.core.api.Assertions.tuple(june.withDayOfMonth(29), "NON_OPERATING_DAY"),
                        org.assertj.core.api.Assertions.tuple(june.withDayOfMonth(23), "INSUFFICIENT_COVERAGE"),
                        org.assertj.core.api.Assertions.tuple(june.withDayOfMonth(30), "INSUFFICIENT_COVERAGE"));
        assertThat(rosterService.validate(rosterId).conflicts()).containsExactlyInAnyOrderElementsOf(conflicts);
    }

    @Test
    void validationQueriesStayBoundedWith538Entries(TestReporter reporter) {
        Pod pod = pods.saveAndFlush(pod());
        Employee employee = employees.saveAndFlush(employee("bulk0", pod));
        Brand brand = brands.saveAndFlush(brand());
        OperationalProcess process = processes.saveAndFlush(process());
        assign(employee, brand, process);
        rule(brand, process, 1, HolidayPolicy.HOLIDAYS_OFF).setOperatingDays(EnumSet.allOf(DayOfWeek.class));
        var generated = generation.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(generated.totalEntries()).isEqualTo(30);
        Roster roster = generated(generated);
        entityManager.flush();
        entityManager.clear();

        StatementCounter sql = new StatementCounter();
        entityManager.unwrap(Session.class).addEventListeners(sql);
        assertThat(rosterService.conflicts(roster.getId())).isEmpty();
        int smallRosterReads = sql.count;

        for (int number = 1; number <= 17; number++) {
            Employee extra = employees.saveAndFlush(employee("bulk" + number, pod));
            assign(extra, brand, process);
            int days = number == 17 ? 28 : 30;
            for (int day = 1; day <= days; day++) {
                RosterEntry entry = new RosterEntry();
                entry.setId(UUID.randomUUID());
                entry.setRoster(roster);
                entry.setEmployee(extra);
                entry.setBrand(brand);
                entry.setOperationalProcess(process);
                entry.setScheduledDate(LocalDate.of(2026, 6, day));
                entityManager.persist(entry);
            }
        }
        assertThat(entries.findByRosterId(roster.getId())).hasSize(538);
        entityManager.clear();
        sql.count = 0;
        long start = System.nanoTime();
        assertThat(rosterService.conflicts(roster.getId())).isEmpty();
        reporter.publishEntry("538 entries, conflicts", sql.count + " SQL statements, "
                + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) + " ms");
        assertThat(sql.count).isEqualTo(smallRosterReads).isBetween(1, 9);

        entityManager.clear();
        sql.count = 0;
        start = System.nanoTime();
        assertThat(rosterService.validate(roster.getId()).valid()).isTrue();
        entityManager.flush();
        reporter.publishEntry("538 entries, validate", sql.count + " SQL statements, "
                + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) + " ms");
        assertThat(sql.count).isBetween(1, smallRosterReads + 2);
    }

    private static final class StatementCounter extends BaseSessionEventListener {
        private int count;

        @Override
        public void jdbcPrepareStatementStart() {
            count++;
        }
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
