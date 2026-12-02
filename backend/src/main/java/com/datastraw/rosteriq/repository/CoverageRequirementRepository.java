package com.datastraw.rosteriq.repository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.datastraw.rosteriq.entity.CoverageRequirement;

public interface CoverageRequirementRepository extends JpaRepository<CoverageRequirement, UUID> {

    @EntityGraph(attributePaths = "brandProcessRule")
    List<CoverageRequirement> findByBrandProcessRuleId(UUID brandProcessRuleId);

    @Query("""
            select c from CoverageRequirement c where c.brandProcessRule.id in :ruleIds
              and c.effectiveFrom <= :lastDay and (c.effectiveTo is null or c.effectiveTo >= :firstDay)
            """)
    List<CoverageRequirement> findForValidation(Set<UUID> ruleIds, LocalDate firstDay, LocalDate lastDay);

    @EntityGraph(attributePaths = "brandProcessRule")
    List<CoverageRequirement> findByBrandProcessRuleIdAndDayOfWeek(UUID brandProcessRuleId, DayOfWeek dayOfWeek);

    @EntityGraph(attributePaths = "brandProcessRule")
    Page<CoverageRequirement> findByBrandProcessRuleId(UUID brandProcessRuleId, Pageable pageable);
}
