package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.exception.DuplicateResourceException;
import com.datastraw.rosteriq.dto.EmployeeAssignmentDto.Request;
import com.datastraw.rosteriq.dto.EmployeeAssignmentDto.Response;
import com.datastraw.rosteriq.repository.AssignmentSpecifications;
import com.datastraw.rosteriq.repository.EmployeeAssignmentRepository;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EmployeeAssignmentService {
    private final Records records;
    private final EmployeeAssignmentRepository repository;

    @Transactional
    public Response create(Request request) {
        EmployeeAssignment row = new EmployeeAssignment();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        EmployeeAssignment row = records.get(EmployeeAssignment.class, id);
        if (!row.getEffectiveFrom().isAfter(LocalDate.now())) {
            if (!request.effectiveFrom().isAfter(LocalDate.now()) || row.getEffectiveTo() != null
                    || !row.getEmployee().getId().equals(request.employeeId())) {
                throw new BusinessValidationException("For a started assignment, provide a future change date and the same employee");
            }
            end(id, request.effectiveFrom().minusDays(1));
            return create(request);
        }
        return apply(row, request);
    }

    private Response apply(EmployeeAssignment row, Request request) {
        Records.period(request.effectiveFrom(), request.effectiveTo());
        Employee employee = records.lock(Employee.class, request.employeeId());
        Brand brand = records.get(Brand.class, request.brandId());
        OperationalProcess operationalProcess = records.get(OperationalProcess.class, request.operationalProcessId());
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new BusinessValidationException("Assignments require an active employee");
        }
        if (request.status() == AssignmentStatus.ACTIVE && repository.overlapsActive(
                request.employeeId(), request.brandId(), request.operationalProcessId(), row.getId(),
                request.effectiveFrom(), request.effectiveTo())) {
            throw new DuplicateResourceException("Overlapping assignment for this employee, brand and process");
        }
        row.setEmployee(employee);
        row.setBrand(brand);
        row.setOperationalProcess(operationalProcess);
        row.setEffectiveFrom(request.effectiveFrom());
        row.setEffectiveTo(request.effectiveTo());
        row.setAllocationPercentage(request.allocationPercentage());
        row.setPrimaryAssignment(request.primaryAssignment());
        row.setStatus(request.status());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID employeeId, UUID brandId, AssignmentStatus status, Pageable page) {
        if (employeeId != null) {
            AccountIdentity.current().checkEmployee(records.get(Employee.class, employeeId));
        }
        return repository.findAll(AssignmentSpecifications.filter(employeeId, brandId, status), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(EmployeeAssignment.class, id));
    }

    @Transactional
    public Response end(UUID id, LocalDate end) {
        EmployeeAssignment row = records.get(EmployeeAssignment.class, id);
        records.lock(Employee.class, row.getEmployee().getId());
        Records.period(row.getEffectiveFrom(), end);
        if (row.getEffectiveTo() != null && !end.equals(row.getEffectiveTo())) {
            throw new BusinessValidationException("Assignment already has an end date");
        }
        row.setEffectiveTo(end);
        return Response.from(records.flush(row));
    }
}
