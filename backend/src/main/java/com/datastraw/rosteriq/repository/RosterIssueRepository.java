package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.datastraw.rosteriq.entity.RosterIssue;

public interface RosterIssueRepository extends JpaRepository<RosterIssue, UUID> {
    List<RosterIssue> findByRosterId(UUID rosterId);
}
