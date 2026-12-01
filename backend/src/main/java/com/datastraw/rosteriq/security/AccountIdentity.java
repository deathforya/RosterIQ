package com.datastraw.rosteriq.security;

import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.UserAccount;
import com.datastraw.rosteriq.entity.enums.UserRole;

public record AccountIdentity(UUID accountId, String username, UserRole role, UUID employeeId) {
    public static AccountIdentity from(UserAccount account) {
        return new AccountIdentity(account.getId(), account.getUsername(), account.getRole(),
                account.getEmployee() == null ? null : account.getEmployee().getId());
    }

    public static AccountIdentity current() {
        return (AccountIdentity) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public void checkEmployee(Employee employee) {
        checkPod(employee.getPod());
    }

    public void checkPod(Pod pod) {
        if (role == UserRole.POD_LEAD) {
            Employee lead = pod.getLead();
            if (lead == null || !lead.getId().equals(employeeId)) {
                throw new AccessDeniedException("Employee outside your pod");
            }
        }
    }
}
