package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.Pod;

public interface PodRepository extends JpaRepository<Pod, UUID>, JpaSpecificationExecutor<Pod> {

    Optional<Pod> findByName(String name);

    boolean existsByName(String name);

    List<Pod> findByLeadId(UUID leadId);

    List<Pod> findByLeadIsNull();
}
