package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.dto.EmployeeDto.Request;
import com.datastraw.rosteriq.dto.EmployeeDto.Response;
import com.datastraw.rosteriq.repository.EmployeeRepository;
import com.datastraw.rosteriq.repository.EmployeeSpecifications;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EmployeeService {
    private final Records records;
    private final EmployeeRepository repository;

    @Transactional
    public Response create(Request request) {
        Employee row = new Employee();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        Employee row = records.lock(Employee.class, id);
        return apply(row, request);
    }

    private Response apply(Employee row, Request request) {
        Pod pod = records.lock(Pod.class, request.podId());
        Records.period(request.joiningDate(), request.relievingDate());
        if (row.getPod() != null && !row.getPod().getId().equals(request.podId())
                && row.getPod().getLead() != null && row.getId().equals(row.getPod().getLead().getId())) {
            throw new BusinessValidationException("Reassign the pod lead before transferring this employee");
        }
        row.setEmployeeCode(request.employeeCode().strip());
        row.setFirstName(request.firstName());
        row.setLastName(request.lastName());
        row.setEmail(request.email().strip());
        row.setPhone(request.phone());
        row.setStatus(request.status());
        row.setPod(pod);
        row.setJoiningDate(request.joiningDate());
        row.setRelievingDate(request.relievingDate());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(EmployeeStatus status, UUID podId, String search, Pageable page) {
        return repository.findAll(EmployeeSpecifications.filter(status, podId, Records.search(search)), page)
                .map(Response::from);
    }

    public Response get(UUID id) {
        Employee row = records.get(Employee.class, id);
        AccountIdentity.current().checkEmployee(row);
        return Response.from(row);
    }

    @Transactional
    public Response status(UUID id, EmployeeStatus status) {
        Employee row = records.get(Employee.class, id);
        row.setStatus(status);
        return Response.from(records.flush(row));
    }
}
