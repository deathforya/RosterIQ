package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;

import jakarta.persistence.criteria.Predicate;

public final class AssignmentSpecifications {

    private AssignmentSpecifications() {
    }

    public static Specification<EmployeeAssignment> filter(UUID employeeId, UUID brandId, AssignmentStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (employeeId != null) {
                predicates.add(builder.equal(root.get("employee").get("id"), employeeId));
            }
            if (brandId != null) {
                predicates.add(builder.equal(root.get("brand").get("id"), brandId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
