package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.UserRole;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.exception.DuplicateResourceException;
import com.datastraw.rosteriq.dto.LeaveRequestDto.Request;
import com.datastraw.rosteriq.dto.LeaveRequestDto.Response;
import com.datastraw.rosteriq.repository.LeaveRequestRepository;
import com.datastraw.rosteriq.repository.LeaveSpecifications;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LeaveRequestService {
    private final Records records;
    private final LeaveRequestRepository repository;

    @Transactional
    public Response create(Request request) {
        LeaveRequest row = new LeaveRequest();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    private Response apply(LeaveRequest row, Request request) {
        Employee employee = records.lock(Employee.class, request.employeeId());
        Records.period(request.startDate(), request.endDate());
        AccountIdentity.current().checkEmployee(employee);
        row.setStatus(LeaveStatus.PENDING);
        row.setEmployee(employee);
        row.setLeaveType(request.leaveType());
        row.setStartDate(request.startDate());
        row.setEndDate(request.endDate());
        row.setReason(request.reason());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID employeeId, LeaveStatus status, Pageable page) {
        if (employeeId != null) {
            AccountIdentity.current().checkEmployee(records.get(Employee.class, employeeId));
        }
        return repository.findAll(LeaveSpecifications.filter(employeeId, status), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(LeaveRequest.class, id));
    }

    @Transactional
    public Response review(UUID id, LeaveStatus target) {
        LeaveRequest row = records.lock(LeaveRequest.class, id);
        Employee employee = records.lock(Employee.class, row.getEmployee().getId());
        AccountIdentity actor = AccountIdentity.current();
        actor.checkEmployee(employee);
        boolean cancelApproved = target == LeaveStatus.CANCELLED && row.getStatus() == LeaveStatus.APPROVED;
        if (row.getStatus() != LeaveStatus.PENDING && !cancelApproved) {
            throw new BusinessValidationException("Leave has already been reviewed");
        }
        if (target != LeaveStatus.CANCELLED) {
            if (employee.getId().equals(actor.employeeId())
                    || (actor.role() == UserRole.POD_LEAD && actor.employeeId() == null)) {
                throw new org.springframework.security.access.AccessDeniedException("An independent reviewer is required");
            }
            if (target == LeaveStatus.APPROVED && !repository.findApprovedLeavesOverlappingRange(
                    employee.getId(), LeaveStatus.APPROVED, row.getStartDate(), row.getEndDate()).isEmpty()) {
                throw new DuplicateResourceException("Approved leave overlaps this period");
            }
            row.setReviewedBy(actor.employeeId());
            row.setReviewedByAccount(actor.accountId());
        }
        row.setStatus(target);
        return Response.from(records.flush(row));
    }
}
