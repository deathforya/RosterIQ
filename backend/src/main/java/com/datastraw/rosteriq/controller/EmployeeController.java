package com.datastraw.rosteriq.controller;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.datastraw.rosteriq.dto.EmployeeDto.Request;
import com.datastraw.rosteriq.dto.EmployeeDto.Response;
import com.datastraw.rosteriq.dto.EmployeeDto.Status;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.service.EmployeeService;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService service;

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

    @PatchMapping("/{id}/status")
    public Response status(@PathVariable UUID id, @Valid @RequestBody Status request) {
        return service.status(id, request.status());
    }

    @GetMapping
    public Page<Response> list(
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(required = false) UUID podId,
            @RequestParam(required = false) String search,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(status, podId, search, page);
    }
}
