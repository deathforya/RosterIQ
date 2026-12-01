package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;

public interface OperationalProcessRepository extends JpaRepository<OperationalProcess, UUID>, JpaSpecificationExecutor<OperationalProcess> {

    Optional<OperationalProcess> findByCode(String code);

    boolean existsByCode(String code);

    List<OperationalProcess> findByStatus(ProcessStatus status);
}
