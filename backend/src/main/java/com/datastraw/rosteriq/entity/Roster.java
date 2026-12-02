package com.datastraw.rosteriq.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.datastraw.rosteriq.entity.enums.RosterStatus;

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
@Table(name = "rosters", indexes = {
        @Index(name = "idx_rosters_period", columnList = "roster_year, roster_month"),
        @Index(name = "idx_rosters_status", columnList = "status"),
        @Index(name = "idx_rosters_brand", columnList = "brand_id"),
        @Index(name = "idx_rosters_pod", columnList = "pod_id")
})
public class Roster extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @Min(1)
    @Max(12)
    @Column(name = "roster_month", nullable = false)
    private Integer month;

    @NotNull
    @Column(name = "roster_year", nullable = false)
    private Integer year;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id", foreignKey = @ForeignKey(name = "fk_rosters_brand"))
    private Brand brand;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pod_id", foreignKey = @ForeignKey(name = "fk_rosters_pod"))
    private Pod pod;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RosterStatus status;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "region", length = 64)
    private String region;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "total_entries", nullable = false)
    private Integer totalEntries = 0;

    @Column(name = "uncovered_count", nullable = false)
    private Integer uncoveredCount = 0;

    @Column(name = "issue_count", nullable = false)
    private Integer issueCount = 0;
}
