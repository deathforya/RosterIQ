package com.datastraw.rosteriq.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.UUID;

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
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.support.DomainFixtures;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DomainPersistenceTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PodRepository podRepository;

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

    private EmployeeAssignment assignment(Employee employee, Brand brand,
            OperationalProcess process, LocalDate from, LocalDate to,
            int allocation, boolean primary, AssignmentStatus status) {
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setEmployee(employee);
        assignment.setBrand(brand);
        assignment.setOperationalProcess(process);
        assignment.setEffectiveFrom(from);
        assignment.setEffectiveTo(to);
        assignment.setAllocationPercentage(allocation);
        assignment.setPrimaryAssignment(primary);
        assignment.setStatus(status);
        return assignment;
    }

    private EmployeeWeeklyOff weeklyOff(Employee employee, DayOfWeek day,
            LocalDate from, LocalDate to, boolean active) {
        EmployeeWeeklyOff weeklyOff = new EmployeeWeeklyOff();
        weeklyOff.setId(UUID.randomUUID());
        weeklyOff.setEmployee(employee);
        weeklyOff.setDayOfWeek(day);
        weeklyOff.setEffectiveFrom(from);
        weeklyOff.setEffectiveTo(to);
        weeklyOff.setActive(active);
        return weeklyOff;
    }

    @Test
    void persistsEmployeeWithPodRelationship() {
        Pod pod = podRepository.save(DomainFixtures.pod("Customer Care Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-201", "Asha", "asha.201@example.com", pod));

        Employee reloaded = employeeRepository.findById(employee.getId()).orElseThrow();

        assertThat(reloaded.getPod().getId()).isEqualTo(pod.getId());
        assertThat(employeeRepository.findByPodId(pod.getId()))
                .extracting(Employee::getId)
                .contains(employee.getId());
    }

    @Test
    void persistsPodLeadRelationship() {
        Pod pod = podRepository.save(DomainFixtures.pod("Retention Pod"));
        Employee lead = employeeRepository.save(DomainFixtures.employee(
                "EMP-202", "Ravi", "ravi.202@example.com", pod));

        pod.setLead(lead);
        podRepository.saveAndFlush(pod);

        assertThat(podRepository.findByLeadId(lead.getId()))
                .extracting(Pod::getId)
                .contains(pod.getId());

        Pod unassigned = podRepository.save(DomainFixtures.pod("Unassigned Pod"));
        assertThat(podRepository.findByLeadIsNull())
                .extracting(Pod::getId)
                .contains(unassigned.getId());
    }

    @Test
    void persistsMultipleEmployeesAssignedToOneBrandAndProcess() {
        Pod pod = podRepository.save(DomainFixtures.pod("Support Pod"));
        Brand brand = brandRepository.save(DomainFixtures.brand("Brand One"));
        OperationalProcess process = processRepository.save(
                DomainFixtures.process("Customer Support", "CS"));

        Employee first = employeeRepository.save(DomainFixtures.employee(
                "EMP-203", "Meera", "meera.203@example.com", pod));
        Employee second = employeeRepository.save(DomainFixtures.employee(
                "EMP-204", "Arjun", "arjun.204@example.com", pod));

        assignmentRepository.save(assignment(first, brand, process,
                LocalDate.of(2024, 1, 1), null, 100, true, AssignmentStatus.ACTIVE));
        assignmentRepository.save(assignment(second, brand, process,
                LocalDate.of(2024, 1, 1), null, 50, false, AssignmentStatus.ACTIVE));

        assertThat(assignmentRepository.findByBrandId(brand.getId())).hasSize(2);
        assertThat(assignmentRepository.findByBrandIdAndOperationalProcessId(
                brand.getId(), process.getId())).hasSize(2);
        assertThat(assignmentRepository.findActiveAssignmentsOnDate(
                second.getId(), AssignmentStatus.ACTIVE, LocalDate.of(2024, 6, 1))).hasSize(1);
    }

    @Test
    void persistsMultipleBrandsAssignedToOneEmployee() {
        Pod pod = podRepository.save(DomainFixtures.pod("Shared Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-205", "Neha", "neha.205@example.com", pod));
        Brand firstBrand = brandRepository.save(DomainFixtures.brand("Brand Alpha"));
        Brand secondBrand = brandRepository.save(DomainFixtures.brand("Brand Beta"));
        OperationalProcess process = processRepository.save(
                DomainFixtures.process("Retention", "RET"));

        assignmentRepository.save(assignment(employee, firstBrand, process,
                LocalDate.of(2024, 1, 1), null, 60, true, AssignmentStatus.ACTIVE));
        assignmentRepository.save(assignment(employee, secondBrand, process,
                LocalDate.of(2024, 1, 1), null, 40, false, AssignmentStatus.ACTIVE));

        assertThat(assignmentRepository.findByEmployeeId(employee.getId())).hasSize(2);
        assertThat(assignmentRepository.findActiveAssignmentsOnDate(
                employee.getId(), AssignmentStatus.ACTIVE, LocalDate.of(2024, 2, 1)))
                .extracting(assignment -> assignment.getBrand().getId())
                .containsExactlyInAnyOrder(firstBrand.getId(), secondBrand.getId());
    }

    @Test
    void keepsHistoricalAssignmentsWithoutUniquenessConflicts() {
        Pod pod = podRepository.save(DomainFixtures.pod("History Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-206", "Kiran", "kiran.206@example.com", pod));
        Brand brand = brandRepository.save(DomainFixtures.brand("Brand History"));
        OperationalProcess process = processRepository.save(
                DomainFixtures.process("NDR", "NDR"));

        assignmentRepository.save(assignment(employee, brand, process,
                LocalDate.of(2023, 1, 1), LocalDate.of(2023, 6, 30),
                100, true, AssignmentStatus.INACTIVE));
        assignmentRepository.save(assignment(employee, brand, process,
                LocalDate.of(2023, 7, 1), null, 100, true, AssignmentStatus.ACTIVE));

        assertThat(assignmentRepository.findByEmployeeId(employee.getId())).hasSize(2);
        assertThat(assignmentRepository.findActiveAssignmentsOnDate(
                employee.getId(), AssignmentStatus.ACTIVE, LocalDate.of(2023, 3, 1))).isEmpty();
        assertThat(assignmentRepository.findActiveAssignmentsOnDate(
                employee.getId(), AssignmentStatus.ACTIVE, LocalDate.of(2024, 1, 1))).hasSize(1);
    }

    @Test
    void supportsDifferentWeeklyOffPatternsPerEmployee() {
        Pod pod = podRepository.save(DomainFixtures.pod("Offs Pod"));
        Employee saturdayOff = employeeRepository.save(DomainFixtures.employee(
                "EMP-207", "Suresh", "suresh.207@example.com", pod));
        Employee sundayOff = employeeRepository.save(DomainFixtures.employee(
                "EMP-208", "Anil", "anil.208@example.com", pod));

        weeklyOffRepository.save(weeklyOff(saturdayOff, DayOfWeek.SATURDAY,
                LocalDate.of(2024, 1, 1), null, true));
        weeklyOffRepository.save(weeklyOff(sundayOff, DayOfWeek.SUNDAY,
                LocalDate.of(2024, 1, 1), null, true));

        LocalDate checkDate = LocalDate.of(2024, 5, 6);
        assertThat(weeklyOffRepository.findActiveWeeklyOffOnDate(
                saturdayOff.getId(), DayOfWeek.SATURDAY, checkDate)).isPresent();
        assertThat(weeklyOffRepository.findActiveWeeklyOffOnDate(
                saturdayOff.getId(), DayOfWeek.SUNDAY, checkDate)).isEmpty();
        assertThat(weeklyOffRepository.findActiveWeeklyOffOnDate(
                sundayOff.getId(), DayOfWeek.SUNDAY, checkDate)).isPresent();
    }

    @Test
    void rejectsDuplicateWeeklyOffForSameEmployeeDayAndEffectiveDate() {
        Pod pod = podRepository.save(DomainFixtures.pod("Duplicate Off Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-209", "Divya", "divya.209@example.com", pod));

        weeklyOffRepository.saveAndFlush(weeklyOff(employee, DayOfWeek.SUNDAY,
                LocalDate.of(2024, 1, 1), null, true));

        assertThatThrownBy(() -> weeklyOffRepository.saveAndFlush(
                weeklyOff(employee, DayOfWeek.SUNDAY, LocalDate.of(2024, 1, 1), null, false)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void onlyApprovedLeaveBlocksAllocation() {
        Pod pod = podRepository.save(DomainFixtures.pod("Leave Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-210", "Priya", "priya.210@example.com", pod));
        LocalDate leaveDate = LocalDate.of(2024, 9, 15);

        LeaveRequest pending = new LeaveRequest();
        pending.setId(UUID.randomUUID());
        pending.setEmployee(employee);
        pending.setLeaveType(LeaveType.PLANNED_LEAVE);
        pending.setStatus(LeaveStatus.PENDING);
        pending.setStartDate(leaveDate);
        pending.setEndDate(leaveDate.plusDays(2));
        leaveRepository.save(pending);

        LeaveRequest approved = new LeaveRequest();
        approved.setId(UUID.randomUUID());
        approved.setEmployee(employee);
        approved.setLeaveType(LeaveType.COMP_OFF);
        approved.setStatus(LeaveStatus.APPROVED);
        approved.setStartDate(leaveDate);
        approved.setEndDate(leaveDate);
        leaveRepository.save(approved);

        assertThat(leaveRepository.findApprovedLeavesOnDate(
                employee.getId(), LeaveStatus.APPROVED, leaveDate))
                .extracting(LeaveRequest::getId)
                .containsExactly(approved.getId());
    }

    @Test
    void persistsBrandProcessOperatingRulesAndCoverage() {
        Brand brand = brandRepository.save(DomainFixtures.brand("Brand Rules"));
        OperationalProcess support = processRepository.save(
                DomainFixtures.process("Customer Support", "CS-R"));
        OperationalProcess retention = processRepository.save(
                DomainFixtures.process("Retention", "RET-R"));

        BrandProcessRule alwaysOn = new BrandProcessRule();
        alwaysOn.setId(UUID.randomUUID());
        alwaysOn.setBrand(brand);
        alwaysOn.setOperationalProcess(support);
        alwaysOn.setOperatingDays(EnumSet.allOf(DayOfWeek.class));
        alwaysOn.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        alwaysOn.setActive(Boolean.TRUE);
        alwaysOn.setDefaultMinimumStaff(1);
        alwaysOn.setEffectiveFrom(LocalDate.of(2024, 1, 1));

        BrandProcessRule weekdaysOnly = new BrandProcessRule();
        weekdaysOnly.setId(UUID.randomUUID());
        weekdaysOnly.setBrand(brand);
        weekdaysOnly.setOperationalProcess(retention);
        weekdaysOnly.setOperatingDays(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        weekdaysOnly.setHolidayPolicy(HolidayPolicy.HOLIDAYS_OFF);
        weekdaysOnly.setActive(Boolean.TRUE);
        weekdaysOnly.setDefaultMinimumStaff(2);
        weekdaysOnly.setEffectiveFrom(LocalDate.of(2024, 1, 1));

        ruleRepository.save(alwaysOn);
        ruleRepository.save(weekdaysOnly);

        BrandProcessRule supportRule = ruleRepository.findActiveRuleOnDate(
                brand.getId(), support.getId(), LocalDate.of(2024, 5, 1)).orElseThrow();
        assertThat(supportRule.getOperatingDays()).hasSize(7);
        assertThat(supportRule.getHolidayPolicy())
                .isEqualTo(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);

        BrandProcessRule retentionRule = ruleRepository.findActiveRuleOnDate(
                brand.getId(), retention.getId(), LocalDate.of(2024, 5, 1)).orElseThrow();
        assertThat(retentionRule.getHolidayPolicy()).isEqualTo(HolidayPolicy.HOLIDAYS_OFF);

        CoverageRequirement weekendCoverage = new CoverageRequirement();
        weekendCoverage.setId(UUID.randomUUID());
        weekendCoverage.setBrandProcessRule(alwaysOn);
        weekendCoverage.setDayOfWeek(DayOfWeek.SATURDAY);
        weekendCoverage.setMinimumStaff(3);
        weekendCoverage.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        coverageRepository.save(weekendCoverage);

        assertThat(coverageRepository.findByBrandProcessRuleIdAndDayOfWeek(
                alwaysOn.getId(), DayOfWeek.SATURDAY))
                .extracting(CoverageRequirement::getMinimumStaff)
                .containsExactly(3);
    }

    @Test
    void enforcesOneAvailabilityRecordPerEmployeePerDate() {
        Pod pod = podRepository.save(DomainFixtures.pod("Availability Pod"));
        Employee employee = employeeRepository.save(DomainFixtures.employee(
                "EMP-211", "Vikram", "vikram.211@example.com", pod));
        LocalDate date = LocalDate.of(2024, 10, 1);

        EmployeeAvailability availability = new EmployeeAvailability();
        availability.setId(UUID.randomUUID());
        availability.setEmployee(employee);
        availability.setDate(date);
        availability.setStatus(AvailabilityStatus.UNAVAILABLE);
        availability.setReason("Personal work");
        availabilityRepository.saveAndFlush(availability);

        assertThat(availabilityRepository.findByEmployeeIdAndDate(employee.getId(), date))
                .isPresent();

        EmployeeAvailability duplicate = new EmployeeAvailability();
        duplicate.setId(UUID.randomUUID());
        duplicate.setEmployee(employee);
        duplicate.setDate(date);
        duplicate.setStatus(AvailabilityStatus.AVAILABLE);
        assertThatThrownBy(() -> availabilityRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void auditsTimestampsAndVersions() {
        Pod pod = podRepository.save(DomainFixtures.pod("Audit Pod"));
        Employee employee = employeeRepository.saveAndFlush(DomainFixtures.employee(
                "EMP-212", "Isha", "isha.212@example.com", pod));

        assertThat(employee.getCreatedAt()).isNotNull();
        assertThat(employee.getUpdatedAt()).isNotNull();
        assertThat(employee.getVersion()).isZero();

        employee.setPhone("9876543210");
        Employee updated = employeeRepository.saveAndFlush(employee);

        assertThat(updated.getVersion()).isEqualTo(1);
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(updated.getCreatedAt());
    }

    @Test
    void persistsRegionSpecificPublicHolidays() {
        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Regional Holiday");
        holiday.setDate(LocalDate.of(2024, 11, 1));
        holiday.setRegion("KA");
        holidayRepository.save(holiday);

        assertThat(holidayRepository.findByRegionAndDateBetween(
                "KA", LocalDate.of(2024, 11, 1), LocalDate.of(2024, 11, 30)))
                .extracting(PublicHoliday::getId)
                .contains(holiday.getId());
        assertThat(holidayRepository.findByDate(LocalDate.of(2024, 11, 1))).hasSize(1);
    }

    @Test
    void persistsSingleAndMultiResourceBrandsThroughAssignments() {
        Pod pod = podRepository.save(DomainFixtures.pod("Resource Pod"));
        Brand singleResourceBrand = brandRepository.save(DomainFixtures.brand("Single Resource Brand"));
        Brand multiResourceBrand = brandRepository.save(DomainFixtures.brand("Multi Resource Brand"));
        OperationalProcess process = processRepository.save(DomainFixtures.process("NDR", "NDR-R"));

        Employee first = employeeRepository.save(DomainFixtures.employee(
                "EMP-213", "Rohan", "rohan.213@example.com", pod));
        Employee second = employeeRepository.save(DomainFixtures.employee(
                "EMP-214", "Sana", "sana.214@example.com", pod));

        assignmentRepository.save(assignment(first, singleResourceBrand, process,
                LocalDate.of(2024, 1, 1), null, 100, true, AssignmentStatus.ACTIVE));
        assignmentRepository.save(assignment(first, multiResourceBrand, process,
                LocalDate.of(2024, 1, 1), null, 50, true, AssignmentStatus.ACTIVE));
        assignmentRepository.save(assignment(second, multiResourceBrand, process,
                LocalDate.of(2024, 1, 1), null, 50, false, AssignmentStatus.ACTIVE));

        assertThat(assignmentRepository.findByBrandId(singleResourceBrand.getId())).hasSize(1);
        assertThat(assignmentRepository.findByBrandId(multiResourceBrand.getId())).hasSize(2);
    }
}
