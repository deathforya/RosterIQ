package com.datastraw.rosteriq.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.datastraw.rosteriq.dto.BrandProcessRuleDto.Request;
import com.datastraw.rosteriq.dto.BrandProcessRuleDto.Response;
import com.datastraw.rosteriq.service.BrandProcessRuleService;

@RestController
@RequestMapping("/api/v1/brand-process-rules")
@RequiredArgsConstructor
public class BrandProcessRuleController {
    private final BrandProcessRuleService service;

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

    @GetMapping
    public Page<Response> list(
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) Boolean active,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(brandId, active, page);
    }

    @GetMapping("/brand/{brandId}")
    public Page<Response> byBrandId(
            @PathVariable UUID brandId,
            @RequestParam(required = false) Boolean active,
            @org.springdoc.core.annotations.ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(brandId, active, page);
    }
}
