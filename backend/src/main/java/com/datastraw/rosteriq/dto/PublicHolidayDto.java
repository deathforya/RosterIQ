package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.PublicHoliday;

public final class PublicHolidayDto {
    private PublicHolidayDto() {}

    public record Request(
            @NotBlank @Size(max = 150) String name,
            @NotNull LocalDate date,
            @Size(max = 100) String region,
            @Size(max = 500) String description) {}


    public record Response(
            UUID id,
            String name,
            LocalDate date,
            String region,
            String description,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(PublicHoliday row) {
            return new Response(
                    row.getId(),
                    row.getName(),
                    row.getDate(),
                    row.getRegion(),
                    row.getDescription(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
