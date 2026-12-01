package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.enums.RosterStatus;

import jakarta.persistence.criteria.Predicate;

public final class RosterSpecifications {

    private RosterSpecifications() {
    }

    public static Specification<Roster> filter(Integer month, Integer year, UUID brandId, UUID podId, RosterStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (month != null) {
                predicates.add(builder.equal(root.get("month"), month));
            }
            if (year != null) {
                predicates.add(builder.equal(root.get("year"), year));
            }
            if (brandId != null) {
                predicates.add(builder.equal(root.get("brand").get("id"), brandId));
            }
            if (podId != null) {
                predicates.add(builder.equal(root.get("pod").get("id"), podId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
