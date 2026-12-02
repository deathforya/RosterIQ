package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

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
import com.datastraw.rosteriq.repository.RosterIssueRepository;
import com.datastraw.rosteriq.repository.RosterRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class PodLeadRosterAccessTest {

    private static final int MONTH = 8;
    private static final int YEAR = 2027;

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
    @Autowired RosterIssueRepository rosterIssues;

    String adminToken;
    String leadToken;
    UUID podAId;
    UUID podBId;
    UUID brandAId;
    UUID brandBId;
    UUID processId;
    String companyRosterId;
    String podARosterId;
    String podBRosterId;

    @BeforeEach
    void setup() throws Exception {
        rosterIssues.deleteAll();
        rosterEntries.deleteAll();
        rosters.deleteAll();

        Pod podA = pod("A");
        Pod podB = pod("B");
        podAId = podA.getId();
        podBId = podB.getId();

        Employee leadA = employee("leadA", podA);
        Employee memberA = employee("memberA", podA);
        Employee leadB = employee("leadB", podB);
        employees.saveAndFlush(leadA);
        employees.saveAndFlush(memberA);
        employees.saveAndFlush(leadB);

        podA.setLead(leadA);
        podB.setLead(leadB);
        pods.saveAndFlush(podA);
        pods.saveAndFlush(podB);

        Brand brandA = brand();
        Brand brandB = brand();
        brandAId = brandA.getId();
        brandBId = brandB.getId();

        OperationalProcess proc = process();
        processId = proc.getId();

        assign(leadA, brandA, proc);
        assign(memberA, brandA, proc);
        assign(leadB, brandB, proc);

        rule(brandA, proc);
        rule(brandB, proc);

        adminToken = login(UserRole.ADMIN, null);
        leadToken = login(UserRole.POD_LEAD, leadA.getId());

        // company scope first (blocked if any roster exists for the period)
        companyRosterId = generate(adminToken, null, null);
        podARosterId = generate(adminToken, brandAId, podAId);
        podBRosterId = generate(adminToken, brandBId, podBId);
    }

    private Pod pod(String suffix) {
        Pod p = new Pod();
        p.setId(UUID.randomUUID());
        p.setName("Pod-" + suffix + "-" + UUID.randomUUID());
        return pods.saveAndFlush(p);
    }

    private Employee employee(String code, Pod pod) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode("EMP-" + code + "-" + UUID.randomUUID().toString().substring(0, 6));
        e.setFirstName("Lead");
        e.setLastName(code);
        e.setEmail(code + "-" + UUID.randomUUID() + "@podlead.test");
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setPod(pod);
        e.setJoiningDate(LocalDate.of(2024, 1, 1));
        return e;
    }

    private Brand brand() {
        Brand b = new Brand();
        b.setId(UUID.randomUUID());
        b.setName("Brand-" + UUID.randomUUID());
        b.setStatus(BrandStatus.ACTIVE);
        return brands.saveAndFlush(b);
    }

    private OperationalProcess process() {
        OperationalProcess p = new OperationalProcess();
        p.setId(UUID.randomUUID());
        p.setName("Proc");
        p.setCode("PROC-" + UUID.randomUUID().toString().substring(0, 6));
        p.setStatus(ProcessStatus.ACTIVE);
        return processes.saveAndFlush(p);
    }

    private void assign(Employee emp, Brand brand, OperationalProcess proc) {
        EmployeeAssignment a = new EmployeeAssignment();
        a.setId(UUID.randomUUID());
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setOperationalProcess(proc);
        a.setEffectiveFrom(LocalDate.of(YEAR, MONTH, 1));
        a.setEffectiveTo(LocalDate.of(YEAR, MONTH, 31));
        a.setAllocationPercentage(100);
        a.setPrimaryAssignment(Boolean.TRUE);
        a.setStatus(AssignmentStatus.ACTIVE);
        assignments.saveAndFlush(a);
    }

    private void rule(Brand brand, OperationalProcess proc) {
        BrandProcessRule r = new BrandProcessRule();
        r.setId(UUID.randomUUID());
        r.setBrand(brand);
        r.setOperationalProcess(proc);
        r.setOperatingDays(new java.util.HashSet<>(List.of(java.time.DayOfWeek.MONDAY)));
        r.setHolidayPolicy(HolidayPolicy.WORK_ON_PUBLIC_HOLIDAYS);
        r.setActive(Boolean.TRUE);
        r.setDefaultMinimumStaff(1);
        r.setEffectiveFrom(LocalDate.of(YEAR, MONTH, 1));
        r.setEffectiveTo(LocalDate.of(YEAR, MONTH, 31));
        rules.saveAndFlush(r);
    }

    private String login(UserRole role, UUID employeeId) throws Exception {
        UserAccount account = new UserAccount();
        account.setId(UUID.randomUUID());
        account.setUsername(account.getId() + "@podlead.test");
        account.setPasswordHash(passwords.encode("password"));
        account.setRole(role);
        account.setEnabled(true);
        if (employeeId != null) {
            account.setEmployee(employees.getReferenceById(employeeId));
        }
        accounts.saveAndFlush(account);
        var result = mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of(
                        "username", account.getUsername(), "password", "password"))))
                .andReturn().getResponse();
        return json.readTree(result.getContentAsByteArray()).get("accessToken").asText();
    }

    private String generate(String token, UUID brandId, UUID podId) throws Exception {
        var body = new java.util.HashMap<String, Object>();
        body.put("month", MONTH);
        body.put("year", YEAR);
        body.put("region", "IN");
        if (brandId != null) {
            body.put("brandId", brandId);
        }
        if (podId != null) {
            body.put("podId", podId);
        }
        var res = callWithToken(token, post("/api/v1/rosters/generate"), body, 201);
        return res.get("rosterId").asText();
    }

    private JsonNode callWithToken(String token, MockHttpServletRequestBuilder req, Object body, int expected)
            throws Exception {
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        var result = mvc.perform(req).andReturn().getResponse();
        assertThat(result.getStatus()).as(result.getContentAsString()).isEqualTo(expected);
        byte[] bytes = result.getContentAsByteArray();
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        return json.readTree(bytes);
    }

    @Test
    void podLeadSeesOnlyOwnPodRostersInList() throws Exception {
        JsonNode all = callWithToken(leadToken, get("/api/v1/rosters"), null, 200);
        assertThat(all.get("totalElements").asInt()).isEqualTo(1);
        JsonNode content = all.get("content");
        assertThat(content).hasSize(1);
        assertThat(content.get(0).get("id").asText()).isEqualTo(podARosterId);
        assertThat(content.get(0).get("podId").asText()).isEqualTo(podAId.toString());
    }

    @Test
    void adminSeesAllScopes() throws Exception {
        JsonNode all = callWithToken(adminToken, get("/api/v1/rosters"), null, 200);
        assertThat(all.get("totalElements").asInt()).isEqualTo(3);
    }

    @Test
    void podLeadExplicitOtherPodFilterIsEmpty() throws Exception {
        JsonNode filtered = callWithToken(leadToken,
                get("/api/v1/rosters").param("podId", podBId.toString()), null, 200);
        assertThat(filtered.get("totalElements").asInt()).isZero();
    }

    @Test
    void podLeadReadsOwnRosterAndEntries() throws Exception {
        JsonNode roster = callWithToken(leadToken, get("/api/v1/rosters/" + podARosterId), null, 200);
        assertThat(roster.get("id").asText()).isEqualTo(podARosterId);
        JsonNode entries = callWithToken(leadToken,
                get("/api/v1/rosters/" + podARosterId + "/entries"), null, 200);
        assertThat(entries.get("totalElements").asInt()).isGreaterThan(0);
        JsonNode conflicts = callWithToken(leadToken,
                get("/api/v1/rosters/" + podARosterId + "/conflicts"), null, 200);
        assertThat(conflicts.isArray()).isTrue();
    }

    @Test
    void podLeadCannotReadCompanyRoster() throws Exception {
        callWithToken(leadToken, get("/api/v1/rosters/" + companyRosterId), null, 403);
        callWithToken(leadToken, get("/api/v1/rosters/" + companyRosterId + "/entries"), null, 403);
        callWithToken(leadToken, get("/api/v1/rosters/" + companyRosterId + "/conflicts"), null, 403);
    }

    @Test
    void podLeadCannotReadOtherPodRoster() throws Exception {
        callWithToken(leadToken, get("/api/v1/rosters/" + podBRosterId), null, 403);
        callWithToken(leadToken, get("/api/v1/rosters/" + podBRosterId + "/entries"), null, 403);
        callWithToken(leadToken, get("/api/v1/rosters/" + podBRosterId + "/conflicts"), null, 403);
    }

    @Test
    void podLeadCannotMutateRosters() throws Exception {
        callWithToken(leadToken, post("/api/v1/rosters/" + podARosterId + "/validate"), null, 403);
        callWithToken(leadToken, post("/api/v1/rosters"), Map.of(
                "month", MONTH, "year", YEAR, "brandId", brandAId, "podId", podAId, "region", "IN"), 403);
        callWithToken(leadToken, post("/api/v1/rosters/" + podARosterId + "/entries"), Map.of(
                "employeeId", UUID.randomUUID(), "brandId", brandAId,
                "processId", processId, "scheduledDate", "2027-08-02"), 403);
    }

    @Test
    void podLeadCannotDeleteEntries() throws Exception {
        JsonNode entries = callWithToken(leadToken,
                get("/api/v1/rosters/" + podARosterId + "/entries"), null, 200);
        String entryId = entries.get("content").get(0).get("id").asText();
        callWithToken(leadToken,
                delete("/api/v1/rosters/" + podARosterId + "/entries/" + entryId), null, 403);
    }

    @Test
    void podLeadCannotUpdateEntries() throws Exception {
        JsonNode entries = callWithToken(leadToken,
                get("/api/v1/rosters/" + podARosterId + "/entries"), null, 200);
        String entryId = entries.get("content").get(0).get("id").asText();
        callWithToken(leadToken,
                put("/api/v1/rosters/" + podARosterId + "/entries/" + entryId), Map.of(
                        "employeeId", UUID.randomUUID(), "brandId", brandAId,
                        "scheduledDate", "2027-08-09"), 403);
    }

    @Test
    void podLeadCannotGenerateRosters() throws Exception {
        callWithToken(leadToken, post("/api/v1/rosters/generate"), Map.of(
                "month", 9, "year", YEAR, "region", "IN"), 403);
    }

    @Test
    void unauthenticatedRosterAccessRejected() throws Exception {
        callWithToken(null, get("/api/v1/rosters"), null, 401);
        callWithToken(null, get("/api/v1/rosters/" + podARosterId), null, 401);
    }
}
