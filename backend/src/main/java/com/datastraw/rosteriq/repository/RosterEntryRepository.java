package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.datastraw.rosteriq.entity.RosterEntry;

public interface RosterEntryRepository extends JpaRepository<RosterEntry, UUID> {
    @EntityGraph(attributePaths = {"employee", "brand", "operationalProcess"})
    List<RosterEntry> findByRosterId(UUID rosterId);
    Page<RosterEntry> findByRosterId(UUID rosterId, Pageable pageable);
}
