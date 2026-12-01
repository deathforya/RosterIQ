package com.datastraw.rosteriq.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.datastraw.rosteriq.entity.Pod;

public final class PodSpecifications {

    private PodSpecifications() {
    }

    public static Specification<Pod> filter(String searchPattern) {
        return (root, query, builder) -> searchPattern == null || searchPattern.isBlank()
                ? builder.conjunction()
                : builder.like(builder.lower(root.get("name").as(String.class)),
                        searchPattern.toLowerCase(Locale.ROOT));
    }
}
