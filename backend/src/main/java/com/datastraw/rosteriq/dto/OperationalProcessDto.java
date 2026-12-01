package com.datastraw.rosteriq.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;

public final class OperationalProcessDto {
    private OperationalProcessDto() {}

    public record Request(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,50}$", message = "Process code must be 2-50 letters, digits, underscores or hyphens") String code,
            @Size(max = 500) String description,
            @NotNull ProcessStatus status) {}

    public record Status(@NotNull ProcessStatus status) {}

    public record Response(
            UUID id,
            String name,
            String code,
            String description,
            ProcessStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(OperationalProcess row) {
            return new Response(
                    row.getId(),
                    row.getName(),
                    row.getCode(),
                    row.getDescription(),
                    row.getStatus(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
