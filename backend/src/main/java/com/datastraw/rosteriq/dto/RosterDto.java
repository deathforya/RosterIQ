package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;
import com.datastraw.rosteriq.entity.enums.RosterIssueSeverity;
import com.datastraw.rosteriq.entity.enums.RosterStatus;
import jakarta.validation.constraints.NotNull;

public final class RosterDto {

    private RosterDto() {
    }

    public record GenerateRequest(
            int month,
            int year,
            UUID brandId,
            UUID podId,
            String region) {
    }

    public record GenerateResponse(
            UUID rosterId,
            int month,
            int year,
            RosterStatus status,
            int totalEntries,
            int uncoveredCount,
            int issueCount,
            String message) {
    }

    public record Response(
            UUID id,
            int month,
            int year,
            UUID brandId,
            String brandName,
            UUID podId,
            String podName,
            String region,
            RosterStatus status,
            LocalDateTime generatedAt,
            int totalEntries,
            int uncoveredCount,
            int issueCount) {
    }

    public record EntryResponse(
            UUID id,
            UUID rosterId,
            UUID employeeId,
            String employeeName,
            UUID brandId,
            String brandName,
            UUID processId,
            String processName,
            LocalDate scheduledDate,
            RosterEntryStatus status) {
    }

    public record EntryCreateRequest(
            @NotNull UUID employeeId,
            @NotNull UUID brandId,
            @NotNull UUID processId,
            @NotNull LocalDate scheduledDate) {
    }

    public record EntryUpdateRequest(
            @NotNull UUID employeeId,
            @NotNull UUID brandId,
            UUID processId,
            @NotNull LocalDate scheduledDate) {
    }

    public record ConflictResponse(
            String issueCode,
            RosterIssueSeverity severity,
            LocalDate date,
            UUID employeeId,
            UUID brandId,
            UUID processId,
            String message,
            boolean blocking) {
    }

    public record ValidationResponse(
            boolean valid,
            int hardConflictCount,
            int softConflictCount,
            List<ConflictResponse> conflicts,
            String message) {
    }

    public record CoverageResponse(UUID brandId, String brandName, UUID processId, String processName,
            LocalDate date, int required, int covered, LocalTime shiftStart, LocalTime shiftEnd) {}

    public record ReviewResponse(List<ConflictResponse> conflicts, List<CoverageResponse> coverage) {}

    public record EmployeeOption(UUID id, String name, UUID podId) {}

    public record ReplacementCandidate(UUID id, String name, boolean preferredOff) {}
}
