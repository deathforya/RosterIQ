package com.datastraw.rosteriq.demo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.demo.SampleOperations.Calendar;
import com.datastraw.rosteriq.demo.SampleOperations.Client;
import com.datastraw.rosteriq.demo.SampleOperations.Person;
import com.datastraw.rosteriq.demo.SampleOperations.Process;
import com.datastraw.rosteriq.demo.SampleOperations.Team;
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
        if (existingRecords > 0) {
            log.info("Demo seeding skipped: anchor={}, existingDomainRecords={}, counts={}",
                    anchor, existingRecords, counts);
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

    private SeedStats seed(LocalDate anchor) {
        SeedStats stats = new SeedStats();

        Map<Team, Pod> pods = new EnumMap<>(Team.class);
        for (Team team : Team.values()) {
            Pod pod = new Pod();
            pod.setId(UUID.randomUUID());
            pod.setName(team.title);
            pod.setDescription(team.description);
            pods.put(team, podRepository.save(pod));
            stats.pods++;
        }

        Map<Process, OperationalProcess> processes = new EnumMap<>(Process.class);
        for (Process type : Process.values()) {
            OperationalProcess process = new OperationalProcess();
            process.setId(UUID.randomUUID());
            process.setCode(type.code);
            process.setName(type.title);
            process.setDescription(type.description);
            process.setStatus(ProcessStatus.ACTIVE);
            processes.put(type, processRepository.save(process));
            stats.processes++;
        }

        List<Brand> brands = new ArrayList<>();
        for (Client client : SampleOperations.CLIENTS) {
            Brand brand = new Brand();
            brand.setId(UUID.randomUUID());
            brand.setName(client.name());
            brand.setIndustry(client.industry());
            brand.setStatus(BrandStatus.ACTIVE);
            brands.add(brandRepository.save(brand));
            stats.brands++;
        }

        List<Employee> employees = new ArrayList<>();
        for (Person person : SampleOperations.PEOPLE) {
            Employee employee = new Employee();
            employee.setId(UUID.randomUUID());
            employee.setEmployeeCode("RIQ-%03d".formatted(employees.size() + 1));
            employee.setFirstName(person.firstName());
            employee.setLastName(person.lastName());
            employee.setEmail((person.firstName() + "." + person.lastName()).toLowerCase(Locale.ROOT) + "@example.test");
            employee.setStatus(EmployeeStatus.ACTIVE);
            employee.setPod(pods.get(person.team()));
            employee.setJoiningDate(anchor.minusMonths(7L + employees.size() % 20));
            employees.add(employeeRepository.save(employee));
            stats.employees++;
        }

        for (int employeeIndex = 0; employeeIndex < pods.size(); employeeIndex++) {
            Employee lead = employees.get(employeeIndex);
            Pod pod = lead.getPod();
            pod.setLead(lead);
            podRepository.save(pod);
            stats.podLeads++;
        }

        Map<UUID, List<BrandProcessRule>> rulesByBrand = new LinkedHashMap<>();
        for (int brandIndex = 0; brandIndex < brands.size(); brandIndex++) {
            Brand brand = brands.get(brandIndex);
            Client client = SampleOperations.CLIENTS.get(brandIndex);
            for (int processIndex = 0; processIndex < 2; processIndex++) {
                boolean primary = processIndex == 0;
                Calendar calendar = primary ? client.primaryCalendar() : client.secondaryCalendar();
                BrandProcessRule rule = new BrandProcessRule();
                rule.setId(UUID.randomUUID());
                rule.setBrand(brand);
                rule.setOperationalProcess(processes.get(primary ? client.primary() : client.secondary()));
                rule.setOperatingDays(calendar == Calendar.SUNDAYS_AND_HOLIDAYS_OFF
                        ? EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY) : EnumSet.allOf(DayOfWeek.class));
                rule.setHolidayPolicy(calendar == Calendar.ALWAYS_OPEN
                        ? HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS
                        : HolidayPolicy.HOLIDAYS_OFF);
                if (brandIndex == 0) {
                    rule.setShiftStart(LocalTime.of(primary ? 8 : 12, 0));
                    rule.setShiftEnd(LocalTime.of(primary ? 12 : 16, 0));
                }
                rule.setActive(Boolean.TRUE);
                rule.setDefaultMinimumStaff(1);
                rule.setEffectiveFrom(anchor);
                BrandProcessRule savedRule = ruleRepository.save(rule);
                rulesByBrand.computeIfAbsent(brand.getId(), key -> new ArrayList<>()).add(savedRule);
                stats.rules++;

                if (brandIndex == 20 && primary) {
                    CoverageRequirement coverage = new CoverageRequirement();
                    coverage.setId(UUID.randomUUID());
                    coverage.setBrandProcessRule(savedRule);
                    coverage.setDayOfWeek(DayOfWeek.MONDAY);
                    coverage.setMinimumStaff(2);
                    coverage.setEffectiveFrom(anchor);
                    coverageRepository.save(coverage);
                    stats.coverageRequirements++;
                }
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

        DayOfWeek[] staggeredOffs = {DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY};
        for (int i = 0; i < employees.size(); i++) {
            Client dedicatedClient = i < 20 ? SampleOperations.CLIENTS.get(i) : null;
            boolean sundayClosure = dedicatedClient != null
                    && dedicatedClient.primaryCalendar() == Calendar.SUNDAYS_AND_HOLIDAYS_OFF
                    && dedicatedClient.secondaryCalendar() == Calendar.SUNDAYS_AND_HOLIDAYS_OFF;
            EmployeeWeeklyOff weeklyOff = new EmployeeWeeklyOff();
            weeklyOff.setId(UUID.randomUUID());
            weeklyOff.setEmployee(employees.get(i));
            DayOfWeek offDay = sundayClosure ? DayOfWeek.SUNDAY : staggeredOffs[i % staggeredOffs.length];
            // Ivory Spindle's two support staff both need to be available for its Monday peak.
            weeklyOff.setDayOfWeek(i == 20 ? DayOfWeek.SATURDAY : offDay);
            weeklyOff.setEffectiveFrom(anchor);
            weeklyOff.setActive(Boolean.TRUE);
            weeklyOff.setPreferred(i == 1 || i == 9 || i == 15 || (i >= 20 && i % 5 == 3));
            weeklyOffRepository.save(weeklyOff);
            stats.weeklyOffs++;
        }

        List<String> unavailableReasons = List.of("Home internet outage", "Regional training",
                "Courier partner site visit", "Team induction session", "Inventory count support");
        for (int i = 0; i < unavailableReasons.size(); i++) {
            EmployeeAvailability availability = new EmployeeAvailability();
            availability.setId(UUID.randomUUID());
            availability.setEmployee(employees.get(i));
            availability.setDate(anchor.plusDays(7L + i));
            availability.setStatus(AvailabilityStatus.UNAVAILABLE);
            availability.setReason(unavailableReasons.get(i));
            availabilityRepository.save(availability);
            stats.availability++;
        }

        List<String> leaveReasons = List.of("Planned family travel", "Personal leave", "Compensatory day for campaign coverage");
        for (int i = 0; i < leaveReasons.size(); i++) {
            LeaveRequest leave = new LeaveRequest();
            leave.setId(UUID.randomUUID());
            leave.setEmployee(employees.get(i + 5));
            leave.setLeaveType(i == 2 ? LeaveType.COMP_OFF : LeaveType.PLANNED_LEAVE);
            LocalDate startDate = anchor.plusDays(14L + i * 2);
            leave.setStartDate(startDate);
            leave.setEndDate(startDate.plusDays(i == 0 ? 2 : 0));
            leave.setStatus(LeaveStatus.APPROVED);
            leave.setReason(leaveReasons.get(i));
            leaveRepository.save(leave);
            stats.leaves++;
        }

        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Regional Civic Holiday");
        holiday.setDate(anchor.plusDays(9));
        holiday.setRegion(HOLIDAY_REGION);
        holiday.setDescription("A fictional regional holiday used to exercise different client calendars.");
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
