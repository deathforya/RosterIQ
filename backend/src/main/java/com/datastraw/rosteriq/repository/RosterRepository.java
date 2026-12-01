package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.Roster;
import com.datastraw.rosteriq.entity.enums.RosterStatus;

public interface RosterRepository extends JpaRepository<Roster, UUID> {
    List<Roster> findByYearAndMonthAndBrandId(Integer year, Integer month, UUID brandId);
    List<Roster> findByYearAndMonthAndPodId(Integer year, Integer month, UUID podId);
    List<Roster> findByYearAndMonth(Integer year, Integer month);

    @Query("""
            SELECT r FROM Roster r
            WHERE (:month IS NULL OR r.month = :month)
              AND (:year IS NULL OR r.year = :year)
              AND (:brandId IS NULL OR r.brand.id = :brandId)
              AND (:podId IS NULL OR r.pod.id = :podId)
              AND (:status IS NULL OR r.status = :status)
            """)
    Page<Roster> search(@Param("month") Integer month,
            @Param("year") Integer year,
            @Param("brandId") UUID brandId,
            @Param("podId") UUID podId,
            @Param("status") RosterStatus status,
            Pageable pageable);
}
