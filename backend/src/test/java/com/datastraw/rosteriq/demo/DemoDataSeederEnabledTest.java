package com.datastraw.rosteriq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
        assertThat(brandRepository.count()).isEqualTo(10);
        assertThat(employeeRepository.count()).isEqualTo(32);
        assertThat(ruleRepository.count()).isEqualTo(22);
        assertThat(coverageRepository.count()).isEqualTo(22);
        assertThat(assignmentRepository.count()).isEqualTo(61);
        assertThat(weeklyOffRepository.count()).isEqualTo(32);
        assertThat(availabilityRepository.count()).isEqualTo(5);
        assertThat(leaveRepository.count()).isEqualTo(3);
        assertThat(holidayRepository.count()).isEqualTo(1);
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
        assertThat(brandRepository.count()).isEqualTo(10);
        assertThat(employeeRepository.count()).isEqualTo(32);
        assertThat(assignmentRepository.count()).isEqualTo(61);
        assertThat(ruleRepository.count()).isEqualTo(22);
        assertThat(coverageRepository.count()).isEqualTo(22);
        assertThat(weeklyOffRepository.count()).isEqualTo(32);
        assertThat(availabilityRepository.count()).isEqualTo(5);
        assertThat(leaveRepository.count()).isEqualTo(3);
        assertThat(holidayRepository.count()).isEqualTo(1);
    }
}
