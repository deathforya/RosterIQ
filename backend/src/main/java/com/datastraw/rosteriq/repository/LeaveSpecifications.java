package com.datastraw.rosteriq.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.LeaveRequest;
import com.datastraw.rosteriq.entity.enums.LeaveStatus;

import jakarta.persistence.criteria.Predicate;

public final class LeaveSpecifications {

    private LeaveSpecifications() {
    }

    public static Specification<LeaveRequest> filter(UUID employeeId, LeaveStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (employeeId != null) {
                predicates.add(builder.equal(root.get("employee").get("id"), employeeId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
