package com.datastraw.rosteriq.controller;

import java.util.UUID;
import java.util.List;
import java.time.LocalDate;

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

import com.datastraw.rosteriq.dto.RosterDto;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import com.datastraw.rosteriq.service.RosterService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/rosters")
@RequiredArgsConstructor
public class RosterController {

    private final RosterService rosterService;

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public RosterDto.GenerateResponse generate(@Valid @RequestBody RosterDto.GenerateRequest request) {
        return rosterService.generate(request);
    }

    @GetMapping
    public Page<RosterDto.Response> list(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID podId,
            @RequestParam(required = false) RosterStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return rosterService.list(month, year, brandId, podId, status, pageable);
    }

    @GetMapping("/{id}")
    public RosterDto.Response get(@PathVariable UUID id) {
        return rosterService.get(id);
    }

    @GetMapping("/{id}/entries")
    public Page<RosterDto.EntryResponse> entries(@PathVariable UUID id,
            @PageableDefault(size = 50) Pageable pageable) {
        return rosterService.entries(id, pageable);
    }

    @GetMapping("/{id}/conflicts")
    public java.util.List<RosterDto.ConflictResponse> conflicts(@PathVariable UUID id) {
        return rosterService.conflicts(id);
    }

    @PostMapping("/{id}/validate")
    public RosterDto.ValidationResponse validate(@PathVariable UUID id) {
        return rosterService.validate(id);
    }

    @GetMapping("/{id}/review")
    public RosterDto.ReviewResponse review(@PathVariable UUID id) {
        return rosterService.review(id);
    }

    @GetMapping("/{id}/staff")
    public List<RosterDto.EmployeeOption> staff(@PathVariable UUID id) {
        return rosterService.staff(id);
    }

    @GetMapping("/{id}/replacements")
    public List<RosterDto.ReplacementCandidate> replacements(@PathVariable UUID id, @RequestParam UUID brandId,
            @RequestParam UUID processId, @RequestParam LocalDate date) {
        return rosterService.replacements(id, brandId, processId, date);
    }

    @PostMapping("/{id}/publish")
    public RosterDto.Response publish(@PathVariable UUID id) {
        return rosterService.publish(id);
    }

    @PostMapping("/{id}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public RosterDto.EntryResponse createEntry(@PathVariable UUID id,
            @Valid @RequestBody RosterDto.EntryCreateRequest request) {
        return rosterService.createEntry(id, request);
    }

    @PutMapping("/{id}/entries/{entryId}")
    public RosterDto.EntryResponse updateEntry(@PathVariable UUID id, @PathVariable UUID entryId,
            @Valid @RequestBody RosterDto.EntryUpdateRequest request) {
        return rosterService.updateEntry(id, entryId, request);
    }

    @DeleteMapping("/{id}/entries/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEntry(@PathVariable UUID id, @PathVariable UUID entryId) {
        rosterService.deleteEntry(id, entryId);
    }
}
