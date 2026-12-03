package com.datastraw.rosteriq.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.exception.DuplicateResourceException;
import com.datastraw.rosteriq.exception.BusinessValidationException;
import com.datastraw.rosteriq.dto.BrandProcessRuleDto.Request;
import com.datastraw.rosteriq.dto.BrandProcessRuleDto.Response;
import com.datastraw.rosteriq.repository.BrandProcessRuleRepository;
import com.datastraw.rosteriq.repository.RuleSpecifications;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class BrandProcessRuleService {
    private final Records records;
    private final BrandProcessRuleRepository repository;

    @Transactional
    public Response create(Request request) {
        BrandProcessRule row = new BrandProcessRule();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        BrandProcessRule row = records.get(BrandProcessRule.class, id);
        return apply(row, request);
    }

    private Response apply(BrandProcessRule row, Request request) {
        Records.period(request.effectiveFrom(), request.effectiveTo());
        if ((request.shiftStart() == null) != (request.shiftEnd() == null)
                || (request.shiftStart() != null && !request.shiftStart().isBefore(request.shiftEnd()))) {
            throw new BusinessValidationException("Enter both shift times with an end time later on the same day.");
        }
        Brand brand = records.lock(Brand.class, request.brandId());
        OperationalProcess operationalProcess = records.get(OperationalProcess.class, request.operationalProcessId());
        if (request.active() && repository.findByBrandIdAndOperationalProcessId(request.brandId(), request.operationalProcessId())
                .stream().anyMatch(other -> !other.getId().equals(row.getId()) && other.getActive()
                        && Records.overlaps(request.effectiveFrom(), request.effectiveTo(), other.getEffectiveFrom(), other.getEffectiveTo()))) {
            throw new DuplicateResourceException("An active rule already covers this period");
        }
        row.setBrand(brand);
        row.setOperationalProcess(operationalProcess);
        row.setOperatingDays(request.operatingDays());
        row.setHolidayPolicy(request.holidayPolicy());
        row.setActive(request.active());
        row.setDefaultMinimumStaff(request.defaultMinimumStaff());
        row.setShiftStart(request.shiftStart());
        row.setShiftEnd(request.shiftEnd());
        row.setEffectiveFrom(request.effectiveFrom());
        row.setEffectiveTo(request.effectiveTo());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(UUID brandId, Boolean active, Pageable page) {
        return repository.findAll(RuleSpecifications.filter(brandId, active), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(BrandProcessRule.class, id));
    }
}
