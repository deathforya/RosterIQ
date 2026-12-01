package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;

import jakarta.persistence.criteria.Predicate;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> filter(EmployeeStatus status, UUID podId, String searchPattern) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (podId != null) {
                predicates.add(builder.equal(root.get("pod").get("id"), podId));
            }
            if (searchPattern != null && !searchPattern.isBlank()) {
                String lowered = searchPattern.toLowerCase(Locale.ROOT);
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("firstName").as(String.class)), lowered),
                        builder.like(builder.lower(root.get("lastName").as(String.class)), lowered),
                        builder.like(builder.lower(root.get("employeeCode").as(String.class)), lowered)));
            }

            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
