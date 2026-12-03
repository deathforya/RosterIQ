package com.datastraw.rosteriq.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.LeaveRequestRepository;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.UserAccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class LeaveCancellationAuthTest {

    private static final String API = "/api/v1/";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @Autowired PodRepository pods;
    @Autowired EmployeeRepository employees;
    @Autowired UserAccountRepository accounts;
    @Autowired LeaveRequestRepository leaveRequests;

    private JsonNode callRaw(MockHttpServletRequestBuilder request, Object body, int expected, String token)
            throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        var result = mvc.perform(request).andReturn().getResponse();
        assertThat(result.getStatus()).as(result.getContentAsString()).isEqualTo(expected);
        byte[] bytes = result.getContentAsByteArray();
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        return json.readTree(bytes);
    }

    private String login(UserRole role, UUID employeeId) throws Exception {
        UserAccount account = new UserAccount();
        account.setId(UUID.randomUUID());
        account.setUsername(account.getId() + "@leavecancel.test");
        account.setPasswordHash(passwords.encode("password"));
        account.setRole(role);
        account.setEnabled(true);
        if (employeeId != null) {
            account.setEmployee(employees.getReferenceById(employeeId));
        }
        accounts.saveAndFlush(account);
        return callRaw(post(API + "auth/login"),
                Map.of("username", account.getUsername(), "password", "password"), 200, null)
                .get("accessToken").asText();
    }

    private String newPod() {
        Pod pod = new Pod();
        pod.setId(UUID.randomUUID());
        pod.setName("Pod-" + UUID.randomUUID());
        return pods.saveAndFlush(pod).getId().toString();
    }

    private String newEmployee(String podId) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode("EMP-" + UUID.randomUUID().toString().substring(0, 8));
        e.setFirstName("Leave");
        e.setLastName("Emp");
        e.setEmail(UUID.randomUUID() + "@leavecancel.test");
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setPod(pods.getReferenceById(UUID.fromString(podId)));
        e.setJoiningDate(LocalDate.of(2024, 1, 1));
        return employees.saveAndFlush(e).getId().toString();
    }

    private String createLeave(String token, String employeeId) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of(
                "employeeId", employeeId,
                "leaveType", "PLANNED_LEAVE",
                "startDate", "2027-03-01",
                "endDate", "2027-03-01",
                "reason", "regression test"));
        return callRaw(post(API + "leaves"), body, 201, token).get("id").asText();
    }

    @Test
    void podLeadCancelsOwnPodMemberApprovedLeave() throws Exception {
        String podId = newPod();
        String memberId = newEmployee(podId);
        String leadId = newEmployee(podId);
        pods.saveAndFlush(podWithLead(podId, leadId));

        String adminToken = login(UserRole.ADMIN, null);
        String leadToken = login(UserRole.POD_LEAD, UUID.fromString(leadId));

        String leaveId = createLeave(adminToken, memberId);
        callRaw(patch(API + "leaves/" + leaveId + "/approve"), null, 200, leadToken);
        JsonNode cancelled = callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 200, leadToken);
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
    }

    @Test
    void podLeadCannotCancelOutsidePodLeave() throws Exception {
        String podA = newPod();
        String podB = newPod();
        String memberA = newEmployee(podA);
        String leadA = newEmployee(podA);
        String memberB = newEmployee(podB);
        pods.saveAndFlush(podWithLead(podA, leadA));

        String adminToken = login(UserRole.ADMIN, null);
        String leadToken = login(UserRole.POD_LEAD, UUID.fromString(leadA));

        String outsiderLeave = createLeave(adminToken, memberB);
        callRaw(patch(API + "leaves/" + outsiderLeave + "/cancel"), null, 403, leadToken);

        String ownLeave = createLeave(adminToken, memberA);
        callRaw(patch(API + "leaves/" + ownLeave + "/cancel"), null, 200, leadToken);
    }

    @Test
    void adminCancelsAnyPendingLeave() throws Exception {
        String podId = newPod();
        String memberId = newEmployee(podId);
        String adminToken = login(UserRole.ADMIN, null);

        String leaveId = createLeave(adminToken, memberId);
        JsonNode cancelled = callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 200, adminToken);
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
    }

    @Test
    void operationsManagerCancelsLeave() throws Exception {
        String podId = newPod();
        String memberId = newEmployee(podId);
        String adminToken = login(UserRole.ADMIN, null);
        String opsToken = login(UserRole.OPERATIONS_MANAGER, null);

        String leaveId = createLeave(adminToken, memberId);
        JsonNode cancelled = callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 200, opsToken);
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
    }

    @Test
    void rejectedLeaveCannotBeCancelled() throws Exception {
        String podId = newPod();
        String applicantId = newEmployee(podId);
        String reviewerId = newEmployee(podId);
        String reviewerToken = login(UserRole.POD_LEAD, UUID.fromString(reviewerId));
        pods.saveAndFlush(podWithLead(podId, reviewerId));

        String leaveId = createLeave(reviewerToken, applicantId);
        callRaw(patch(API + "leaves/" + leaveId + "/reject"), null, 200, reviewerToken);
        callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 400, reviewerToken);
    }

    @Test
    void cancelledLeaveCannotBeCancelledAgain() throws Exception {
        String podId = newPod();
        String memberId = newEmployee(podId);
        String adminToken = login(UserRole.ADMIN, null);

        String leaveId = createLeave(adminToken, memberId);
        callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 200, adminToken);
        callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 400, adminToken);
    }

    @Test
    void unauthenticatedCancelRejected() throws Exception {
        String podId = newPod();
        String memberId = newEmployee(podId);
        String adminToken = login(UserRole.ADMIN, null);

        String leaveId = createLeave(adminToken, memberId);
        callRaw(patch(API + "leaves/" + leaveId + "/cancel"), null, 401, null);
    }

    @Test
    void bootstrappedAdminCanApproveCompOffAndIsRecordedAsReviewer() throws Exception {
        String applicantId = newEmployee(newPod());
        String adminToken = login(UserRole.ADMIN, null);
        String accountId = callRaw(get(API + "auth/me"), null, 200, adminToken).get("accountId").asText();
        var request = Map.of("employeeId", applicantId, "leaveType", "COMP_OFF",
                "startDate", "2027-03-01", "endDate", "2027-03-01");
        String leaveId = callRaw(post(API + "leaves"), request, 201, adminToken).get("id").asText();

        var approved = callRaw(patch(API + "leaves/" + leaveId + "/approve"), null, 200, adminToken);
        assertThat(approved.get("status").asText()).isEqualTo("APPROVED");
        assertThat(leaveRequests.findById(UUID.fromString(leaveId)).orElseThrow().getReviewedByAccount())
                .isEqualTo(UUID.fromString(accountId));
    }

    @Test
    void applicantIndependentReviewerStillRequiredForApprove() throws Exception {
        String podId = newPod();
        String applicantId = newEmployee(podId);
        String applicantToken = login(UserRole.POD_LEAD, UUID.fromString(applicantId));
        pods.saveAndFlush(podWithLead(podId, applicantId));

        String leaveId = createLeave(applicantToken, applicantId);
        callRaw(patch(API + "leaves/" + leaveId + "/approve"), null, 403, applicantToken);
    }

    private Pod podWithLead(String podId, String leadId) {
        Pod pod = pods.findById(UUID.fromString(podId)).orElseThrow();
        pod.setLead(employees.findById(UUID.fromString(leadId)).orElseThrow());
        return pods.saveAndFlush(pod);
    }
}
