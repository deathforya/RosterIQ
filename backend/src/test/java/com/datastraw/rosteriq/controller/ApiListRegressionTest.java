package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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
import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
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
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.datastraw.rosteriq.support.SqlCaptureInspector;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rosteriq-list-regression;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.datastraw.rosteriq.support.SqlCaptureInspector"
})
@AutoConfigureMockMvc
class ApiListRegressionTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private UserAccountRepository accounts;
    @Autowired
    private PodRepository pods;
    @Autowired
    private EmployeeRepository employees;
    @Autowired
    private BrandRepository brands;
    @Autowired
    private OperationalProcessRepository processes;
    @Autowired
    private BrandProcessRuleRepository rules;
    @Autowired
    private CoverageRequirementRepository coverage;
    @Autowired
    private EmployeeAssignmentRepository assignments;
    @Autowired
    private EmployeeWeeklyOffRepository weeklyOffs;
    @Autowired
    private EmployeeAvailabilityRepository availabilities;
    @Autowired
    private LeaveRequestRepository leaves;
    @Autowired
    private PublicHolidayRepository holidays;
    @Autowired
    private RosterRepository rosters;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        String prefix = UUID.randomUUID().toString().substring(0, 8);

        UserAccount admin = new UserAccount();
        admin.setId(UUID.randomUUID());
        admin.setUsername(prefix + "-admin@example.test");
        admin.setPasswordHash(passwords.encode("Password123!"));
        admin.setRole(UserRole.ADMIN);
        admin.setEnabled(true);
        accounts.saveAndFlush(admin);
        token = login(admin.getUsername());

        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName("Pod " + prefix);
        pods.saveAndFlush(pod);

        Employee employee = new Employee();
        employee.setId(UUID.randomUUID());
        employee.setEmployeeCode("EMP-" + prefix);
        employee.setFirstName("First" + prefix);
        employee.setLastName("Last" + prefix);
        employee.setEmail(prefix + "@example.test");
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setPod(pod);
        employee.setJoiningDate(LocalDate.of(2024, 1, 1));
        employees.saveAndFlush(employee);

        Brand brand = new Brand();
        brand.setId(UUID.randomUUID());
        brand.setName("Brand " + prefix);
        brand.setStatus(BrandStatus.ACTIVE);
        brands.saveAndFlush(brand);

        OperationalProcess process = new OperationalProcess();
        process.setId(UUID.randomUUID());
        process.setName("Process " + prefix);
        process.setCode("PROC-" + prefix);
        process.setStatus(ProcessStatus.ACTIVE);
        processes.saveAndFlush(process);

        BrandProcessRule rule = new BrandProcessRule();
        rule.setId(UUID.randomUUID());
        rule.setBrand(brand);
        rule.setOperationalProcess(process);
        rule.setOperatingDays(Set.of(DayOfWeek.MONDAY));
        rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule.setActive(true);
        rule.setDefaultMinimumStaff(1);
        rule.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        rules.saveAndFlush(rule);

        CoverageRequirement requirement = new CoverageRequirement();
        requirement.setId(UUID.randomUUID());
        requirement.setBrandProcessRule(rule);
        requirement.setDayOfWeek(DayOfWeek.MONDAY);
        requirement.setMinimumStaff(1);
        requirement.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        coverage.saveAndFlush(requirement);

        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setEmployee(employee);
        assignment.setBrand(brand);
        assignment.setOperationalProcess(process);
        assignment.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        assignment.setAllocationPercentage(100);
        assignment.setPrimaryAssignment(true);
        assignment.setStatus(AssignmentStatus.ACTIVE);
        assignments.saveAndFlush(assignment);

        EmployeeWeeklyOff weeklyOff = new EmployeeWeeklyOff();
        weeklyOff.setId(UUID.randomUUID());
        weeklyOff.setEmployee(employee);
        weeklyOff.setDayOfWeek(DayOfWeek.SUNDAY);
        weeklyOff.setEffectiveFrom(LocalDate.of(2024, 1, 1));
        weeklyOff.setActive(true);
        weeklyOffs.saveAndFlush(weeklyOff);

        EmployeeAvailability availability = new EmployeeAvailability();
        availability.setId(UUID.randomUUID());
        availability.setEmployee(employee);
        availability.setDate(LocalDate.of(2024, 3, 1));
        availability.setStatus(AvailabilityStatus.AVAILABLE);
        availabilities.saveAndFlush(availability);

        LeaveRequest leave = new LeaveRequest();
        leave.setId(UUID.randomUUID());
        leave.setEmployee(employee);
        leave.setLeaveType(LeaveType.PLANNED_LEAVE);
        leave.setStartDate(LocalDate.of(2024, 3, 2));
        leave.setEndDate(LocalDate.of(2024, 3, 3));
        leave.setStatus(LeaveStatus.PENDING);
        leaves.saveAndFlush(leave);

        LocalDate holidayDate = LocalDate.of(2024, 1, 1)
                .plusDays(Math.abs(UUID.randomUUID().hashCode()) % 1000L);

        PublicHoliday holiday = new PublicHoliday();
        holiday.setId(UUID.randomUUID());
        holiday.setName("Holiday " + prefix);
        holiday.setDate(holidayDate);
        holiday.setRegion("IN");
        holidays.saveAndFlush(holiday);

        Roster roster = new Roster();
        roster.setId(UUID.randomUUID());
        roster.setMonth(6);
        roster.setYear(2026);
        roster.setBrand(brand);
        roster.setPod(pod);
        roster.setStatus(RosterStatus.DRAFT);
        roster.setGeneratedAt(LocalDateTime.now());
        rosters.saveAndFlush(roster);
    }

    @Test
    void allListEndpointsReturnSuccessWithOptionalFilters() throws Exception {
        List<String> endpoints = List.of(
                "/api/v1/employees",
                "/api/v1/brands",
                "/api/v1/processes",
                "/api/v1/pods",
                "/api/v1/leaves",
                "/api/v1/holidays",
                "/api/v1/brand-process-rules",
                "/api/v1/coverage-requirements",
                "/api/v1/assignments",
                "/api/v1/rosters");

        SqlCaptureInspector.STATEMENTS.clear();
        for (String endpoint : endpoints) {
            JsonNode response = call(get(endpoint).param("size", "10"));
            assertThat(response.path("content").isArray()).as(endpoint).isTrue();
        }

        assertThat(SqlCaptureInspector.STATEMENTS).isNotEmpty();
        assertThat(SqlCaptureInspector.STATEMENTS).noneMatch(sql -> sql.matches("(?i).*\\?\\s+is\\s+null.*"));
        assertThat(SqlCaptureInspector.STATEMENTS).noneMatch(sql -> sql.matches("(?i).*lower\\s*\\(\\s*\\?\\s*\\).*"));
    }

    @Test
    void optionalSearchAndFilterParametersAreSafe() throws Exception {
        call(get("/api/v1/brands").param("search", "  ").param("status", "ACTIVE"));
        call(get("/api/v1/processes").param("search", "  ").param("status", "ACTIVE"));
        call(get("/api/v1/pods").param("search", "  "));
        call(get("/api/v1/leaves").param("status", "PENDING"));
        call(get("/api/v1/holidays").param("region", "IN"));
        call(get("/api/v1/brand-process-rules").param("active", "true"));
        call(get("/api/v1/assignments").param("status", "ACTIVE"));
        call(get("/api/v1/rosters").param("year", "2026").param("month", "6"));
    }

    private String login(String username) throws Exception {
        JsonNode response = json.readTree(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", username, "password", "Password123!"))))
                .andReturn().getResponse().getContentAsByteArray());
        return response.path("accessToken").asText();
    }

    private JsonNode call(MockHttpServletRequestBuilder request) throws Exception {
        var response = mvc.perform(request.header("Authorization", "Bearer " + token)).andReturn().getResponse();
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return json.readTree(response.getContentAsByteArray());
    }
}
