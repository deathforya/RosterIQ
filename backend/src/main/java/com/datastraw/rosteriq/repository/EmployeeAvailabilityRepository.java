package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.datastraw.rosteriq.entity.EmployeeAvailability;

public interface EmployeeAvailabilityRepository extends JpaRepository<EmployeeAvailability, UUID> {

    @EntityGraph(attributePaths = "employee")
    org.springframework.data.domain.Page<EmployeeAvailability> findByEmployeeId(UUID employeeId, org.springframework.data.domain.Pageable page);

    @EntityGraph(attributePaths = "employee")
    Optional<EmployeeAvailability> findByEmployeeIdAndDate(UUID employeeId, LocalDate date);

    boolean existsByEmployeeIdAndDate(UUID employeeId, LocalDate date);

    @EntityGraph(attributePaths = "employee")
    List<EmployeeAvailability> findByEmployeeId(UUID employeeId);

    List<EmployeeAvailability> findByDate(LocalDate date);

    List<EmployeeAvailability> findByEmployeeIdInAndDateBetween(Set<UUID> employeeIds,
            LocalDate firstDay, LocalDate lastDay);
}
