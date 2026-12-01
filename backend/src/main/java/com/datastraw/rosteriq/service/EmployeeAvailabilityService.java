package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeAvailability;
import com.datastraw.rosteriq.exception.ResourceNotFoundException;
import com.datastraw.rosteriq.dto.EmployeeAvailabilityDto.Request;
import com.datastraw.rosteriq.dto.EmployeeAvailabilityDto.Response;
import com.datastraw.rosteriq.repository.EmployeeAvailabilityRepository;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EmployeeAvailabilityService {
    private final Records records;
    private final EmployeeAvailabilityRepository repository;

    @Transactional
    public Response create(Request request) {
        EmployeeAvailability row = new EmployeeAvailability();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        EmployeeAvailability row = records.get(EmployeeAvailability.class, id);
        return apply(row, request);
    }

    private Response apply(EmployeeAvailability row, Request request) {
        Employee employee = records.lock(Employee.class, request.employeeId());
        row.setEmployee(employee);
        row.setDate(request.date());
        row.setStatus(request.status());
        row.setReason(request.reason());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID employeeId, Pageable page) {
        if (employeeId != null) {
            AccountIdentity.current().checkEmployee(records.get(Employee.class, employeeId));
        }
        return repository.findByEmployeeId(employeeId, page).map(Response::from);
    }

    public Response onDate(UUID employeeId, LocalDate date) {
        AccountIdentity.current().checkEmployee(records.get(Employee.class, employeeId));
        return repository.findByEmployeeIdAndDate(employeeId, date).map(Response::from)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found"));
    }
}
