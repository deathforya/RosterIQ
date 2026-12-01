package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    List<Employee> findByPodId(UUID podId);

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByEmail(String email);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByEmail(String email);

    List<Employee> findByStatus(EmployeeStatus status);

    @EntityGraph(attributePaths = "pod")
    Page<Employee> findByPodId(UUID podId, Pageable pageable);

    @EntityGraph(attributePaths = "pod")
    @Query("""
            SELECT employee FROM Employee employee
            WHERE (:status IS NULL OR employee.status = :status)
              AND (:podId IS NULL OR employee.pod.id = :podId)
              AND (:search IS NULL
                   OR LOWER(employee.firstName) LIKE LOWER(:search)
                   OR LOWER(employee.lastName) LIKE LOWER(:search)
                   OR LOWER(employee.employeeCode) LIKE LOWER(:search))
            """)
    Page<Employee> searchEmployees(
            @Param("status") EmployeeStatus status,
            @Param("podId") UUID podId,
            @Param("search") String search,
            Pageable pageable);
}
