package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.BrandProcessRule;

import jakarta.persistence.criteria.Predicate;

public final class RuleSpecifications {

    private RuleSpecifications() {
    }

    public static Specification<BrandProcessRule> filter(UUID brandId, Boolean active) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (brandId != null) {
                predicates.add(builder.equal(root.get("brand").get("id"), brandId));
            }
            if (active != null) {
                predicates.add(builder.equal(root.get("active"), active));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
