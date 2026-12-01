package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.Pod;

public interface PodRepository extends JpaRepository<Pod, UUID> {

    Optional<Pod> findByName(String name);

    boolean existsByName(String name);

    List<Pod> findByLeadId(UUID leadId);

    List<Pod> findByLeadIsNull();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "lead")
    @Query("""
            SELECT pod FROM Pod pod
            WHERE (:search IS NULL OR LOWER(pod.name) LIKE LOWER(:search))
            """)
    Page<Pod> searchPods(@Param("search") String search, Pageable pageable);
}
