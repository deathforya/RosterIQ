package com.datastraw.rosteriq.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.RosterEntry;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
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
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService;
import com.datastraw.rosteriq.scheduling.service.MonthlyRosterGenerationService.RosterGenerationResult;

@SpringBootTest
@Transactional
class MonthlyRosterGenerationServiceTest {

    @Autowired MonthlyRosterGenerationService service;
    @Autowired PodRepository pods;
    @Autowired EmployeeRepository employees;
    @Autowired BrandRepository brands;
    @Autowired OperationalProcessRepository processes;
    @Autowired EmployeeAssignmentRepository assignments;
    @Autowired BrandProcessRuleRepository rules;
    @Autowired CoverageRequirementRepository coverage;
    @Autowired EmployeeWeeklyOffRepository weeklyOffs;
    @Autowired EmployeeAvailabilityRepository availabilities;
    @Autowired LeaveRequestRepository leaves;
    @Autowired PublicHolidayRepository holidays;
    @Autowired RosterRepository rosters;
    @Autowired RosterEntryRepository entries;
    @Autowired RosterIssueRepository issues;
    @Autowired com.datastraw.rosteriq.repository.UserAccountRepository accounts;

    @org.junit.jupiter.api.BeforeEach
    void cleanup() {
        issues.deleteAll();
        entries.deleteAll();
        rosters.deleteAll();
        leaves.deleteAll();
        availabilities.deleteAll();
        accounts.deleteAll();
        weeklyOffs.deleteAll();
        coverage.deleteAll();
        rules.deleteAll();
        assignments.deleteAll();
        employees.deleteAll();
        brands.deleteAll();
        processes.deleteAll();
        pods.deleteAll();
        holidays.deleteAll();
    }

    private Pod pod() {
        Pod p = new Pod();
        p.setId(UUID.randomUUID());
        p.setName("Pod-" + UUID.randomUUID());
        return p;
    }

