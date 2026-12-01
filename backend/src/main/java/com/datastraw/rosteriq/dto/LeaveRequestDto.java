package com.datastraw.rosteriq.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;
import com.datastraw.rosteriq.entity.enums.LeaveType;

public final class LeaveRequestDto {
    private LeaveRequestDto() {}

    public record Request(
            @NotNull UUID employeeId,
            @NotNull LeaveType leaveType,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @Size(max = 500) String reason) {}


    public record Response(
            UUID id,
            UUID employeeId,
            String employeeName,
            LeaveType leaveType,
            LocalDate startDate,
            LocalDate endDate,
            LeaveStatus status,
            String reason,
            UUID reviewedBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static Response from(LeaveRequest row) {
            return new Response(
                    row.getId(),
                    row.getEmployee().getId(),
                    row.getEmployee().getFirstName() + " " + row.getEmployee().getLastName(),
                    row.getLeaveType(),
                    row.getStartDate(),
                    row.getEndDate(),
                    row.getStatus(),
                    row.getReason(),
                    row.getReviewedBy(),
                    row.getCreatedAt(),
                    row.getUpdatedAt());
        }
    }
}
