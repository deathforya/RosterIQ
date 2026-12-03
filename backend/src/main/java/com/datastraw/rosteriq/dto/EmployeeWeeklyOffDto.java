package com.datastraw.rosteriq.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;

public final class EmployeeWeeklyOffDto {
    private EmployeeWeeklyOffDto() {}

    public record Request(
            @NotNull UUID employeeId,
            @NotNull DayOfWeek dayOfWeek,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo,
            @NotNull Boolean active,
            Boolean preferred) {}


    public record Response(
            UUID id,
            UUID employeeId,
            String employeeName,
            DayOfWeek dayOfWeek,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            Boolean active,
            boolean preferred,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(EmployeeWeeklyOff row) {
            return new Response(
                    row.getId(),
                    row.getEmployee().getId(),
                    row.getEmployee().getFirstName() + " " + row.getEmployee().getLastName(),
                    row.getDayOfWeek(),
                    row.getEffectiveFrom(),
                    row.getEffectiveTo(),
                    row.getActive(),
                    row.isPreferred(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
