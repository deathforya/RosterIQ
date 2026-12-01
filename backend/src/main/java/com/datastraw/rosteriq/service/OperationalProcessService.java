package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;
import com.datastraw.rosteriq.dto.OperationalProcessDto.Request;
import com.datastraw.rosteriq.dto.OperationalProcessDto.Response;
import com.datastraw.rosteriq.repository.OperationalProcessRepository;
import com.datastraw.rosteriq.repository.ProcessSpecifications;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OperationalProcessService {
    private final Records records;
    private final OperationalProcessRepository repository;

    @Transactional
    public Response create(Request request) {
        OperationalProcess row = new OperationalProcess();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        OperationalProcess row = records.get(OperationalProcess.class, id);
        return apply(row, request);
    }

    private Response apply(OperationalProcess row, Request request) {
        row.setName(request.name().strip());
        row.setCode(request.code().strip());
        row.setDescription(request.description());
        row.setStatus(request.status());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(ProcessStatus status, String search, Pageable page) {
        return repository.findAll(ProcessSpecifications.filter(status, Records.search(search)), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(OperationalProcess.class, id));
    }

    @Transactional
    public Response status(UUID id, ProcessStatus status) {
        OperationalProcess row = records.get(OperationalProcess.class, id);
        row.setStatus(status);
        return Response.from(records.flush(row));
    }
}
