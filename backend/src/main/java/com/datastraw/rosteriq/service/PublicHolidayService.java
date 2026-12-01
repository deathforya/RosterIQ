package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.exception.DuplicateResourceException;
import com.datastraw.rosteriq.dto.PublicHolidayDto.Request;
import com.datastraw.rosteriq.dto.PublicHolidayDto.Response;
import com.datastraw.rosteriq.repository.HolidaySpecifications;
import com.datastraw.rosteriq.repository.PublicHolidayRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PublicHolidayService {
    private final Records records;
    private final PublicHolidayRepository repository;

    @Transactional
    public Response create(Request request) {
        PublicHoliday row = new PublicHoliday();
        row.setId(UUID.randomUUID());
        return apply(row, request);
    }

    @Transactional
    public Response update(UUID id, Request request) {
        PublicHoliday row = records.get(PublicHoliday.class, id);
        return apply(row, request);
    }

    private Response apply(PublicHoliday row, Request request) {
        String region = normalizeRegion(request.region());
        if (repository.findByDateAndRegion(request.date(), region)
                .filter(other -> !other.getId().equals(row.getId())).isPresent()) {
            throw new DuplicateResourceException("Holiday already exists on this date in this region");
        }
        row.setName(request.name().strip());
        row.setDate(request.date());
        row.setRegion(region);
        row.setDescription(request.description());
        return Response.from(records.flush(row));
    }

    public Page<Response> list(LocalDate fromDate, LocalDate toDate, String region, Pageable page) {
        Records.period(fromDate, toDate);
        return repository.findAll(HolidaySpecifications.filter(fromDate, toDate, normalizeRegion(region)), page).map(Response::from);
    }

    public Response get(UUID id) {
        return Response.from(records.get(PublicHoliday.class, id));
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(records.get(PublicHoliday.class, id));
    }

    private static String normalizeRegion(String region) {
        return region == null || region.isBlank() ? null : region.strip().toUpperCase(Locale.ROOT);
    }
}
