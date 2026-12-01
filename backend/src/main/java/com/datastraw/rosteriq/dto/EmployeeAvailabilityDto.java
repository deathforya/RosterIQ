package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.EmployeeAvailability;
import com.datastraw.rosteriq.entity.enums.AvailabilityStatus;

public final class EmployeeAvailabilityDto {
    private EmployeeAvailabilityDto() {}

    public record Request(
            @NotNull UUID employeeId,
            @NotNull LocalDate date,
            @NotNull AvailabilityStatus status,
            @Size(max = 500) String reason) {}


    public record Response(
            UUID id,
            UUID employeeId,
            String employeeName,
            LocalDate date,
            AvailabilityStatus status,
            String reason,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(EmployeeAvailability row) {
            return new Response(
                    row.getId(),
                    row.getEmployee().getId(),
                    row.getEmployee().getFirstName() + " " + row.getEmployee().getLastName(),
                    row.getDate(),
                    row.getStatus(),
                    row.getReason(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
