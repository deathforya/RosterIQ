package com.datastraw.rosteriq.demo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
@ConditionalOnProperty(name = "rosteriq.demo.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_PREFIX = "DEMO-";
    private static final String HOLIDAY_REGION = "IN";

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
    private final String anchorDateProperty;

    public DemoDataSeeder(PodRepository podRepository, EmployeeRepository employeeRepository,
            BrandRepository brandRepository, OperationalProcessRepository processRepository,
            EmployeeAssignmentRepository assignmentRepository, BrandProcessRuleRepository ruleRepository,
            CoverageRequirementRepository coverageRepository, EmployeeWeeklyOffRepository weeklyOffRepository,
            EmployeeAvailabilityRepository availabilityRepository, LeaveRequestRepository leaveRepository,
            PublicHolidayRepository holidayRepository,
            @Value("${rosteriq.demo.seed.anchor-date:}") String anchorDateProperty) {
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
        this.anchorDateProperty = anchorDateProperty;
    }

    @Override
    @Transactional
    public void run(String... args) {
        LocalDate anchor = resolveAnchorDate();
        Map<String, Long> counts = countDomainRecords();
        long existingRecords = counts.values().stream().mapToLong(Long::longValue).sum();
        long demoMarkers = countDemoMarkers(anchor);

        if (existingRecords > 0 || demoMarkers > 0) {
            log.info("Demo seeding skipped: anchor={}, existingDomainRecords={}, demoMarkers={}, counts={}",
                    anchor, existingRecords, demoMarkers, counts);
            return;
        }

        SeedStats stats = seed(anchor);
        log.info("Demo seeding completed: starting {}, {}", anchor, stats);
    }

    private LocalDate resolveAnchorDate() {
        if (anchorDateProperty != null && !anchorDateProperty.isBlank()) {
            return LocalDate.parse(anchorDateProperty.trim());
        }
        return LocalDate.now().withDayOfMonth(1);
    }

    private Map<String, Long> countDomainRecords() {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("pods", podRepository.count());
        counts.put("brands", brandRepository.count());
        counts.put("processes", processRepository.count());
        counts.put("employees", employeeRepository.count());
        counts.put("assignments", assignmentRepository.count());
        counts.put("rules", ruleRepository.count());
        counts.put("coverageRequirements", coverageRepository.count());
        counts.put("weeklyOffs", weeklyOffRepository.count());
        counts.put("availability", availabilityRepository.count());
        counts.put("leaves", leaveRepository.count());
        counts.put("holidays", holidayRepository.count());
        return counts;
    }

    private long countDemoMarkers(LocalDate anchor) {
        long markers = 0;
        for (int i = 1; i <= 3; i++) {
            if (podRepository.findByName(podName(i)).isPresent()) {
                markers++;
            }
        }
        for (String code : List.of("CS", "ACC", "NDR", "RET", "SUP")) {
            if (processRepository.findByCode(processCode(code)).isPresent()) {
                markers++;
            }
        }
        for (int i = 1; i <= 25; i++) {
            if (brandRepository.findByName(brandName(i)).isPresent()) {
                markers++;
            }
        }
        for (int i = 1; i <= 32; i++) {
            if (employeeRepository.findByEmployeeCode(employeeCode(i)).isPresent()) {
                markers++;
            }
        }
        if (holidayRepository.findByDateAndRegion(anchor.plusDays(9), HOLIDAY_REGION)
                .filter(holiday -> holidayName().equals(holiday.getName()))
                .isPresent()) {
            markers++;
        }
        return markers;
    }

    private SeedStats seed(LocalDate anchor) {
        SeedStats stats = new SeedStats();

        List<Pod> pods = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Pod pod = new Pod();
            pod.setId(UUID.randomUUID());
            pod.setName(podName(i));
            pods.add(podRepository.save(pod));
            stats.pods++;
        }

        String[] codes = { "CS", "ACC", "NDR", "RET", "SUP" };
        String[] names = { "Customer Support", "Abandoned Cart", "NDR", "Retention", "Support" };
        List<OperationalProcess> processes = new ArrayList<>();
        for (int i = 0; i < codes.length; i++) {
            OperationalProcess process = new OperationalProcess();
            process.setId(UUID.randomUUID());
            process.setCode(processCode(codes[i]));
            process.setName(names[i]);
            process.setStatus(ProcessStatus.ACTIVE);
            processes.add(processRepository.save(process));
            stats.processes++;
        }

        List<Brand> brands = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            Brand brand = new Brand();
            brand.setId(UUID.randomUUID());
            brand.setName(brandName(i));
            brand.setStatus(BrandStatus.ACTIVE);
            brands.add(brandRepository.save(brand));
            stats.brands++;
        }

        List<Employee> employees = new ArrayList<>();
        for (int i = 1; i <= 32; i++) {
            Employee employee = new Employee();
            employee.setId(UUID.randomUUID());
            employee.setEmployeeCode(employeeCode(i));
            employee.setFirstName("Demo");
            employee.setLastName("Emp" + i);
            employee.setEmail("demo" + i + "@example.test");
            employee.setStatus(EmployeeStatus.ACTIVE);
            employee.setPod(pods.get((i - 1) % pods.size()));
            employee.setJoiningDate(LocalDate.of(2023, 1, 1));
            employees.add(employeeRepository.save(employee));
            stats.employees++;
        }

        for (int p = 0; p < pods.size(); p++) {
            Pod pod = pods.get(p);
            Employee lead = employees.get(p);
            pod.setLead(lead);
            podRepository.save(pod);
            stats.podLeads++;
        }

        Map<UUID, List<BrandProcessRule>> rulesByBrand = new LinkedHashMap<>();
        for (int brandIndex = 0; brandIndex < brands.size(); brandIndex++) {
            Brand brand = brands.get(brandIndex);
            for (int processIndex = 0; processIndex < 2; processIndex++) {
                BrandProcessRule rule = new BrandProcessRule();
                rule.setId(UUID.randomUUID());
                rule.setBrand(brand);
                rule.setOperationalProcess(processes.get((brandIndex + processIndex) % processes.size()));
                Set<java.time.DayOfWeek> days = new HashSet<>();
                if (processIndex == 0 || brandIndex % 3 == 0) {
                    days.addAll(List.of(java.time.DayOfWeek.values()));
                } else {
                    days.addAll(List.of(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.TUESDAY,
                            java.time.DayOfWeek.WEDNESDAY, java.time.DayOfWeek.THURSDAY,
                            java.time.DayOfWeek.FRIDAY, java.time.DayOfWeek.SATURDAY));
                }
                rule.setOperatingDays(days);
                rule.setHolidayPolicy(processIndex == 0
                        ? HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS
                        : HolidayPolicy.HOLIDAYS_OFF);
                if (brandIndex % 5 == 0) {
                    rule.setShiftStart(LocalTime.of(processIndex == 0 ? 8 : 12, 0));
                    rule.setShiftEnd(LocalTime.of(processIndex == 0 ? 12 : 16, 0));
                }
                rule.setActive(Boolean.TRUE);
                rule.setDefaultMinimumStaff(1);
                rule.setEffectiveFrom(anchor);
                BrandProcessRule savedRule = ruleRepository.save(rule);
                rulesByBrand.computeIfAbsent(brand.getId(), key -> new ArrayList<>()).add(savedRule);
                stats.rules++;

                CoverageRequirement coverage = new CoverageRequirement();
                coverage.setId(UUID.randomUUID());
                coverage.setBrandProcessRule(savedRule);
                coverage.setDayOfWeek(java.time.DayOfWeek.MONDAY);
                coverage.setMinimumStaff(brandIndex == 20 && processIndex == 0 ? 2 : 1);
                coverage.setEffectiveFrom(anchor);
                coverageRepository.save(coverage);
                stats.coverageRequirements++;
            }
        }

        for (int brandIndex = 0; brandIndex < 20; brandIndex++) {
            Brand brand = brands.get(brandIndex);
            Employee employee = employees.get(brandIndex);
            List<BrandProcessRule> brandRules = rulesByBrand.get(brand.getId());
            int allocation = 100 / brandRules.size();
            for (int ruleIndex = 0; ruleIndex < brandRules.size(); ruleIndex++) {
                assign(stats, employee, brand, brandRules.get(ruleIndex).getOperationalProcess(),
                        allocation, ruleIndex == 0, anchor);
            }
        }

        int[][] multiEmployeeBrands = {{20, 21, 22}, {23, 24}, {25, 26}, {27, 28, 29}, {29, 30, 31}};
        for (int groupIndex = 0; groupIndex < multiEmployeeBrands.length; groupIndex++) {
            Brand brand = brands.get(20 + groupIndex);
            List<BrandProcessRule> brandRules = rulesByBrand.get(brand.getId());
            int[] staffing = multiEmployeeBrands[groupIndex];
            for (int i = 0; i < staffing.length; i++) {
                int employeeIndex = staffing[i];
                assign(stats, employees.get(employeeIndex), brand, brandRules.get(i % brandRules.size()).getOperationalProcess(),
                        employeeIndex == 29 ? 50 : 100, i < brandRules.size(), anchor);
            }
        }

        java.time.DayOfWeek[] offs = { java.time.DayOfWeek.SATURDAY, java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.MONDAY };
        for (int i = 0; i < employees.size(); i++) {
            EmployeeWeeklyOff weeklyOff = new EmployeeWeeklyOff();
            weeklyOff.setId(UUID.randomUUID());
            weeklyOff.setEmployee(employees.get(i));
            weeklyOff.setDayOfWeek(offs[i % offs.length]);
            weeklyOff.setEffectiveFrom(anchor);
            weeklyOff.setActive(Boolean.TRUE);
            weeklyOff.setPreferred(i % 4 != 0);
            weeklyOffRepository.save(weeklyOff);
            stats.weeklyOffs++;
        }

        for (int i = 0; i < 5; i++) {
            EmployeeAvailability availability = new EmployeeAvailability();
            availability.setId(UUID.randomUUID());
            availability.setEmployee(employees.get(i));
            availability.setDate(anchor.plusDays(7));
            availability.setStatus(AvailabilityStatus.UNAVAILABLE);
            availability.setReason("Demo unavailable date");
            availabilityRepository.save(availability);
            stats.availability++;
        }

        for (int i = 5; i < 8; i++) {
            LeaveRequest leave = new LeaveRequest();
            leave.setId(UUID.randomUUID());
            leave.setEmployee(employees.get(i));
            leave.setLeaveType(i == 7 ? LeaveType.COMP_OFF : LeaveType.PLANNED_LEAVE);
            leave.setStartDate(anchor.plusDays(14));
            leave.setEndDate(anchor.plusDays(16));
            leave.setStatus(LeaveStatus.APPROVED);
            leave.setReason("Demo approved leave");
            leaveRepository.save(leave);
            stats.leaves++;
        }

        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName(holidayName());
        holiday.setDate(anchor.plusDays(9));
        holiday.setRegion(HOLIDAY_REGION);
        holiday.setDescription("Demo public holiday");
        holidayRepository.save(holiday);
        stats.holidays++;

        return stats;
    }

    private void assign(SeedStats stats, Employee employee, Brand brand, OperationalProcess process,
            int allocation, boolean primary, LocalDate from) {
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setEmployee(employee);
        assignment.setBrand(brand);
        assignment.setOperationalProcess(process);
        assignment.setEffectiveFrom(from);
        assignment.setAllocationPercentage(allocation);
        assignment.setPrimaryAssignment(primary);
        assignment.setStatus(AssignmentStatus.ACTIVE);
        assignmentRepository.save(assignment);
        stats.assignments++;
    }

    private String podName(int index) {
        return DEMO_PREFIX + " Pod " + index;
    }

    private String processCode(String code) {
        return DEMO_PREFIX + code;
    }

    private String brandName(int index) {
        return DEMO_PREFIX + " Brand " + index;
    }

    private String employeeCode(int index) {
        return String.format("DEMO-E%03d", index);
    }

    private String holidayName() {
        return DEMO_PREFIX + " Holiday";
    }

    private static final class SeedStats {
        private int pods;
        private int podLeads;
        private int processes;
        private int brands;
        private int employees;
        private int assignments;
        private int rules;
        private int coverageRequirements;
        private int weeklyOffs;
        private int availability;
        private int leaves;
        private int holidays;

        @Override
        public String toString() {
            return "pods=" + pods
                    + ", podLeads=" + podLeads
                    + ", processes=" + processes
                    + ", brands=" + brands
                    + ", employees=" + employees
                    + ", assignments=" + assignments
                    + ", rules=" + rules
                    + ", coverageRequirements=" + coverageRequirements
                    + ", weeklyOffs=" + weeklyOffs
                    + ", availability=" + availability
                    + ", leaves=" + leaves
                    + ", holidays=" + holidays;
        }
    }
}
