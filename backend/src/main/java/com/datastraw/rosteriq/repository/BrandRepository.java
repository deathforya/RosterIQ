package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.Brand;
import com.datastraw.rosteriq.entity.enums.BrandStatus;

public interface BrandRepository extends JpaRepository<Brand, UUID>, JpaSpecificationExecutor<Brand> {

    Optional<Brand> findByName(String name);

    boolean existsByName(String name);

    List<Brand> findByStatus(BrandStatus status);
}
