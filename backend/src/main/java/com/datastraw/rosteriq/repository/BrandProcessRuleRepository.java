package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.BrandProcessRule;

public interface BrandProcessRuleRepository extends JpaRepository<BrandProcessRule, UUID> {

    @EntityGraph(attributePaths = {"brand", "operationalProcess"})
    List<BrandProcessRule> findByBrandId(UUID brandId);

    @EntityGraph(attributePaths = {"brand", "operationalProcess"})
    List<BrandProcessRule> findByBrandIdAndOperationalProcessId(UUID brandId, UUID operationalProcessId);

    @EntityGraph(attributePaths = {"brand", "operationalProcess"})
    @Query("""
            SELECT rule FROM BrandProcessRule rule
            WHERE rule.brand.id = :brandId
              AND rule.operationalProcess.id = :operationalProcessId
              AND rule.active = true
              AND rule.effectiveFrom <= :asOfDate
              AND (rule.effectiveTo IS NULL OR rule.effectiveTo >= :asOfDate)
            """)
    Optional<BrandProcessRule> findActiveRuleOnDate(
            @Param("brandId") UUID brandId,
            @Param("operationalProcessId") UUID operationalProcessId,
            @Param("asOfDate") LocalDate asOfDate);

    @EntityGraph(attributePaths = {"brand", "operationalProcess"})
    @Query("""
            SELECT rule FROM BrandProcessRule rule
            WHERE (:brandId IS NULL OR rule.brand.id = :brandId)
              AND (:active IS NULL OR rule.active = :active)
            """)
    Page<BrandProcessRule> searchRules(
            @Param("brandId") UUID brandId,
            @Param("active") Boolean active,
            Pageable pageable);
}
