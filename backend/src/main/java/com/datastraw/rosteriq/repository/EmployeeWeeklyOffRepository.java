package com.datastraw.rosteriq.repository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.EmployeeWeeklyOff;

public interface EmployeeWeeklyOffRepository extends JpaRepository<EmployeeWeeklyOff, UUID> {

    @EntityGraph(attributePaths = "employee")
    org.springframework.data.domain.Page<EmployeeWeeklyOff> findByEmployeeId(UUID employeeId, org.springframework.data.domain.Pageable page);

    @EntityGraph(attributePaths = "employee")
    List<EmployeeWeeklyOff> findByEmployeeId(UUID employeeId);

    @EntityGraph(attributePaths = "employee")
    @Query("""
            SELECT weeklyOff FROM EmployeeWeeklyOff weeklyOff
            WHERE weeklyOff.employee.id = :employeeId
              AND weeklyOff.dayOfWeek = :dayOfWeek
              AND weeklyOff.active = true
              AND weeklyOff.effectiveFrom <= :asOfDate
              AND (weeklyOff.effectiveTo IS NULL OR weeklyOff.effectiveTo >= :asOfDate)
            """)
    Optional<EmployeeWeeklyOff> findActiveWeeklyOffOnDate(
            @Param("employeeId") UUID employeeId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("asOfDate") LocalDate asOfDate);

    @Query("""
            SELECT weeklyOff FROM EmployeeWeeklyOff weeklyOff
            WHERE weeklyOff.employee.id = :employeeId
              AND weeklyOff.dayOfWeek = :dayOfWeek
              AND weeklyOff.active = true
              AND weeklyOff.effectiveFrom <= coalesce(:effectiveToBound, weeklyOff.effectiveFrom)
              AND (weeklyOff.effectiveTo IS NULL OR weeklyOff.effectiveTo >= :effectiveFrom)
            """)
    List<EmployeeWeeklyOff> findOverlappingActivePeriods(
            @Param("employeeId") UUID employeeId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("effectiveFrom") LocalDate effectiveFrom,
            @Param("effectiveToBound") LocalDate effectiveToBound);
}
