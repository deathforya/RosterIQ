package com.datastraw.rosteriq.entity;

import java.time.LocalDate;
import java.util.UUID;

import com.datastraw.rosteriq.entity.enums.AssignmentStatus;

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
import jakarta.validation.constraints.Max;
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
        name = "employee_assignments",
        indexes = {
            @Index(name = "idx_assignments_employee_from", columnList = "employee_id, effective_from"),
            @Index(name = "idx_assignments_brand_process", columnList = "brand_id, operational_process_id"),
            @Index(name = "idx_assignments_brand_id", columnList = "brand_id"),
            @Index(name = "idx_assignments_process_id", columnList = "operational_process_id"),
            @Index(name = "idx_assignments_status", columnList = "status")
        })
public class EmployeeAssignment extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assignments_employee"))
    private Employee employee;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assignments_brand"))
    private Brand brand;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_process_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assignments_process"))
    private OperationalProcess operationalProcess;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @NotNull
    @Min(1)
    @Max(100)
    @Column(name = "allocation_percentage", nullable = false)
    private Integer allocationPercentage;

    @NotNull
    @Column(name = "primary_assignment", nullable = false)
    private Boolean primaryAssignment;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AssignmentStatus status;

    @AssertTrue(message = "Effective end date must be on or after effective start date")
    public boolean isEffectivePeriodValid() {
        return effectiveTo == null || effectiveFrom == null || !effectiveTo.isBefore(effectiveFrom);
    }
}
