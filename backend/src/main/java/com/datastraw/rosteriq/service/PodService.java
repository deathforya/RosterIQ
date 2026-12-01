package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.dto.PodDto.Lead;
import com.datastraw.rosteriq.dto.PodDto.Request;
import com.datastraw.rosteriq.dto.PodDto.Response;
import com.datastraw.rosteriq.repository.PodRepository;
import com.datastraw.rosteriq.repository.PodSpecifications;
import com.datastraw.rosteriq.security.AccountIdentity;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PodService {
    private final Records records;
    private final PodRepository repository;

    @Transactional
    public Response create(Request request) {
        Pod row = new Pod();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        Pod row = records.get(Pod.class, id);
        return apply(row, request);
    }

    private Response apply(Pod row, Request request) {
        row.setName(request.name().strip());
        row.setDescription(request.description());
        assignLead(row, request.leadEmployeeId());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(String search, Pageable page) {
        return repository.findAll(PodSpecifications.filter(Records.search(search)), page).map(Response::from);
    }

    public Response get(UUID id) {
        Pod row = records.get(Pod.class, id);
        AccountIdentity.current().checkPod(row);
        return Response.from(row);
    }

    private void assignLead(Pod row, UUID leadId) {
        Employee lead = leadId == null ? null : records.lock(Employee.class, leadId);
        if (lead != null && !lead.getPod().getId().equals(row.getId())) {
            throw new BusinessValidationException("Lead must belong to this pod");
        }
        row.setLead(lead);
    }

    @Transactional
    public Response lead(UUID id, UUID leadId) {
        Pod row = records.get(Pod.class, id);
        assignLead(row, leadId);
        return Response.from(records.flush(row));
    }
}
