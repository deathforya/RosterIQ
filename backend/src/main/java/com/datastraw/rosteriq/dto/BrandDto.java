package com.datastraw.rosteriq.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.enums.BrandStatus;

public final class BrandDto {
    private BrandDto() {}

    public record Request(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @Size(max = 120) String industry,
            @NotNull BrandStatus status) {}

    public record Status(@NotNull BrandStatus status) {}

    public record Response(
            UUID id,
            String name,
            String description,
            String industry,
            BrandStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(Brand row) {
            return new Response(
                    row.getId(),
                    row.getName(),
                    row.getDescription(),
                    row.getIndustry(),
                    row.getStatus(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
