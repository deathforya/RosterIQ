package com.datastraw.rosteriq.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.datastraw.rosteriq.entity.Roster;

public interface RosterRepository extends JpaRepository<Roster, UUID>, JpaSpecificationExecutor<Roster> {

    List<Roster> findByYearAndMonthAndBrandId(Integer year, Integer month, UUID brandId);

    List<Roster> findByYearAndMonthAndPodId(Integer year, Integer month, UUID podId);

    List<Roster> findByYearAndMonth(Integer year, Integer month);
}
