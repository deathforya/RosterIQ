package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.OperationalProcess;
import com.datastraw.rosteriq.entity.enums.ProcessStatus;

import jakarta.persistence.criteria.Predicate;

public final class ProcessSpecifications {

    private ProcessSpecifications() {
    }

    public static Specification<OperationalProcess> filter(ProcessStatus status, String searchPattern) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (searchPattern != null && !searchPattern.isBlank()) {
                String lowered = searchPattern.toLowerCase(Locale.ROOT);
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("name").as(String.class)), lowered),
                        builder.like(builder.lower(root.get("code").as(String.class)), lowered)));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
