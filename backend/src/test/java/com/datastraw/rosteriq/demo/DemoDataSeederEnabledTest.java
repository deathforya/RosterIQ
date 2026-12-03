package com.datastraw.rosteriq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;

import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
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

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rosteriq-seeder-enabled;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "rosteriq.demo.seed.enabled=true",
        "rosteriq.demo.seed.anchor-date=2026-12-01"
})
class DemoDataSeederEnabledTest {

    @Autowired
    private DemoDataSeeder seeder;

    @Autowired
    private PodRepository podRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private BrandRepository brandRepository;
    @Autowired
    private OperationalProcessRepository processRepository;
    @Autowired
    private EmployeeAssignmentRepository assignmentRepository;
    @Autowired
    private BrandProcessRuleRepository ruleRepository;
    @Autowired
    private CoverageRequirementRepository coverageRepository;
    @Autowired
    private EmployeeWeeklyOffRepository weeklyOffRepository;
    @Autowired
    private EmployeeAvailabilityRepository availabilityRepository;
    @Autowired
    private LeaveRequestRepository leaveRepository;
    @Autowired
    private PublicHolidayRepository holidayRepository;

    @Test
    void enablingPropertyCreatesExpectedDemoRecords() {
        assertThat(podRepository.count()).isEqualTo(3);
        assertThat(processRepository.count()).isEqualTo(5);
        assertThat(brandRepository.count()).isEqualTo(25);
        assertThat(employeeRepository.count()).isEqualTo(32);
        assertThat(ruleRepository.count()).isEqualTo(50);
        assertThat(coverageRepository.count()).isEqualTo(1);
        assertThat(assignmentRepository.count()).isEqualTo(53);
        assertThat(weeklyOffRepository.count()).isEqualTo(32);
        assertThat(availabilityRepository.count()).isEqualTo(5);
        assertThat(leaveRepository.count()).isEqualTo(3);
        assertThat(holidayRepository.count()).isEqualTo(1);
        var assignmentRows = assignmentRepository.findActiveOnDate(LocalDate.of(2026, 12, 1), Pageable.unpaged())
                .getContent();
        var staff = assignmentRows.stream().collect(Collectors.groupingBy(a -> a.getBrand().getId(),
                Collectors.mapping(a -> a.getEmployee().getId(), Collectors.toSet())));
        assertThat(staff).hasSize(25);
        assertThat(staff.values().stream().filter(ids -> ids.size() == 1).count()).isEqualTo(20);
        assertThat(staff.values()).allSatisfy(ids -> assertThat(ids.size()).isBetween(1, 3));
        assertThat(assignmentRows.stream().map(a -> a.getEmployee().getId()).distinct().count()).isEqualTo(32);
        assertThat(coverageRepository.findAll()).anyMatch(requirement -> requirement.getMinimumStaff() > 1);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void fictionalClientsHaveNamedStaffAndDistinctOperatingCalendars() {
        var owner = employeeRepository.findByEmployeeCode("RIQ-001").orElseThrow();
        assertThat(owner.getFirstName() + " " + owner.getLastName()).isEqualTo("Aanya Mehta");
        assertThat(owner.getPod().getName()).isEqualTo("Customer Care");
        var homeTextiles = brandRepository.findByName("Morrow & Loom").orElseThrow();
        var skincare = brandRepository.findByName("Juniper Apothecary").orElseThrow();
        assertThat(homeTextiles.getIndustry()).isEqualTo("Home textiles");
        assertThat(ruleRepository.findByBrandId(homeTextiles.getId())).anyMatch(rule -> rule.getOperatingDays().size() == 7
                && rule.getHolidayPolicy() == HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        assertThat(ruleRepository.findByBrandId(homeTextiles.getId())).anyMatch(rule -> rule.getOperatingDays().size() == 7
                && rule.getHolidayPolicy() == HolidayPolicy.HOLIDAYS_OFF);
        assertThat(ruleRepository.findByBrandId(skincare.getId())).anyMatch(rule -> !rule.getOperatingDays().contains(DayOfWeek.SUNDAY)
                && rule.getHolidayPolicy() == HolidayPolicy.HOLIDAYS_OFF);
    }

    @Test
    void seederUsesConfiguredAnchorDate() {
        assertThat(holidayRepository.findByDateAndRegion(LocalDate.of(2026, 12, 10), "IN")).isPresent();
        assertThat(coverageRepository.findAll())
                .allSatisfy(coverage -> assertThat(coverage.getEffectiveFrom()).isEqualTo(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void runningSeederAgainDoesNotDuplicateRecords() {
        seeder.run();

        assertThat(podRepository.count()).isEqualTo(3);
        assertThat(processRepository.count()).isEqualTo(5);
        assertThat(brandRepository.count()).isEqualTo(25);
        assertThat(employeeRepository.count()).isEqualTo(32);
        assertThat(assignmentRepository.count()).isEqualTo(53);
        assertThat(ruleRepository.count()).isEqualTo(50);
        assertThat(coverageRepository.count()).isEqualTo(1);
        assertThat(weeklyOffRepository.count()).isEqualTo(32);
        assertThat(availabilityRepository.count()).isEqualTo(5);
        assertThat(leaveRepository.count()).isEqualTo(3);
        assertThat(holidayRepository.count()).isEqualTo(1);
    }
}
