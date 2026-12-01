package com.datastraw.rosteriq.repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.datastraw.rosteriq.entity.CoverageRequirement;

public interface CoverageRequirementRepository extends JpaRepository<CoverageRequirement, UUID> {

    @EntityGraph(attributePaths = "brandProcessRule")
    List<CoverageRequirement> findByBrandProcessRuleId(UUID brandProcessRuleId);

    @EntityGraph(attributePaths = "brandProcessRule")
    List<CoverageRequirement> findByBrandProcessRuleIdAndDayOfWeek(UUID brandProcessRuleId, DayOfWeek dayOfWeek);

    @EntityGraph(attributePaths = "brandProcessRule")
    Page<CoverageRequirement> findByBrandProcessRuleId(UUID brandProcessRuleId, Pageable pageable);
}
