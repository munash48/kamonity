package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "meters", indexes = {
    @Index(name = "idx_meters_owner", columnList = "owner_id"),
    @Index(name = "idx_meters_utility_number", columnList = "utility,meter_number"),
    @Index(name = "idx_meters_status", columnList = "status")
})
public class Meter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "space_kind", nullable = false, length = 20)
    private String spaceKind;  // LAND, BUILDING, ROOM

    @Column(name = "space_id", nullable = false)
    private Long spaceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "utility", nullable = false, length = 20)
    private UtilityType utility;

    @Column(name = "meter_number", nullable = false, length = 100)
    private String meterNumber;

    @Column(name = "provider", length = 200)
    private String provider;

    @Column(name = "mode", nullable = false, length = 20)
    private BillingMode mode;

    @Column(name = "split_rule")
    private String splitRule;

    @Column(name = "unit", length = 20)
    private String unit;

    @Column(name = "tariff_id")
    private Long tariffId;

    @Column(name = "opening_reading")
    private Double openingReading;

    @Column(name = "opening_reading_date")
    private Instant openingReadingDate;

    @Column(name = "status", length = 30)
    private MeterStatus status = MeterStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    protected Meter() {}

    public Meter(User owner, String spaceKind, Long spaceId, UtilityType utility,
                 String meterNumber, String unit, BillingMode mode,
                 Double openingReading, Instant openingReadingDate) {
        this.owner = owner;
        this.spaceKind = spaceKind;
        this.spaceId = spaceId;
        this.utility = utility;
        this.meterNumber = meterNumber;
        this.unit = unit;
        this.mode = mode;
        this.openingReading = openingReading;
        this.openingReadingDate = openingReadingDate;
    }

    public enum UtilityType {
        ELECTRICITY, WATER
    }

    public enum BillingMode {
        SUBMETER, DIRECT, SHARED
    }

    public enum MeterStatus {
        ACTIVE, DISCONNECTED, REPLACED
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public String getSpaceKind() { return spaceKind; }
    public Long getSpaceId() { return spaceId; }
    public UtilityType getUtility() { return utility; }
    public String getMeterNumber() { return meterNumber; }
    public String getProvider() { return provider; }
    public BillingMode getMode() { return mode; }
    public String getSplitRule() { return splitRule; }
    public String getUnit() { return unit; }
    public Long getTariffId() { return tariffId; }
    public Double getOpeningReading() { return openingReading; }
    public Instant getOpeningReadingDate() { return openingReadingDate; }
    public MeterStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setProvider(String provider) { this.provider = provider; }
    public void setSplitRule(String splitRule) { this.splitRule = splitRule; }
    public void setTariffId(Long tariffId) { this.tariffId = tariffId; }
    public void setStatus(MeterStatus status) { this.status = status; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}