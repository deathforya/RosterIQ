package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID>, JpaSpecificationExecutor<LeaveRequest> {

    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByEmployeeId(UUID employeeId);

    @Query("""
            select l from LeaveRequest l where l.employee.id in :employeeIds
              and l.status = com.datastraw.rosteriq.entity.enums.LeaveStatus.APPROVED
              and l.startDate <= :lastDay and l.endDate >= :firstDay
            """)
    List<LeaveRequest> findForValidation(Set<UUID> employeeIds, LocalDate firstDay, LocalDate lastDay);

    @EntityGraph(attributePaths = "employee")
    Page<LeaveRequest> findByStatus(LeaveStatus status, Pageable pageable);

    @Query("""
            SELECT leaveRequest FROM LeaveRequest leaveRequest
            WHERE leaveRequest.employee.id = :employeeId
              AND leaveRequest.status = :status
              AND leaveRequest.startDate <= :asOfDate
              AND leaveRequest.endDate >= :asOfDate
            """)
    List<LeaveRequest> findApprovedLeavesOnDate(
            @Param("employeeId") UUID employeeId,
            @Param("status") LeaveStatus status,
            @Param("asOfDate") LocalDate asOfDate);

    @Query("""
            SELECT leaveRequest FROM LeaveRequest leaveRequest
            WHERE leaveRequest.employee.id = :employeeId
              AND leaveRequest.status = :status
              AND leaveRequest.startDate <= :endDate
              AND leaveRequest.endDate >= :startDate
            """)
    List<LeaveRequest> findApprovedLeavesOverlappingRange(
            @Param("employeeId") UUID employeeId,
            @Param("status") LeaveStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
