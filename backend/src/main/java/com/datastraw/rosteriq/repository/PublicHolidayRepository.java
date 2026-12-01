package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.datastraw.rosteriq.entity.PublicHoliday;

public interface PublicHolidayRepository extends JpaRepository<PublicHoliday, UUID> {

    Optional<PublicHoliday> findByDateAndRegion(LocalDate date, String region);

    List<PublicHoliday> findByDate(LocalDate date);

    List<PublicHoliday> findByRegionAndDateBetween(String region, LocalDate fromDate, LocalDate toDate);

    @Query("""
            SELECT holiday FROM PublicHoliday holiday
            WHERE holiday.date >= COALESCE(:fromDate, holiday.date)
              AND holiday.date <= COALESCE(:toDate, holiday.date)
              AND (:region IS NULL OR holiday.region = :region)
            """)
    Page<PublicHoliday> searchHolidays(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("region") String region,
            Pageable pageable);
}
