package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.enums.BrandStatus;
import com.datastraw.rosteriq.dto.BrandDto.Request;
import com.datastraw.rosteriq.dto.BrandDto.Response;
import com.datastraw.rosteriq.repository.BrandRepository;
import com.datastraw.rosteriq.repository.BrandSpecifications;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class BrandService {
    private final Records records;
    private final BrandRepository repository;

    @Transactional
    public Response create(Request request) {
        Brand row = new Brand();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        Brand row = records.get(Brand.class, id);
        return apply(row, request);
    }

    private Response apply(Brand row, Request request) {
        row.setName(request.name().strip());
        row.setDescription(request.description());
        row.setIndustry(request.industry());
        row.setStatus(request.status());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(BrandStatus status, String search, Pageable page) {
        return repository.findAll(BrandSpecifications.filter(status, Records.search(search)), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(Brand.class, id));
    }

    @Transactional
    public Response status(UUID id, BrandStatus status) {
        Brand row = records.get(Brand.class, id);
        row.setStatus(status);
        return Response.from(records.flush(row));
    }
}
