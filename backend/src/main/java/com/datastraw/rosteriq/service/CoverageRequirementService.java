package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.dto.CoverageRequirementDto.Request;
import com.datastraw.rosteriq.dto.CoverageRequirementDto.Response;
import com.datastraw.rosteriq.repository.CoverageRequirementRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CoverageRequirementService {
    private final Records records;
    private final CoverageRequirementRepository repository;

    @Transactional
    public Response create(Request request) {
        CoverageRequirement row = new CoverageRequirement();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        CoverageRequirement row = records.get(CoverageRequirement.class, id);
        return apply(row, request);
    }

    private Response apply(CoverageRequirement row, Request request) {
        Records.period(request.effectiveFrom(), request.effectiveTo());
        BrandProcessRule brandProcessRule = records.get(BrandProcessRule.class, request.brandProcessRuleId());
        row.setBrandProcessRule(brandProcessRule);
        row.setDayOfWeek(request.dayOfWeek());
        row.setMinimumStaff(request.minimumStaff());
        row.setEffectiveFrom(request.effectiveFrom());
        row.setEffectiveTo(request.effectiveTo());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID ruleId, Pageable page) {
        return (ruleId == null ? repository.findAll(page) : repository.findByBrandProcessRuleId(ruleId, page)).map(Response::from);
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(records.get(CoverageRequirement.class, id));
    }
}
