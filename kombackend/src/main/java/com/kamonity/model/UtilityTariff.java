package com.kamonity.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "utility_tariffs", indexes = {
    @Index(name = "idx_tariffs_utility", columnList = "utility"),
    @Index(name = "idx_tariffs_effective", columnList = "effective_from")
})
public class UtilityTariff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "utility", nullable = false, length = 20)
    private Meter.UtilityType utility;

    @Column(name = "rate_per_unit", nullable = false)
    private Double ratePerUnit;

    @Column(name = "tiers_json", columnDefinition = "TEXT")
    private String tiersJson;

    @Column(name = "fixed_charge")
    private Double fixedCharge = 0.0;

    @Column(name = "tax_percent")
    private Double taxPercent = 0.0;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "created_at", nullable = false, updatable = false)
    private java.time.Instant createdAt = java.time.Instant.now();

    protected UtilityTariff() {}

    public UtilityTariff(Meter.UtilityType utility, Double ratePerUnit, LocalDate effectiveFrom) {
        this.utility = utility;
        this.ratePerUnit = ratePerUnit;
        this.effectiveFrom = effectiveFrom;
    }

    public Long getId() { return id; }
    public Meter.UtilityType getUtility() { return utility; }
    public Double getRatePerUnit() { return ratePerUnit; }
    public String getTiersJson() { return tiersJson; }
    public Double getFixedCharge() { return fixedCharge; }
    public Double getTaxPercent() { return taxPercent; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public java.time.Instant getCreatedAt() { return createdAt; }

    public void setTiersJson(String tiersJson) { this.tiersJson = tiersJson; }
    public void setFixedCharge(Double fixedCharge) { this.fixedCharge = fixedCharge; }
    public void setTaxPercent(Double taxPercent) { this.taxPercent = taxPercent; }
}