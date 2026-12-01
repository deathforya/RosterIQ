package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;

public interface OperationalProcessRepository extends JpaRepository<OperationalProcess, UUID> {

    Optional<OperationalProcess> findByCode(String code);

    boolean existsByCode(String code);

    List<OperationalProcess> findByStatus(ProcessStatus status);

    @Query("""
            SELECT process FROM OperationalProcess process
            WHERE (:status IS NULL OR process.status = :status)
              AND (:search IS NULL
                   OR LOWER(process.name) LIKE LOWER(:search)
                   OR LOWER(process.code) LIKE LOWER(:search))
            """)
    Page<OperationalProcess> searchProcesses(
            @Param("status") ProcessStatus status,
            @Param("search") String search,
            Pageable pageable);
}
