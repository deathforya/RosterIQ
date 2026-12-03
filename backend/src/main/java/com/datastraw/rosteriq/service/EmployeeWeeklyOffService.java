package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;
import com.datastraw.rosteriq.exception.DuplicateResourceException;
import com.datastraw.rosteriq.dto.EmployeeWeeklyOffDto.Request;
import com.datastraw.rosteriq.dto.EmployeeWeeklyOffDto.Response;
import com.datastraw.rosteriq.repository.EmployeeWeeklyOffRepository;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EmployeeWeeklyOffService {
    private final Records records;
    private final EmployeeWeeklyOffRepository repository;

    @Transactional
    public Response create(Request request) {
        EmployeeWeeklyOff row = new EmployeeWeeklyOff();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        EmployeeWeeklyOff row = records.get(EmployeeWeeklyOff.class, id);
        return apply(row, request);
    }

    private Response apply(EmployeeWeeklyOff row, Request request) {
        Records.period(request.effectiveFrom(), request.effectiveTo());
        Employee employee = records.lock(Employee.class, request.employeeId());
        if (request.active() && repository.findOverlappingActivePeriods(
                request.employeeId(), request.dayOfWeek(), request.effectiveFrom(),
                request.effectiveTo())
                .stream().anyMatch(other -> !other.getId().equals(row.getId()))) {
            throw new DuplicateResourceException("Weekly off overlaps an existing period");
        }
        row.setEmployee(employee);
        row.setDayOfWeek(request.dayOfWeek());
        row.setEffectiveFrom(request.effectiveFrom());
        row.setEffectiveTo(request.effectiveTo());
        row.setActive(request.active());
        row.setPreferred(Boolean.TRUE.equals(request.preferred()));
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID employeeId, Pageable page) {
        if (employeeId != null) {
            AccountIdentity.current().checkEmployee(records.get(Employee.class, employeeId));
        }
        return repository.findByEmployeeId(employeeId, page).map(Response::from);
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(records.get(EmployeeWeeklyOff.class, id));
    }
}