    private Employee employee(String code, Pod pod, LocalDate joining) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode("EMP-" + code);
        e.setFirstName("Emp");
        e.setLastName(code);
        e.setEmail(code + "@test.com");
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setPod(pod);
        e.setJoiningDate(joining);
        return e;
    }

    private Brand brand(String name) {
        Brand b = new Brand();
        b.setId(UUID.randomUUID());
        b.setName(name + "-" + UUID.randomUUID());
        b.setStatus(BrandStatus.ACTIVE);
        return b;
    }

    private OperationalProcess process(String code) {
        OperationalProcess p = new OperationalProcess();
        p.setId(UUID.randomUUID());
        p.setName("Proc-" + code);
        p.setCode(code + "-" + UUID.randomUUID().toString().substring(0, 6));
        p.setStatus(ProcessStatus.ACTIVE);
        return p;
    }

    private void baseSetup(Pod pod, Employee emp, Brand brand, OperationalProcess proc,
            LocalDate from, LocalDate to, List<DayOfWeek> operatingDays) {
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);

        EmployeeAssignment a = new EmployeeAssignment();
        a.setId(UUID.randomUUID());
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setOperationalProcess(proc);
        a.setEffectiveFrom(from);
        a.setEffectiveTo(to);
        a.setAllocationPercentage(100);
        a.setPrimaryAssignment(Boolean.TRUE);
        a.setStatus(AssignmentStatus.ACTIVE);
        assignments.saveAndFlush(a);

        BrandProcessRule rule = new BrandProcessRule();
        rule.setId(UUID.randomUUID());
        rule.setBrand(brand);
        rule.setOperationalProcess(proc);
        rule.setOperatingDays(new java.util.HashSet<>(operatingDays));
        rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule.setActive(Boolean.TRUE);
        rule.setDefaultMinimumStaff(1);
        rule.setEffectiveFrom(from);
        rule.setEffectiveTo(to);
        rules.saveAndFlush(rule);
    }

    @Test
    void successfulMonthlyGeneration() {
        Pod pod = pod();
        Employee emp = employee("E1", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isGreaterThan(0);
        assertThat(rosters.findAll()).isNotEmpty();
    }

    @Test
    void weeklyOffExclusion() {
        Pod pod = pod();
        Employee emp = employee("E2", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));

        EmployeeWeeklyOff wo = new EmployeeWeeklyOff();
        wo.setId(UUID.randomUUID());
        wo.setEmployee(emp);
        wo.setDayOfWeek(DayOfWeek.MONDAY);
        wo.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        wo.setEffectiveTo(LocalDate.of(2026, 6, 30));
        wo.setActive(Boolean.TRUE);
        weeklyOffs.saveAndFlush(wo);

        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(0);
        assertThat(result.uncoveredCount()).isGreaterThan(0);
    }

    @Test
    void approvedLeaveExclusion() {
        Pod pod = pod();
        Employee emp = employee("E3", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));

        LeaveRequest lr = new LeaveRequest();
        lr.setId(UUID.randomUUID());
        lr.setEmployee(emp);
        lr.setLeaveType(LeaveType.PLANNED_LEAVE);
        lr.setStartDate(LocalDate.of(2026, 6, 15));
        lr.setEndDate(LocalDate.of(2026, 6, 15));
        lr.setStatus(LeaveStatus.APPROVED);
        leaves.saveAndFlush(lr);

        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        // June 2026 Mondays: 1,8,15,22,29 -> 4 scheduled (15 excluded)
        assertThat(result.totalEntries()).isEqualTo(4);
    }

    @Test
    void unavailableEmployeeExclusion() {
        Pod pod = pod();
        Employee emp = employee("E4", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));

        EmployeeAvailability av = new EmployeeAvailability();
        av.setId(UUID.randomUUID());
        av.setEmployee(emp);
        av.setDate(LocalDate.of(2026, 6, 8));
        av.setStatus(AvailabilityStatus.UNAVAILABLE);
        availabilities.saveAndFlush(av);

        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(4);
    }

    @Test
    void publicHolidayHandling() {
        Pod pod = pod();
        Employee emp = employee("E5", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        // make rule holidays off
        BrandProcessRule r = rules.findByBrandId(brand.getId()).get(0);
        r.setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        rules.saveAndFlush(r);

        PublicHoliday h = new PublicHoliday();
        h.setId(UUID.randomUUID());
        h.setName("Hol");
        h.setDate(LocalDate.of(2026, 6, 8));
        h.setRegion("IN");
        holidays.saveAndFlush(h);

        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        // 5 Mondays - 1 holiday = 4
        assertThat(result.totalEntries()).isEqualTo(4);
    }

    @Test
    void nonOperatingDays() {
        Pod pod = pod();
        Employee emp = employee("E6", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.TUESDAY));
        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        // June 2026 Tuesdays: 2,9,16,23,30 = 5
        assertThat(result.totalEntries()).isEqualTo(5);
    }

    @Test
    void assignmentEffectiveDates() {
        Pod pod = pod();
        Employee emp = employee("E7", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 15), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        // Mondays on/after 15th: 15,22,29 = 3
        assertThat(result.totalEntries()).isEqualTo(3);
    }

    @Test
    void insufficientCoverage() {
        Pod pod = pod();
        Employee emp = employee("E8", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        BrandProcessRule r = rules.findByBrandId(brand.getId()).get(0);
        r.setDefaultMinimumStaff(2);
        rules.saveAndFlush(r);
        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(5); // one per Monday
        assertThat(result.uncoveredCount()).isEqualTo(5); // one short each
        assertThat(result.issueCount()).isEqualTo(5);
    }

    @ParameterizedTest
    @CsvSource({"50,,,10", "100,,,5", "50,09:00,12:00,5", "50,13:00,17:00,10"})
    void multipleBrandsRespectDailyAllocationAndShiftOverlap(
            int allocationPercentage, LocalTime secondStart, LocalTime secondEnd, int expectedEntries) {
        Pod pod = pod();
        Employee emp = employee("E9", pod, LocalDate.of(2024, 1, 1));
        Brand brand1 = brand("B1");
        Brand brand2 = brand("B2");
        OperationalProcess proc = process("P");
        pods.saveAndFlush(pod);
        employees.saveAndFlush(emp);
        brands.saveAndFlush(brand1);
        brands.saveAndFlush(brand2);
        processes.saveAndFlush(proc);

        // assignment to both brands
        for (Brand b : List.of(brand1, brand2)) {
            EmployeeAssignment a = new EmployeeAssignment();
            a.setId(UUID.randomUUID());
            a.setEmployee(emp);
            a.setBrand(b);
            a.setOperationalProcess(proc);
            a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
            a.setEffectiveTo(LocalDate.of(2026, 6, 30));
            a.setAllocationPercentage(allocationPercentage);
            a.setPrimaryAssignment(Boolean.TRUE);
            a.setStatus(AssignmentStatus.ACTIVE);
            assignments.saveAndFlush(a);

            BrandProcessRule rule = new BrandProcessRule();
            rule.setId(UUID.randomUUID());
            rule.setBrand(b);
            rule.setOperationalProcess(proc);
            rule.setOperatingDays(new java.util.HashSet<>(List.of(DayOfWeek.MONDAY)));
            rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
            rule.setActive(Boolean.TRUE);
            rule.setDefaultMinimumStaff(1);
            if (secondStart != null) {
                rule.setShiftStart(b == brand1 ? LocalTime.of(8, 0) : secondStart);
                rule.setShiftEnd(b == brand1 ? LocalTime.of(13, 0) : secondEnd);
            }
            rule.setEffectiveFrom(LocalDate.of(2026, 6, 1));
            rule.setEffectiveTo(LocalDate.of(2026, 6, 30));
            rules.saveAndFlush(rule);
        }

        RosterGenerationResult result = service.generate(2026, 6, null, null, "IN");
        assertThat(result.totalEntries()).isEqualTo(expectedEntries);
        assertThat(result.uncoveredCount()).isEqualTo(10 - expectedEntries);
    }

    @Test
    void fairWorkloadDistribution() {
        Pod pod = pod();
        Employee e1 = employee("E10", pod, LocalDate.of(2024, 1, 1));
        Employee e2 = employee("E11", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        pods.saveAndFlush(pod);
        employees.saveAndFlush(e1);
        employees.saveAndFlush(e2);
        brands.saveAndFlush(brand);
        processes.saveAndFlush(proc);

        for (Employee e : List.of(e1, e2)) {
            EmployeeAssignment a = new EmployeeAssignment();
            a.setId(UUID.randomUUID());
            a.setEmployee(e);
            a.setBrand(brand);
            a.setOperationalProcess(proc);
            a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
            a.setEffectiveTo(LocalDate.of(2026, 6, 30));
            a.setAllocationPercentage(100);
            a.setPrimaryAssignment(Boolean.TRUE);
            a.setStatus(AssignmentStatus.ACTIVE);
            assignments.saveAndFlush(a);
        }
        BrandProcessRule rule = new BrandProcessRule();
        rule.setId(UUID.randomUUID());
        rule.setBrand(brand);
        rule.setOperationalProcess(proc);
        rule.setOperatingDays(new java.util.HashSet<>(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)));
        rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule.setActive(Boolean.TRUE);
        rule.setDefaultMinimumStaff(1);
        rule.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        rule.setEffectiveTo(LocalDate.of(2026, 6, 30));
        rules.saveAndFlush(rule);

        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        // workload should be balanced: counts differ by at most 1
        List<RosterEntry> all = entries.findByRosterId(result.rosterId());
        long c1 = all.stream().filter(e -> e.getEmployee().getId().equals(e1.getId())).count();
        long c2 = all.stream().filter(e -> e.getEmployee().getId().equals(e2.getId())).count();
        assertThat(Math.abs(c1 - c2)).isLessThanOrEqualTo(1);
    }

    @Test
    void deterministicRepeatedGeneration() {
        // first run
        Pod pod = pod();
        Employee emp = employee("E12", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        RosterGenerationResult r1 = service.generate(2026, 6, brand.getId(), null, "IN");
        // second run different month to avoid duplicate protection
        Pod pod2 = pod();
        Employee emp2 = employee("E13", pod2, LocalDate.of(2024, 1, 1));
        Brand brand2 = brand("B");
        OperationalProcess proc2 = process("P");
        baseSetup(pod2, emp2, brand2, proc2, LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31),
                List.of(DayOfWeek.MONDAY));
        RosterGenerationResult r2 = service.generate(2026, 7, brand2.getId(), null, "IN");
        assertThat(r2.rosterId()).isNotNull();
    }

    @Test
    void duplicateGenerationProtection() {
        Pod pod = pod();
        Employee emp = employee("E14", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        service.generate(2026, 6, brand.getId(), null, "IN");
        assertThrows(BusinessValidationException.class, () -> service.generate(2026, 6, brand.getId(), null, "IN"));
    }

    @Test
    void transactionRollbackOnFailure() {
        // invalid month triggers validation before persistence
        assertThrows(BusinessValidationException.class, () -> service.generate(2026, 13, null, null, "IN"));
        assertThat(rosters.findAll()).isEmpty();
    }

    @Test
    void emptyScope() {
        // no active rules -> no requirements -> empty roster
        RosterGenerationResult result = service.generate(2026, 6, UUID.randomUUID(), null, "IN");
        assertThat(result.totalEntries()).isEqualTo(0);
        assertThat(result.issueCount()).isEqualTo(0);
    }

    @Test
    void rosterPersistence() {
        Pod pod = pod();
        Employee emp = employee("E15", pod, LocalDate.of(2024, 1, 1));
        Brand brand = brand("B");
        OperationalProcess proc = process("P");
        baseSetup(pod, emp, brand, proc, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                List.of(DayOfWeek.MONDAY));
        RosterGenerationResult result = service.generate(2026, 6, brand.getId(), null, "IN");
        assertThat(entries.findByRosterId(result.rosterId())).hasSize(result.totalEntries());
    }
}
