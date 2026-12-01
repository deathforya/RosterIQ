package com.datastraw.rosteriq.entity;

import java.time.LocalDate;
import java.util.UUID;

import com.datastraw.rosteriq.entity.enums.RosterEntryStatus;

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
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "roster_entries", indexes = {
        @Index(name = "idx_roster_entries_roster", columnList = "roster_id"),
        @Index(name = "idx_roster_entries_date", columnList = "scheduled_date"),
        @Index(name = "idx_roster_entries_employee", columnList = "employee_id"),
        @Index(name = "idx_roster_entries_brand_process", columnList = "brand_id, operational_process_id")
})
public class RosterEntry extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roster_id", nullable = false, foreignKey = @ForeignKey(name = "fk_roster_entries_roster"))
    private Roster roster;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, foreignKey = @ForeignKey(name = "fk_roster_entries_employee"))
    private Employee employee;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false, foreignKey = @ForeignKey(name = "fk_roster_entries_brand"))
    private Brand brand;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_process_id", nullable = false, foreignKey = @ForeignKey(name = "fk_roster_entries_process"))
    private OperationalProcess operationalProcess;

    @NotNull
    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RosterEntryStatus status = RosterEntryStatus.SCHEDULED;
}
