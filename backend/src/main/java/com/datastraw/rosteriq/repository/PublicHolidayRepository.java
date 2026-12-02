package com.datastraw.rosteriq.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.PublicHoliday;

public interface PublicHolidayRepository extends JpaRepository<PublicHoliday, UUID>, JpaSpecificationExecutor<PublicHoliday> {

    Optional<PublicHoliday> findByDateAndRegion(LocalDate date, String region);

    List<PublicHoliday> findByDate(LocalDate date);

    List<PublicHoliday> findByDateBetween(LocalDate firstDay, LocalDate lastDay);

    List<PublicHoliday> findByRegionAndDateBetween(String region, LocalDate fromDate, LocalDate toDate);
}
