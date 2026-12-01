package com.datastraw.rosteriq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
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
        "spring.datasource.url=jdbc:h2:mem:rosteriq-seeder-safety;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
class DemoDataSeederSafetyTest {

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
    @Transactional
    void existingDomainDataIsPreservedAndSeedingIsSkipped() {
        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName("Real Pod");
        podRepository.saveAndFlush(pod);

        Brand brand = new Brand();
        brand.setId(UUID.randomUUID());
        brand.setName("Real Brand");
        brand.setStatus(BrandStatus.ACTIVE);
        brandRepository.saveAndFlush(brand);

        Employee employee = new Employee();
        employee.setId(UUID.randomUUID());
        employee.setEmployeeCode("REAL-001");
        employee.setFirstName("Real");
        employee.setLastName("Employee");
        employee.setEmail("real.employee@example.test");
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setPod(pod);
        employee.setJoiningDate(LocalDate.of(2024, 1, 1));
        employeeRepository.saveAndFlush(employee);

        DemoDataSeeder seeder = new DemoDataSeeder(
                podRepository,
                employeeRepository,
                brandRepository,
                processRepository,
                assignmentRepository,
                ruleRepository,
                coverageRepository,
                weeklyOffRepository,
                availabilityRepository,
                leaveRepository,
                holidayRepository,
                "2026-12-01");

        seeder.run();

        assertThat(podRepository.findByName("Real Pod")).isPresent();
        assertThat(brandRepository.findByName("Real Brand")).isPresent();
        assertThat(employeeRepository.findByEmployeeCode("REAL-001")).isPresent();
        assertThat(employeeRepository.findByEmployeeCode("DEMO-E001")).isEmpty();
        assertThat(employeeRepository.count()).isEqualTo(1);
        assertThat(processRepository.count()).isZero();
        assertThat(assignmentRepository.count()).isZero();
    }
}
