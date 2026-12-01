package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;

public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {

    List<Employee> findByPodId(UUID podId);

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByEmail(String email);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByEmail(String email);

    List<Employee> findByStatus(EmployeeStatus status);

    @EntityGraph(attributePaths = "pod")
    Page<Employee> findByPodId(UUID podId, Pageable pageable);
}
