package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;

public final class EmployeeAssignmentDto {
    private EmployeeAssignmentDto() {}

    public record Request(
            @NotNull UUID employeeId,
            @NotNull UUID brandId,
            @NotNull UUID operationalProcessId,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo,
            @NotNull @Min(1) @Max(100) Integer allocationPercentage,
            @NotNull Boolean primaryAssignment,
            @NotNull AssignmentStatus status) {}

    public record End(@NotNull LocalDate effectiveTo) {}

    public record Response(
            UUID id,
            UUID employeeId,
            String employeeName,
            UUID brandId,
            String brandName,
            UUID operationalProcessId,
            String operationalProcessName,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            Integer allocationPercentage,
            Boolean primaryAssignment,
            AssignmentStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(EmployeeAssignment row) {
            return new Response(
                    row.getId(),
                    row.getEmployee().getId(),
                    row.getEmployee().getFirstName() + " " + row.getEmployee().getLastName(),
                    row.getBrand().getId(),
                    row.getBrand().getName(),
                    row.getOperationalProcess().getId(),
                    row.getOperationalProcess().getName(),
                    row.getEffectiveFrom(),
                    row.getEffectiveTo(),
                    row.getAllocationPercentage(),
                    row.getPrimaryAssignment(),
                    row.getStatus(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
