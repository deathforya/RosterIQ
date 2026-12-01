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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.datastraw.rosteriq.dto.LeaveRequestDto.Request;
import com.datastraw.rosteriq.dto.LeaveRequestDto.Response;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.service.LeaveRequestService;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
public class LeaveRequestController {
    private final LeaveRequestService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody Request request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PatchMapping("/{id}/approve")
    public Response approve(@PathVariable UUID id) {
        return service.review(id, LeaveStatus.APPROVED);
    }

    @PatchMapping("/{id}/reject")
    public Response reject(@PathVariable UUID id) {
        return service.review(id, LeaveStatus.REJECTED);
    }

    @PatchMapping("/{id}/cancel")
    public Response cancel(@PathVariable UUID id) {
        return service.review(id, LeaveStatus.CANCELLED);
    }

    @GetMapping
    public Page<Response> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(employeeId, status, page);
    }

    @GetMapping("/employee/{employeeId}")
    public Page<Response> byEmployeeId(
            @PathVariable UUID employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(employeeId, status, page);
    }
}
