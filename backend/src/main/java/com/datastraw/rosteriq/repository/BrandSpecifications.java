package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.enums.BrandStatus;

import jakarta.persistence.criteria.Predicate;

public final class BrandSpecifications {

    private BrandSpecifications() {
    }

    public static Specification<Brand> filter(BrandStatus status, String searchPattern) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (searchPattern != null && !searchPattern.isBlank()) {
                predicates.add(builder.like(builder.lower(root.get("name").as(String.class)),
                        searchPattern.toLowerCase(Locale.ROOT)));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
