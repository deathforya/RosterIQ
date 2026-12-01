package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;

public interface EmployeeAssignmentRepository extends JpaRepository<EmployeeAssignment, UUID> {

    @Query("""
            select count(a) > 0 from EmployeeAssignment a
            where a.employee.id = :employeeId and a.brand.id = :brandId
              and a.operationalProcess.id = :processId and a.id <> :excluded
              and a.status = com.datastraw.rosteriq.entity.enums.AssignmentStatus.ACTIVE
              and a.effectiveFrom <= coalesce(:endDate, a.effectiveFrom)
              and (a.effectiveTo is null or a.effectiveTo >= :startDate)
            """)
    boolean overlapsActive(UUID employeeId, UUID brandId, UUID processId, UUID excluded,
            LocalDate startDate, LocalDate endDate);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    @Query("""
            select a from EmployeeAssignment a
            where a.status = com.datastraw.rosteriq.entity.enums.AssignmentStatus.ACTIVE
              and a.effectiveFrom <= :date and (a.effectiveTo is null or a.effectiveTo >= :date)
            """)
    Page<EmployeeAssignment> findActiveOnDate(LocalDate date, Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    List<EmployeeAssignment> findByEmployeeId(UUID employeeId);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    List<EmployeeAssignment> findByBrandId(UUID brandId);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    List<EmployeeAssignment> findByBrandIdAndOperationalProcessId(UUID brandId, UUID operationalProcessId);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    @Query("""
            SELECT assignment FROM EmployeeAssignment assignment
            WHERE assignment.employee.id = :employeeId
              AND assignment.status = :status
              AND assignment.effectiveFrom <= :asOfDate
              AND (assignment.effectiveTo IS NULL OR assignment.effectiveTo >= :asOfDate)
            """)
    List<EmployeeAssignment> findActiveAssignmentsOnDate(
            @Param("employeeId") UUID employeeId,
            @Param("status") AssignmentStatus status,
            @Param("asOfDate") LocalDate asOfDate);

    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    @Query("""
            SELECT assignment FROM EmployeeAssignment assignment
            WHERE (:employeeId IS NULL OR assignment.employee.id = :employeeId)
              AND (:brandId IS NULL OR assignment.brand.id = :brandId)
              AND (:status IS NULL OR assignment.status = :status)
            """)
    Page<EmployeeAssignment> searchAssignments(
            @Param("employeeId") UUID employeeId,
            @Param("brandId") UUID brandId,
            @Param("status") AssignmentStatus status,
            Pageable pageable);

    Optional<EmployeeAssignment>
            findByEmployeeIdAndBrandIdAndOperationalProcessIdAndStatusAndEffectiveFromAndEffectiveTo(
                    UUID employeeId, UUID brandId, UUID operationalProcessId,
                    AssignmentStatus status, LocalDate effectiveFrom, LocalDate effectiveTo);
}
