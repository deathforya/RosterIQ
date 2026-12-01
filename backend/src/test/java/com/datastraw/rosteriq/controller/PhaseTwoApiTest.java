package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.datastraw.rosteriq.entity.*;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.*;
import com.fasterxml.jackson.databind.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class PhaseTwoApiTest {
    static final String API = "/api/v1/";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserAccountRepository accounts;
    @Autowired EmployeeRepository employees;
    @Autowired PasswordEncoder passwords;
    String token;
    String prefix = UUID.randomUUID().toString().substring(0, 8);

    @BeforeEach
    void authenticate() throws Exception {
        token = login(UserRole.ADMIN, null);
    }

    JsonNode call(MockHttpServletRequestBuilder request, Object body, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var result = mvc.perform(request).andReturn().getResponse();
        assertThat(result.getStatus()).as("HTTP response: %s", result.getContentAsString()).isEqualTo(expected);
        return json.readTree(result.getContentAsByteArray());
    }

    String login(UserRole role, String employeeId) throws Exception {
        var account = new UserAccount();
        account.setId(UUID.randomUUID());
        account.setUsername(account.getId() + "@example.test");
        String password = UUID.randomUUID().toString();
        account.setPasswordHash(passwords.encode(password));
        account.setRole(role);
        account.setEnabled(true);
        if (employeeId != null) account.setEmployee(employees.getReferenceById(UUID.fromString(employeeId)));
        accounts.saveAndFlush(account);
        return call(post(API + "auth/login"), Map.of("username", account.getUsername(), "password", password), 200)
                .get("accessToken").asText();
    }

    String create(String path, Object body) throws Exception {
        return call(post(API + path), body, 201).get("id").asText();
    }

    String pod(String name) throws Exception {
        return create("pods", Map.of("name", prefix + name));
    }

    Map<String, Object> person(String name, String pod) {
        return new HashMap<>(Map.of("employeeCode", prefix + name, "email", prefix + name + "@example.test",
                "firstName", name, "lastName", "Test", "joiningDate", "2024-01-01", "podId", pod, "status", "ACTIVE"));
    }

    @Test
    void masterRecordsAndLeadAssignment() throws Exception {
        String pod = pod("East");
        var person = person("Alex", pod);
        String employee = create("employees", person);
        call(post(API + "employees"), person, 409);
        person.put("firstName", "Robin");
        assertThat(call(put(API + "employees/" + employee), person, 200).get("firstName").asText()).isEqualTo("Robin");
        call(patch(API + "pods/" + pod + "/lead"), Map.of("leadEmployeeId", employee), 200);
        assertThat(call(get(API + "pods/" + pod), null, 200).get("leadName").asText()).isEqualTo("Robin Test");
        call(patch(API + "pods/" + pod("West") + "/lead"), Map.of("leadEmployeeId", employee), 400);
        call(patch(API + "employees/" + employee + "/status"), Map.of("status", "INACTIVE"), 200);
        assertThat(call(get(API + "employees").param("search", prefix).param("status", "INACTIVE"), null, 200)
                .get("totalElements").asInt()).isOne();
        for (String path : List.of("brands", "processes")) {
            var body = new HashMap<>(Map.of("name", prefix + path, "status", "ACTIVE"));
            if (path.equals("processes")) body.put("code", prefix);
            String id = create(path, body);
            call(post(API + path), body, 409);
            body.put("description", "Updated");
            call(put(API + path + "/" + id), body, 200);
            call(patch(API + path + "/" + id + "/status"), Map.of("status", "INACTIVE"), 200);
            assertThat(call(get(API + path + "/" + id), null, 200).get("status").asText()).isEqualTo("INACTIVE");
            call(get(API + path).param("search", prefix), null, 200);
        }
    }

    @Test
    void assignmentsAndDaySpecificCoverage() throws Exception {
        String pod = pod("team");
        String first = create("employees", person("First", pod));
        String second = create("employees", person("Second", pod));
        String brand = create("brands", Map.of("name", prefix, "status", "ACTIVE"));
        String process = create("processes", Map.of("code", prefix, "name", "Support", "status", "ACTIVE"));
        var assignment = new HashMap<String,Object>(Map.of("employeeId", first, "brandId", brand,
                "operationalProcessId", process, "effectiveFrom", "2024-01-01", "primaryAssignment", true,
                "allocationPercentage", 50, "status", "ACTIVE"));
        String firstAssignment = create("assignments", assignment);
        call(post(API + "assignments"), assignment, 409);
        assignment.put("employeeId", second);
        create("assignments", assignment);
        assertThat(call(get(API + "assignments/brand/" + brand), null, 200).get("totalElements").asInt()).isEqualTo(2);
        assignment.put("brandId", create("brands", Map.of("name", prefix + "2", "status", "ACTIVE")));
        create("assignments", assignment);
        assignment.put("allocationPercentage", 101);
        call(post(API + "assignments"), assignment, 400);
        call(patch(API + "assignments/" + firstAssignment + "/end"), Map.of("effectiveTo", "2025-01-01"), 200);
        assignment.put("allocationPercentage", 25);
        assignment.put("effectiveFrom", java.time.LocalDate.now().plusDays(10).toString());
        String pending = create("assignments", new HashMap<>(Map.of(
                "employeeId", first, "brandId", brand, "operationalProcessId", process, "effectiveFrom", "2025-01-02",
                "primaryAssignment", true, "allocationPercentage", 25, "status", "ACTIVE")));
        assignment.put("employeeId", first);
        assignment.put("brandId", brand);
        var successor = call(put(API + "assignments/" + pending), assignment, 200);
        assertThat(successor.get("id").asText()).isNotEqualTo(pending);
        assertThat(call(get(API + "assignments/" + pending), null, 200).get("effectiveTo").asText())
                .isEqualTo(java.time.LocalDate.now().plusDays(9).toString());

        String rule = create("brand-process-rules", Map.of("brandId", brand, "operationalProcessId", process,
                "operatingDays", List.of("SUNDAY"), "holidayPolicy", "HOLIDAYS_OFF", "active", true,
                "defaultMinimumStaff", 1, "effectiveFrom", "2024-01-01"));
        String override = create("coverage-requirements", Map.of("brandProcessRuleId", rule, "dayOfWeek", "SUNDAY",
                "minimumStaff", 2, "effectiveFrom", "2024-01-01"));
        call(get(API + "brand-process-rules/brand/" + brand), null, 200);
        assertThat(call(get(API + "coverage-requirements/rule/" + rule), null, 200)
                .at("/content/0/minimumStaff").asInt()).isEqualTo(2);
        call(delete(API + "coverage-requirements/" + override), null, 204);
    }

    @Test
    void weeklyOffsAvailabilityAndHolidays() throws Exception {
        String employee = create("employees", person("Ana", pod("team")));
        var weekly = new HashMap<String,Object>(Map.of("employeeId", employee, "dayOfWeek", "MONDAY",
                "effectiveFrom", "2024-01-01", "effectiveTo", "2024-06-01", "active", true));
        create("weekly-offs", weekly);
        weekly.put("effectiveFrom", "2024-06-01");
        call(post(API + "weekly-offs"), weekly, 409);
        weekly.remove("effectiveTo");
        weekly.put("effectiveFrom", "2024-06-02");
        create("weekly-offs", weekly);
        var available = new HashMap<>(Map.of("employeeId", employee, "date", "2024-03-01", "status", "AVAILABLE"));
        String id = create("availability", available);
        call(post(API + "availability"), available, 409);
        available.put("status", "UNAVAILABLE");
        call(put(API + "availability/" + id), available, 200);
        assertThat(call(get(API + "availability/employee/" + employee + "/date/2024-03-01"), null, 200)
                .get("status").asText()).isEqualTo("UNAVAILABLE");
        var holiday = Map.of("date", "2024-03-01", "name", "Holiday", "region", prefix);
        String holidayId = create("holidays", holiday);
        call(post(API + "holidays"), holiday, 409);
        assertThat(call(get(API + "holidays/range").param("fromDate", "2024-03-01").param("toDate", "2024-03-01")
                .param("region", prefix), null, 200).get("totalElements").asInt()).isOne();
        call(delete(API + "holidays/" + holidayId), null, 204);
    }

    @Test
    void leaveReviewEnforcesScopeAndApprovedOverlap() throws Exception {
        String pod = pod("team");
        String lead = create("employees", person("Lead", pod));
        String member = create("employees", person("Member", pod));
        String outsider = create("employees", person("Other", pod("other")));
        String outsideLeave = create("leaves", Map.of("employeeId", outsider, "leaveType", "PLANNED_LEAVE",
                "startDate", "2024-03-01", "endDate", "2024-03-02"));
        call(patch(API + "pods/" + pod + "/lead"), Map.of("leadEmployeeId", lead), 200);
        token = login(UserRole.POD_LEAD, lead);
        call(get(API + "employees/" + member), null, 200);
        call(get(API + "employees/" + outsider), null, 403);
        call(patch(API + "leaves/" + outsideLeave + "/approve"), null, 403);
        var leave = new HashMap<>(Map.of("employeeId", member, "leaveType", "SICK_LEAVE",
                "startDate", "2024-03-01", "endDate", "2024-03-02"));
        String first = create("leaves", leave);
        String next = create("leaves", leave);
        assertThat(call(patch(API + "leaves/" + first + "/approve"), null, 200).get("reviewedBy").asText()).isEqualTo(lead);
        call(patch(API + "leaves/" + next + "/approve"), null, 409);
        call(patch(API + "leaves/" + next + "/reject"), null, 200);
        call(patch(API + "leaves/" + next + "/approve"), null, 400);
        call(patch(API + "leaves/" + first + "/cancel"), null, 200);
        leave.put("employeeId", outsider);
        call(post(API + "leaves"), leave, 403);
        call(get(API + "leaves/employee/" + outsider), null, 403);
        call(post(API + "pods"), Map.of("name", "Forbidden"), 403);
    }

    @Test
    void publishedApiContainsTypedSchemasAndBearerSecurity() throws Exception {
        token = null;
        var spec = call(get("/v3/api-docs"), null, 200);
        assertThat(spec.at("/components/securitySchemes/bearer/scheme").asText()).isEqualTo("bearer");
        var employee = spec.at("/paths/~1api~1v1~1employees/post/requestBody/content/application~1json/schema/$ref");
        var brand = spec.at("/paths/~1api~1v1~1brands/post/requestBody/content/application~1json/schema/$ref");
        assertThat(employee.asText()).contains("Employee").isNotEqualTo(brand.asText());
        assertThat(spec.at("/paths/~1api~1v1~1employees/post/responses/400").isObject()).isTrue();
        call(get("/swagger-ui.html"), null, 302);
    }

    @Test
    void loginAuthorizationAndErrorEnvelope() throws Exception {
        assertThat(call(get(API + "auth/me"), null, 200).get("role").asText()).isEqualTo("ADMIN");
        assertThat(call(post(API + "employees"), Map.of(), 400).at("/validationErrors/email").isTextual()).isTrue();
        call(get(API + "brands/" + UUID.randomUUID()), null, 404);
        call(get(API + "v3"), null, 404);
        token = null;
        call(get(API + "employees"), null, 401);
        call(post(API + "auth/login"), Map.of("username", "unknown@example.test", "password", prefix), 401);
        token = "invalid";
        call(get(API + "auth/me"), null, 401);
    }
}
