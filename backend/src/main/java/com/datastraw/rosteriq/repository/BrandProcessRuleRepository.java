package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.BrandProcessRule;

public interface BrandProcessRuleRepository extends JpaRepository<BrandProcessRule, UUID>, JpaSpecificationExecutor<BrandProcessRule> {

    @EntityGraph(attributePaths = {"brand", "operationalProcess"})
    List<BrandProcessRule> findByBrandId(UUID brandId);

    @EntityGraph(attributePaths = {"operatingDays", "brand", "operationalProcess"})
    @Query("""
            select r from BrandProcessRule r where r.active = true
              and r.effectiveFrom <= :lastDay and (r.effectiveTo is null or r.effectiveTo >= :firstDay)
              and (:allBrands = true or r.brand.id in :brandIds)
            """)
    List<BrandProcessRule> findActiveForValidation(boolean allBrands, Set<UUID> brandIds,
            LocalDate firstDay, LocalDate lastDay);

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
}
