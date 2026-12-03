package com.datastraw.rosteriq.scheduling.coverage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

import com.datastraw.rosteriq.entity.BrandProcessRule;
import com.datastraw.rosteriq.entity.CoverageRequirement;
import com.datastraw.rosteriq.entity.EmployeeAssignment;
import com.datastraw.rosteriq.entity.PublicHoliday;
import com.datastraw.rosteriq.entity.enums.HolidayPolicy;
import com.datastraw.rosteriq.entity.enums.AssignmentStatus;

/**
 * Single source of truth for translating brand-process rules, operating calendars,
 * holiday policies and day-specific coverage requirements into the set of
 * (rule, date, minimumStaff) slots that a roster must cover. Both monthly roster
 * generation and roster validation build their coverage expectations through this
 * class so the two paths can never disagree.
 */
public final class CoveragePlanner {

    private CoveragePlanner() {
    }

    public record CoverageSlot(BrandProcessRule rule, LocalDate date, int minimumStaff) {
        public com.datastraw.rosteriq.entity.Brand brand() {
            return rule.getBrand();
        }

        public com.datastraw.rosteriq.entity.OperationalProcess process() {
            return rule.getOperationalProcess();
        }
    }

    private record BrandProcess(UUID brandId, UUID processId) {}

    public static List<CoverageSlot> forPod(List<CoverageSlot> slots, List<EmployeeAssignment> assignments,
            LocalDate firstDay, LocalDate lastDay) {
        Set<BrandProcess> podProcesses = new HashSet<>();
        for (EmployeeAssignment assignment : assignments) {
            if (assignment.getStatus() == AssignmentStatus.ACTIVE
                    && !assignment.getEffectiveFrom().isAfter(lastDay)
                    && (assignment.getEffectiveTo() == null || !assignment.getEffectiveTo().isBefore(firstDay))) {
                podProcesses.add(new BrandProcess(
                        assignment.getBrand().getId(), assignment.getOperationalProcess().getId()));
            }
        }
        return slots.stream()
                .filter(slot -> podProcesses.contains(new BrandProcess(slot.brand().getId(), slot.process().getId())))
                .toList();
    }

    public static List<CoverageSlot> build(List<BrandProcessRule> rules,
            LocalDate firstDay, LocalDate lastDay,
            List<PublicHoliday> holidays, String region,
            Map<UUID, List<CoverageRequirement>> coverageByRuleId) {
        List<CoverageSlot> slots = new ArrayList<>();
        for (BrandProcessRule rule : rules) {
            if (rule == null || rule.getBrand() == null || rule.getOperationalProcess() == null) {
                continue;
            }
            if (!isActiveOnDate(rule, firstDay, lastDay)) {
                continue;
            }
            for (LocalDate date = firstDay; !date.isAfter(lastDay); date = date.plusDays(1)) {
                if (date.isBefore(rule.getEffectiveFrom())) {
                    continue;
                }
                if (rule.getEffectiveTo() != null && date.isAfter(rule.getEffectiveTo())) {
                    continue;
                }
                if (rule.getOperatingDays() == null || !rule.getOperatingDays().contains(date.getDayOfWeek())) {
                    continue;
                }
                if (isHoliday(holidays, region, date)
                        && rule.getHolidayPolicy() == HolidayPolicy.HOLIDAYS_OFF) {
                    continue;
                }
                int minimumStaff = resolveMinimum(rule, date,
                        coverageByRuleId.getOrDefault(rule.getId(), List.of()));
                slots.add(new CoverageSlot(rule, date, minimumStaff));
            }
        }
        return slots;
    }

    private static boolean isActiveOnDate(BrandProcessRule rule, LocalDate firstDay, LocalDate lastDay) {
        if (rule == null || !Boolean.TRUE.equals(rule.getActive())) {
            return false;
        }
        if (rule.getEffectiveFrom() == null) {
            return false;
        }
        return rule.getEffectiveTo() == null || !rule.getEffectiveTo().isBefore(firstDay);
    }

    public static int resolveMinimum(BrandProcessRule rule, LocalDate date, List<CoverageRequirement> requirements) {
        int minimum = rule.getDefaultMinimumStaff() == null ? 1 : rule.getDefaultMinimumStaff();
        CoverageRequirement selected = null;
        for (CoverageRequirement cr : requirements) {
            if (cr.getDayOfWeek() != date.getDayOfWeek()) {
                continue;
            }
            if (cr.getEffectiveFrom() == null || date.isBefore(cr.getEffectiveFrom())) {
                continue;
            }
            if (cr.getEffectiveTo() != null && date.isAfter(cr.getEffectiveTo())) {
                continue;
            }
            if (selected == null || (cr.getEffectiveFrom() != null && (selected.getEffectiveFrom() == null
                    || cr.getEffectiveFrom().isAfter(selected.getEffectiveFrom())))) {
                selected = cr;
            }
        }
        if (selected != null) {
            minimum = selected.getMinimumStaff();
        }
        return minimum <= 0 ? 1 : minimum;
    }

    public static boolean isHoliday(List<PublicHoliday> holidays, String region, LocalDate date) {
        if (holidays == null || date == null) {
            return false;
        }
        String normalizedRegion = normalize(region);
        for (PublicHoliday h : holidays) {
            if (h.getDate() == null || !h.getDate().equals(date)) {
                continue;
            }
            String holidayRegion = normalize(h.getRegion());
            if (holidayRegion == null) {
                return true;
            }
            if (normalizedRegion != null && holidayRegion.equals(normalizedRegion)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String region) {
        if (region == null) {
            return null;
        }
        String normalized = region.trim().toUpperCase();
        return normalized.isEmpty() ? null : normalized;
    }
}
