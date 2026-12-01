package com.datastraw.rosteriq.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "public_holidays",
        indexes = {
            @Index(name = "idx_holiday_date", columnList = "holiday_date"),
            @Index(name = "idx_holiday_region_date", columnList = "region, holiday_date")
        })
public class PublicHoliday extends AbstractAuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotBlank
    @Size(max = 150)
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @NotNull
    @Column(name = "holiday_date", nullable = false)
    private LocalDate date;

    @Size(max = 100)
    @Column(name = "region", length = 100)
    private String region;

    @Size(max = 500)
    @Column(name = "description", length = 500)
    private String description;
}
