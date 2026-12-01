package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.PublicHoliday;

import jakarta.persistence.criteria.Predicate;

public final class HolidaySpecifications {

    private HolidaySpecifications() {
    }

    public static Specification<PublicHoliday> filter(LocalDate fromDate, LocalDate toDate, String region) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (fromDate != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("date"), fromDate));
            }
            if (toDate != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("date"), toDate));
            }
            if (region != null && !region.isBlank()) {
                predicates.add(builder.equal(root.get("region"), region));
            }
            return predicates.isEmpty() ? builder.conjunction() : builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
