package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.enums.BrandStatus;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    Optional<Brand> findByName(String name);

    boolean existsByName(String name);

    List<Brand> findByStatus(BrandStatus status);

    @Query("""
            SELECT brand FROM Brand brand
            WHERE (:status IS NULL OR brand.status = :status)
              AND (:search IS NULL OR LOWER(brand.name) LIKE LOWER(:search))
            """)
    Page<Brand> searchBrands(
            @Param("status") BrandStatus status,
            @Param("search") String search,
            Pageable pageable);
}
