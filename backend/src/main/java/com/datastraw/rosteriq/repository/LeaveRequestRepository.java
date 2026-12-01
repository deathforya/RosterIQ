package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID> {

    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByEmployeeId(UUID employeeId);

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

    @EntityGraph(attributePaths = "employee")
    @Query("""
            SELECT leaveRequest FROM LeaveRequest leaveRequest
            WHERE (:employeeId IS NULL OR leaveRequest.employee.id = :employeeId)
              AND (:status IS NULL OR leaveRequest.status = :status)
            """)
    Page<LeaveRequest> searchLeaves(
            @Param("employeeId") UUID employeeId,
            @Param("status") LeaveStatus status,
            Pageable pageable);
}
