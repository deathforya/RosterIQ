package com.datastraw.rosteriq.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import com.datastraw.rosteriq.entity.CoverageRequirement;

public final class CoverageRequirementDto {
    private CoverageRequirementDto() {}

    public record Request(
            @NotNull UUID brandProcessRuleId,
            @NotNull DayOfWeek dayOfWeek,
            @NotNull @Min(1) Integer minimumStaff,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo) {}


    public record Response(
            UUID id,
            UUID brandProcessRuleId,
            DayOfWeek dayOfWeek,
            Integer minimumStaff,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(CoverageRequirement row) {
            return new Response(
                    row.getId(),
                    row.getBrandProcessRule().getId(),
                    row.getDayOfWeek(),
                    row.getMinimumStaff(),
                    row.getEffectiveFrom(),
                    row.getEffectiveTo(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
