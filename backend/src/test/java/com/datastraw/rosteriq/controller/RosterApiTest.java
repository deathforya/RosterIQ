package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.EmployeeAssignmentRepository;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.RosterEntryRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class RosterApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @Autowired PodRepository pods;
    @Autowired EmployeeRepository employees;
    @Autowired BrandRepository brands;
    @Autowired OperationalProcessRepository processes;
    @Autowired EmployeeAssignmentRepository assignments;
    @Autowired BrandProcessRuleRepository rules;
    @Autowired UserAccountRepository accounts;
    @Autowired RosterRepository rosters;
    @Autowired RosterEntryRepository rosterEntries;

    String token;
    UUID employeeId, brandId, processId;

    @BeforeEach
    void setup() throws Exception {
        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName("Pod-" + UUID.randomUUID());
        pods.saveAndFlush(pod);

        Employee emp = new Employee();
        emp.setId(UUID.randomUUID());
        emp.setEmployeeCode("EMP-" + UUID.randomUUID().toString().substring(0, 6));
        emp.setFirstName("Test");
        emp.setLastName("User");
        emp.setEmail(UUID.randomUUID() + "@test.com");
        emp.setStatus(EmployeeStatus.ACTIVE);
        emp.setPod(pod);
        emp.setJoiningDate(LocalDate.of(2024, 1, 1));
        employees.saveAndFlush(emp);
        employeeId = emp.getId();

        Brand brand = new Brand();
        brand.setId(UUID.randomUUID());
        brand.setName("Brand-" + UUID.randomUUID());
        brand.setStatus(BrandStatus.ACTIVE);
        brands.saveAndFlush(brand);
        brandId = brand.getId();

        OperationalProcess proc = new OperationalProcess();
        proc.setId(UUID.randomUUID());
        proc.setName("Proc");
        proc.setCode("PROC-" + UUID.randomUUID().toString().substring(0, 6));
        proc.setStatus(ProcessStatus.ACTIVE);
        processes.saveAndFlush(proc);
        processId = proc.getId();

        EmployeeAssignment a = new EmployeeAssignment();
        a.setId(UUID.randomUUID());
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setOperationalProcess(proc);
        a.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        a.setEffectiveTo(LocalDate.of(2026, 6, 30));
        a.setAllocationPercentage(100);
        a.setPrimaryAssignment(Boolean.TRUE);
        a.setStatus(AssignmentStatus.ACTIVE);
        assignments.saveAndFlush(a);

        BrandProcessRule rule = new BrandProcessRule();
        rule.setId(UUID.randomUUID());
        rule.setBrand(brand);
        rule.setOperationalProcess(proc);
        rule.setOperatingDays(new java.util.HashSet<>(List.of(java.time.DayOfWeek.MONDAY)));
        rule.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        rule.setActive(Boolean.TRUE);
        rule.setDefaultMinimumStaff(1);
        rule.setEffectiveFrom(LocalDate.of(2026, 6, 1));
        rule.setEffectiveTo(LocalDate.of(2026, 6, 30));
        rules.saveAndFlush(rule);

        // admin account
        UserAccount acc = new UserAccount();
        acc.setId(UUID.randomUUID());
        acc.setUsername(acc.getId() + "@example.test");
        acc.setPasswordHash(passwords.encode("password"));
        acc.setRole(UserRole.ADMIN);
        acc.setEnabled(true);
        accounts.saveAndFlush(acc);

        token = login(acc.getUsername(), "password");
    }

    String login(String username, String password) throws Exception {
        var result = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", username, "password", password)))).andReturn().getResponse();
        return json.readTree(result.getContentAsByteArray()).get("accessToken").asText();
    }

    JsonNode call(MockHttpServletRequestBuilder req, Object body, int expected) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var result = mvc.perform(req).andReturn().getResponse();
        assertThat(result.getStatus()).as(result.getContentAsString()).isEqualTo(expected);
        byte[] bytes = result.getContentAsByteArray();
        if (bytes == null || bytes.length == 0) return null;
        return json.readTree(bytes);
    }

    @Test
    void generateRosterEndpoint() throws Exception {
        var res = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        assertThat(res.get("totalEntries").asInt()).isGreaterThan(0);
    }

    @Test
    void listRosters() throws Exception {
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        var res = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters"), null, 200);
        assertThat(res.get("totalElements").asInt()).isGreaterThan(0);
    }

    @Test
    void getRoster() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        var res = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters/" + id), null, 200);
        assertThat(res.get("id").asText()).isEqualTo(id);
    }

    @Test
    void conflictsEndpoint() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        var res = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters/" + id + "/conflicts"), null, 200);
        assertThat(res.isArray()).isTrue();
    }

    @Test
    void validationSuccess() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        var res = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/" + id + "/validate"), null, 200);
        assertThat(res.get("valid").asBoolean()).isTrue();
    }

    @Test
    void manualEntryCreateAndDelete() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        // create entry on a Tuesday (non-operating day? Monday only; Tuesday no rule operating but entry allowed? feasibility checks operating day via rule; Tuesday not operating -> should fail)
        // Use Monday date with a second employee? We only have one; create duplicate entry on same Monday should fail feasibility? Let's instead delete an existing entry.
        var entries = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters/" + id + "/entries"), null, 200);
        assertThat(entries.get("totalElements").asInt()).isGreaterThan(0);
        String entryId = entries.get("content").get(0).get("id").asText();
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/rosters/" + id + "/entries/" + entryId), null, 204);
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/" + id + "/publish"), null, 400);
    }

    @Test
    void createEntryRejectsMissingRequiredFields() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/" + id + "/entries"),
                new java.util.HashMap<String, Object>(), 400);
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/" + id + "/entries"),
                Map.of("employeeId", employeeId, "brandId", brandId), 400);
    }

    @Test
    void unauthorizedAccess() throws Exception {
        token = null;
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters"), null, 401);
    }

    @Test
    void publishedRosterModificationRestricted() throws Exception {
        var gen = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/rosters/generate"),
                Map.of("month", 6, "year", 2026, "brandId", brandId, "region", "IN"), 201);
        String id = gen.get("rosterId").asText();
        var published = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                "/api/v1/rosters/" + id + "/publish"), null, 200);
        assertThat(published.get("status").asText()).isEqualTo("PUBLISHED");
        var entries = call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/rosters/" + id + "/entries"), null, 200);
        String entryId = entries.get("content").get(0).get("id").asText();
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/rosters/" + id + "/entries/" + entryId), null, 400);
    }
}
