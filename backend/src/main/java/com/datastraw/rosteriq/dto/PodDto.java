package com.datastraw.rosteriq.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.Pod;

public final class PodDto {
    private PodDto() {}

    public record Request(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description,
            UUID leadEmployeeId) {}

    public record Lead(UUID leadEmployeeId) {}

    public record Response(
            UUID id,
            String name,
            String description,
            UUID leadEmployeeId,
            String leadName,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(Pod row) {
            return new Response(
                    row.getId(),
                    row.getName(),
                    row.getDescription(),
                    row.getLead() == null ? null : row.getLead().getId(),
                    row.getLead() == null ? null : row.getLead().getFirstName() + " " + row.getLead().getLastName(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
