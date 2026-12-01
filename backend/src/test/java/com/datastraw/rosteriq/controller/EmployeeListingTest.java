package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDate;
import java.util.ArrayList;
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

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.datastraw.rosteriq.support.SqlCaptureInspector;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rosteriq-employee-listing;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.datastraw.rosteriq.support.SqlCaptureInspector"
})
@AutoConfigureMockMvc
class EmployeeListingTest {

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

    private String prefix;
    private String accessToken;
    private UUID podAId;
    private UUID podBId;
    private UUID aliceId;
    private UUID bobId;
    private UUID inactiveAliceId;
    private UUID davidId;

    @BeforeEach
    void setUp() throws Exception {
        prefix = UUID.randomUUID().toString().substring(0, 8);

        UserAccount admin = new UserAccount();
        admin.setId(UUID.randomUUID());
        admin.setUsername(prefix + "-admin@example.test");
        admin.setPasswordHash(passwords.encode("Password123!"));
        admin.setRole(UserRole.ADMIN);
        admin.setEnabled(true);
        accounts.saveAndFlush(admin);
        accessToken = login(admin.getUsername(), "Password123!");

        Pod podA = pod("Pod A " + prefix);
        Pod podB = pod("Pod B " + prefix);
        podAId = podA.getId();
        podBId = podB.getId();

        aliceId = employee("EMP-" + prefix + "-A1", "Alice" + prefix, "Smith" + prefix, podA, EmployeeStatus.ACTIVE).getId();
        bobId = employee("EMP-" + prefix + "-B2", "Bob" + prefix, "Jones" + prefix, podB, EmployeeStatus.ACTIVE).getId();
        inactiveAliceId = employee("EMP-" + prefix + "-C3", "Nora" + prefix, "Carol" + prefix, podA, EmployeeStatus.INACTIVE).getId();
        davidId = employee("EMP-" + prefix + "-D4", "David" + prefix, "Brown" + prefix, podB, EmployeeStatus.ACTIVE).getId();
    }

    @Test
    void noFiltersAndNullSearchReturnPagedResults() throws Exception {
        JsonNode response = list(Map.of("size", "1"));

        assertThat(response.path("totalElements").asLong()).isGreaterThanOrEqualTo(4);
        assertThat(response.path("content").size()).isEqualTo(1);
    }

    @Test
    void searchMatchesFirstNameLastNameAndEmployeeCodeCaseInsensitively() throws Exception {
        assertThat(ids(list(Map.of("search", ("alice" + prefix).toUpperCase(), "size", "100")))).containsExactly(aliceId);
        assertThat(ids(list(Map.of("search", ("smith" + prefix).toUpperCase(), "size", "100")))).containsExactly(aliceId);
        assertThat(ids(list(Map.of("search", ("emp-" + prefix + "-a1").toUpperCase(), "size", "100")))).containsExactly(aliceId);
    }

    @Test
    void statusFilterOnlyReturnsMatchingEmployees() throws Exception {
        List<UUID> ids = ids(list(Map.of("status", "INACTIVE", "size", "100")));

        assertThat(ids).contains(inactiveAliceId).doesNotContain(aliceId, bobId, davidId);
    }

    @Test
    void podFilterOnlyReturnsEmployeesInThatPod() throws Exception {
        List<UUID> ids = ids(list(Map.of("podId", podAId.toString(), "size", "100")));

        assertThat(ids).contains(aliceId, inactiveAliceId).doesNotContain(bobId, davidId);
        assertThat(list(Map.of("podId", podAId.toString(), "size", "100"))
                .path("content").get(0).path("podName").asText()).contains("Pod A");
    }

    @Test
    void generatedSqlDoesNotUseNullableLowerParameters() throws Exception {
        SqlCaptureInspector.STATEMENTS.clear();

        list(Map.of("size", "1"));

        assertThat(SqlCaptureInspector.STATEMENTS).isNotEmpty();
        assertThat(SqlCaptureInspector.STATEMENTS).noneMatch(sql -> sql.matches("(?i).*\\?\\s+is\\s+null.*"));
        assertThat(SqlCaptureInspector.STATEMENTS).noneMatch(sql -> sql.matches("(?i).*lower\\s*\\(\\s*\\?\\s*\\).*"));
    }

    @Test
    void combinedFiltersAreAppliedTogether() throws Exception {
        Map<String, String> params = Map.of(
                "status", "ACTIVE",
                "podId", podAId.toString(),
                "search", "ALICE" + prefix.toUpperCase(),
                "size", "100");

        assertThat(ids(list(params))).containsExactly(aliceId);
    }

    private Pod pod(String name) {
        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName(name);
        return pods.saveAndFlush(pod);
    }

    private Employee employee(String code, String firstName, String lastName, Pod pod, EmployeeStatus status) {
        Employee employee = new Employee();
        employee.setId(UUID.randomUUID());
        employee.setEmployeeCode(code);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employee.setEmail(code.toLowerCase() + "@example.test");
        employee.setStatus(status);
        employee.setPod(pod);
        employee.setJoiningDate(LocalDate.of(2024, 1, 1));
        return employees.saveAndFlush(employee);
    }

    private String login(String username, String password) throws Exception {
        JsonNode response = json.readTree(mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", username, "password", password))))
                .andReturn().getResponse().getContentAsByteArray());
        return response.path("accessToken").asText();
    }

    private JsonNode list(Map<String, String> params) throws Exception {
        var request = get("/api/v1/employees").header("Authorization", "Bearer " + accessToken);
        params.forEach(request::param);
        JsonNode response = json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
        assertThat(response.path("number").asInt()).isEqualTo(0);
        return response;
    }

    private List<UUID> ids(JsonNode page) {
        List<UUID> result = new ArrayList<>();
        for (JsonNode node : page.path("content")) {
            result.add(UUID.fromString(node.path("id").asText()));
        }
        return result;
    }
}
