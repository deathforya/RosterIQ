package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;

public final class EmployeeDto {
    private EmployeeDto() {}

    public record Request(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{3,50}$", message = "Employee code must be 3-50 letters, digits or hyphens") String employeeCode,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 30) String phone,
            @NotNull EmployeeStatus status,
            @NotNull UUID podId,
            @NotNull LocalDate joiningDate,
            LocalDate relievingDate) {}

    public record Status(@NotNull EmployeeStatus status) {}

    public record Response(
            UUID id,
            String employeeCode,
            String firstName,
            String lastName,
            String email,
            String phone,
            EmployeeStatus status,
            UUID podId,
            String podName,
            LocalDate joiningDate,
            LocalDate relievingDate,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(Employee row) {
            return new Response(
                    row.getId(),
                    row.getEmployeeCode(),
                    row.getFirstName(),
                    row.getLastName(),
                    row.getEmail(),
                    row.getPhone(),
                    row.getStatus(),
                    row.getPod().getId(),
                    row.getPod().getName(),
                    row.getJoiningDate(),
                    row.getRelievingDate(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
