package com.datastraw.rosteriq.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;

public final class BrandProcessRuleDto {
    private BrandProcessRuleDto() {}

    public record Request(
            @NotNull UUID brandId,
            @NotNull UUID operationalProcessId,
            Set<@NotNull DayOfWeek> operatingDays,
            @NotNull HolidayPolicy holidayPolicy,
            @NotNull Boolean active,
            @NotNull @Min(1) Integer defaultMinimumStaff,
            LocalTime shiftStart,
            LocalTime shiftEnd,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo) {}


    public record Response(
            UUID id,
            UUID brandId,
            String brandName,
            UUID operationalProcessId,
            String operationalProcessName,
            Set<DayOfWeek> operatingDays,
            HolidayPolicy holidayPolicy,
            Boolean active,
            Integer defaultMinimumStaff,
            LocalTime shiftStart,
            LocalTime shiftEnd,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(BrandProcessRule row) {
            return new Response(
                    row.getId(),
                    row.getBrand().getId(),
                    row.getBrand().getName(),
                    row.getOperationalProcess().getId(),
                    row.getOperationalProcess().getName(),
                    Set.copyOf(row.getOperatingDays()),
                    row.getHolidayPolicy(),
                    row.getActive(),
                    row.getDefaultMinimumStaff(),
                    row.getShiftStart(),
                    row.getShiftEnd(),
                    row.getEffectiveFrom(),
                    row.getEffectiveTo(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
