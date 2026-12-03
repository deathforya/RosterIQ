package com.datastraw.rosteriq.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import com.datastraw.rosteriq.entity.Roster;
import jakarta.persistence.LockModeType;

public interface RosterRepository extends JpaRepository<Roster, UUID>, JpaSpecificationExecutor<Roster> {

    boolean existsByYearAndMonthAndBrandIdAndPodId(Integer year, Integer month, UUID brandId, UUID podId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Roster> findLockedById(UUID id);
}
