package com.datastraw.rosteriq.controller;

import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.datastraw.rosteriq.dto.EmployeeAvailabilityDto.Request;
import com.datastraw.rosteriq.dto.EmployeeAvailabilityDto.Response;
import com.datastraw.rosteriq.service.EmployeeAvailabilityService;

@RestController
@RequestMapping("/api/v1/availability")
@RequiredArgsConstructor
public class EmployeeAvailabilityController {
    private final EmployeeAvailabilityService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Response update(@PathVariable UUID id, @Valid @RequestBody Request request) {
        return service.update(id, request);
    }

    @GetMapping("/employee/{employeeId}/date/{date}")
    public Response onDate(@PathVariable UUID employeeId, @PathVariable LocalDate date) {
        return service.onDate(employeeId, date);
    }

    @GetMapping("/employee/{employeeId}")
    public Page<Response> byEmployeeId(
            @PathVariable UUID employeeId,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(employeeId, page);
    }
}
