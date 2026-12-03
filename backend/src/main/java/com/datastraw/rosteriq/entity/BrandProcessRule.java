package com.datastraw.rosteriq.entity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.datastraw.rosteriq.entity.enums.HolidayPolicy;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "brand_process_rules",
        indexes = {
            @Index(name = "idx_rules_brand_process", columnList = "brand_id, operational_process_id"),
            @Index(name = "idx_rules_brand_id", columnList = "brand_id"),
            @Index(name = "idx_rules_process_id", columnList = "operational_process_id"),
            @Index(name = "idx_rules_active", columnList = "active")
        })
public class BrandProcessRule extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rules_brand"))
    private Brand brand;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_process_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rules_process"))
    private OperationalProcess operationalProcess;

    @NotEmpty
    @ElementCollection(fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 100)
    @CollectionTable(
            name = "brand_process_operating_days",
            joinColumns = @JoinColumn(name = "brand_process_rule_id"),
            foreignKey = @ForeignKey(name = "fk_operating_days_rule"))
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private Set<DayOfWeek> operatingDays = new HashSet<>();

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "holiday_policy", nullable = false, length = 40)
    private HolidayPolicy holidayPolicy;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active;

    @NotNull
    @Min(1)
    @Column(name = "default_minimum_staff", nullable = false)
    private Integer defaultMinimumStaff;

    @Column(name = "shift_start")
    private LocalTime shiftStart;

    @Column(name = "shift_end")
    private LocalTime shiftEnd;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @AssertTrue(message = "Effective end date must be on or after effective start date")
    public boolean isEffectivePeriodValid() {
        return effectiveTo == null || effectiveFrom == null || !effectiveTo.isBefore(effectiveFrom);
    }
}
