package com.datastraw.rosteriq.demo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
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
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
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

@Component
@Profile("!prod")
@ConditionalOnProperty(name = "rosteriq.demo.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private final PodRepository podRepository;
    private final EmployeeRepository employeeRepository;
    private final BrandRepository brandRepository;
    private final OperationalProcessRepository processRepository;
    private final EmployeeAssignmentRepository assignmentRepository;
    private final BrandProcessRuleRepository ruleRepository;
    private final CoverageRequirementRepository coverageRepository;
    private final EmployeeWeeklyOffRepository weeklyOffRepository;
    private final EmployeeAvailabilityRepository availabilityRepository;
    private final LeaveRequestRepository leaveRepository;
    private final PublicHolidayRepository holidayRepository;

    public DemoDataSeeder(PodRepository podRepository, EmployeeRepository employeeRepository,
            BrandRepository brandRepository, OperationalProcessRepository processRepository,
            EmployeeAssignmentRepository assignmentRepository, BrandProcessRuleRepository ruleRepository,
            CoverageRequirementRepository coverageRepository, EmployeeWeeklyOffRepository weeklyOffRepository,
            EmployeeAvailabilityRepository availabilityRepository, LeaveRequestRepository leaveRepository,
            PublicHolidayRepository holidayRepository) {
        this.podRepository = podRepository;
        this.employeeRepository = employeeRepository;
        this.brandRepository = brandRepository;
        this.processRepository = processRepository;
        this.assignmentRepository = assignmentRepository;
        this.ruleRepository = ruleRepository;
        this.coverageRepository = coverageRepository;
        this.weeklyOffRepository = weeklyOffRepository;
        this.availabilityRepository = availabilityRepository;
        this.leaveRepository = leaveRepository;
        this.holidayRepository = holidayRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (isSeeded()) {
            return;
        }
        seed();
    }

    private boolean isSeeded() {
        return employeeRepository.findAll().stream().anyMatch(e -> e.getEmployeeCode().startsWith("DEMO-"));
    }

    private void seed() {
        // Pods
        List<Pod> pods = new ArrayList<>();
        for (String name : List.of("Pod Alpha", "Pod Beta", "Pod Gamma")) {
            Pod p = new Pod();
            p.setId(UUID.randomUUID());
            p.setName(name);
            podRepository.save(p);
            pods.add(p);
        }

        // Processes
        List<OperationalProcess> processes = new ArrayList<>();
        String[] procCodes = { "CS", "ACC", "NDR", "RET", "SUP" };
        String[] procNames = { "Customer Support", "Abandoned Cart", "NDR", "Retention", "Support" };
        for (int i = 0; i < procCodes.length; i++) {
            OperationalProcess p = new OperationalProcess();
            p.setId(UUID.randomUUID());
            p.setCode("DEMO-" + procCodes[i]);
            p.setName(procNames[i]);
            p.setStatus(ProcessStatus.ACTIVE);
            processRepository.save(p);
            processes.add(p);
        }

        // Brands
        List<Brand> brands = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            Brand b = new Brand();
            b.setId(UUID.randomUUID());
            b.setName("Demo Brand " + i);
            b.setStatus(BrandStatus.ACTIVE);
            brandRepository.save(b);
            brands.add(b);
        }

        // Employees (32)
        List<Employee> employees = new ArrayList<>();
        int idx = 1;
        for (Pod pod : pods) {
            for (int i = 0; i < 11; i++) {
                if (employees.size() >= 32) break;
                Employee e = new Employee();
                e.setId(UUID.randomUUID());
                e.setEmployeeCode("DEMO-E" + String.format("%03d", idx));
                e.setFirstName("Demo");
                e.setLastName("Emp" + idx);
                e.setEmail("demo" + idx + "@example.test");
                e.setStatus(EmployeeStatus.ACTIVE);
                e.setPod(pod);
                e.setJoiningDate(LocalDate.of(2023, 1, 1));
                employeeRepository.save(e);
                employees.add(e);
                idx++;
            }
        }

        // Brand-process rules + coverage
        List<BrandProcessRule> rules = new ArrayList<>();
        for (Brand brand : brands) {
            // each brand uses 1-3 processes
            int procCount = brand.getName().endsWith("1") || brand.getName().endsWith("2") ? 3 : 2;
            for (int i = 0; i < procCount && i < processes.size(); i++) {
                OperationalProcess proc = processes.get(i % processes.size());
                BrandProcessRule rule = new BrandProcessRule();
                rule.setId(UUID.randomUUID());
                rule.setBrand(brand);
                rule.setOperationalProcess(proc);
                Set<DayOfWeek> days = new HashSet<>();
                if (i == 0) {
                    days.addAll(List.of(DayOfWeek.values())); // 365-day
                } else {
                    days.addAll(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY));
                }
                rule.setOperatingDays(days);
                rule.setHolidayPolicy(i == 0 ? HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS : HolidayPolicy.HOLIDAYS_OFF);
                rule.setActive(Boolean.TRUE);
                rule.setDefaultMinimumStaff(1);
                rule.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                rule.setEffectiveTo(LocalDate.of(2026, 6, 30));
                ruleRepository.save(rule);
                rules.add(rule);

                CoverageRequirement cr = new CoverageRequirement();
                cr.setId(UUID.randomUUID());
                cr.setBrandProcessRule(rule);
                cr.setDayOfWeek(DayOfWeek.MONDAY);
                cr.setMinimumStaff(1);
                cr.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                cr.setEffectiveTo(LocalDate.of(2026, 6, 30));
                coverageRepository.save(cr);
            }
        }

        // Assignments: 80% brands single employee handles all processes; 20% (2 brands) have 2-3 employees
        // Identify first 8 brands as single-resource
        List<Brand> singleBrands = brands.subList(0, 8);
        List<Brand> multiBrands = brands.subList(8, 10);

        int empCursor = 0;
        for (Brand brand : singleBrands) {
            Employee emp = employees.get(empCursor++);
            for (BrandProcessRule rule : rules) {
                if (!rule.getBrand().getId().equals(brand.getId())) continue;
                EmployeeAssignment a = new EmployeeAssignment();
                a.setId(UUID.randomUUID());
                a.setEmployee(emp);
                a.setBrand(brand);
                a.setOperationalProcess(rule.getOperationalProcess());
                a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                a.setEffectiveTo(LocalDate.of(2026, 6, 30));
                a.setAllocationPercentage(100);
                a.setPrimaryAssignment(Boolean.TRUE);
                a.setStatus(AssignmentStatus.ACTIVE);
                assignmentRepository.save(a);
            }
        }

        for (Brand brand : multiBrands) {
            List<BrandProcessRule> brandRules = new ArrayList<>();
            for (BrandProcessRule r : rules) if (r.getBrand().getId().equals(brand.getId())) brandRules.add(r);
            int n = brand.getName().endsWith("9") ? 2 : 3;
            for (int i = 0; i < n && i < brandRules.size(); i++) {
                Employee emp = employees.get(empCursor++);
                BrandProcessRule rule = brandRules.get(i % brandRules.size());
                EmployeeAssignment a = new EmployeeAssignment();
                a.setId(UUID.randomUUID());
                a.setEmployee(emp);
                a.setBrand(brand);
                a.setOperationalProcess(rule.getOperationalProcess());
                a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                a.setEffectiveTo(LocalDate.of(2026, 6, 30));
                a.setAllocationPercentage(50);
                a.setPrimaryAssignment(Boolean.TRUE);
                a.setStatus(AssignmentStatus.ACTIVE);
                assignmentRepository.save(a);
            }
            // overlapping process assignment: second employee also handles first process
            if (brandRules.size() > 1) {
                Employee emp = employees.get(empCursor % employees.size());
                EmployeeAssignment a = new EmployeeAssignment();
                a.setId(UUID.randomUUID());
                a.setEmployee(emp);
                a.setBrand(brand);
                a.setOperationalProcess(brandRules.get(0).getOperationalProcess());
                a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                a.setEffectiveTo(LocalDate.of(2026, 6, 30));
                a.setAllocationPercentage(50);
                a.setPrimaryAssignment(Boolean.FALSE);
                a.setStatus(AssignmentStatus.ACTIVE);
                assignmentRepository.save(a);
            }
        }

        // Extra multi-brand assignments for remaining employees
        for (int i = empCursor; i < employees.size(); i++) {
            Employee emp = employees.get(i);
            // assign to first two brands' first process
            for (int b = 0; b < 2; b++) {
                Brand brand = brands.get(b);
                BrandProcessRule rule = rules.stream().filter(r -> r.getBrand().getId().equals(brand.getId())).findFirst().orElse(null);
                if (rule == null) continue;
                EmployeeAssignment a = new EmployeeAssignment();
                a.setId(UUID.randomUUID());
                a.setEmployee(emp);
                a.setBrand(brand);
                a.setOperationalProcess(rule.getOperationalProcess());
                a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
                a.setEffectiveTo(LocalDate.of(2026, 6, 30));
                a.setAllocationPercentage(50);
                a.setPrimaryAssignment(Boolean.FALSE);
                a.setStatus(AssignmentStatus.ACTIVE);
                assignmentRepository.save(a);
            }
        }

        // Weekly offs: varied
        DayOfWeek[] offs = { DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY };
        for (int i = 0; i < employees.size(); i++) {
            EmployeeWeeklyOff wo = new EmployeeWeeklyOff();
            wo.setId(UUID.randomUUID());
            wo.setEmployee(employees.get(i));
            wo.setDayOfWeek(offs[i % offs.length]);
            wo.setEffectiveFrom(LocalDate.of(2026, 6, 1));
            wo.setEffectiveTo(LocalDate.of(2026, 6, 30));
            wo.setActive(Boolean.TRUE);
            weeklyOffRepository.save(wo);
        }

        // Availability: some unavailable dates
        for (int i = 0; i < 5; i++) {
            EmployeeAvailability av = new EmployeeAvailability();
            av.setId(UUID.randomUUID());
            av.setEmployee(employees.get(i));
            av.setDate(LocalDate.of(2026, 6, 8));
            av.setStatus(AvailabilityStatus.UNAVAILABLE);
            availabilityRepository.save(av);
        }

        // Approved leaves
        for (int i = 5; i < 8; i++) {
            LeaveRequest lr = new LeaveRequest();
            lr.setId(UUID.randomUUID());
            lr.setEmployee(employees.get(i));
            lr.setLeaveType(LeaveType.PLANNED_LEAVE);
            lr.setStartDate(LocalDate.of(2026, 6, 15));
            lr.setEndDate(LocalDate.of(2026, 6, 17));
            lr.setStatus(LeaveStatus.APPROVED);
            leaveRepository.save(lr);
        }

        // Public holidays
        PublicHoliday h = new PublicHoliday();
        h.setId(UUID.randomUUID());
        h.setName("Demo Holiday");
        h.setDate(LocalDate.of(2026, 6, 10));
        h.setRegion("IN");
        holidayRepository.save(h);
    }
}
