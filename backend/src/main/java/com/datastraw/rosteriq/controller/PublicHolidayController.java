package com.datastraw.rosteriq.controller;

import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.datastraw.rosteriq.dto.PublicHolidayDto.Request;
import com.datastraw.rosteriq.dto.PublicHolidayDto.Response;
import com.datastraw.rosteriq.service.PublicHolidayService;

@RestController
@RequestMapping("/api/v1/holidays")
@RequiredArgsConstructor
public class PublicHolidayController {
    private final PublicHolidayService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Response update(@PathVariable UUID id, @Valid @RequestBody Request request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}")
    public Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @GetMapping
    public Page<Response> list(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) String region,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(fromDate, toDate, region, page);
    }

    @GetMapping("/range")
    public Page<Response> range(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) String region,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(fromDate, toDate, region, page);
    }
}
