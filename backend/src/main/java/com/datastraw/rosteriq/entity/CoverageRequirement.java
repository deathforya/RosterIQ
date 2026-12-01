package com.datastraw.rosteriq.entity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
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
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "coverage_requirements",
        indexes = {
            @Index(name = "idx_coverage_rule_day", columnList = "brand_process_rule_id, day_of_week"),
            @Index(name = "idx_coverage_rule_id", columnList = "brand_process_rule_id")
        })
public class CoverageRequirement extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_process_rule_id", nullable = false, foreignKey = @ForeignKey(name = "fk_coverage_rule"))
    private BrandProcessRule brandProcessRule;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @NotNull
    @Min(1)
    @Column(name = "minimum_staff", nullable = false)
    private Integer minimumStaff;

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
