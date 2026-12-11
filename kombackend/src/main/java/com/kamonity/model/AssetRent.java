package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "asset_rents", indexes = {
    @Index(name = "idx_asset_rents_asset", columnList = "asset_id"),
    @Index(name = "idx_asset_rents_tenant", columnList = "tenant_id"),
    @Index(name = "idx_asset_rents_status", columnList = "status")
})
public class AssetRent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "monthly_rent")
    private Double monthlyRent;

    @Column(name = "security_deposit")
    private Double securityDeposit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 25)
    private AssetRentStatus status = AssetRentStatus.ACTIVE;

    @Column(name = "agreement_url", length = 500)
    private String agreementUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected AssetRent() {}

    public AssetRent(Asset asset, User tenant, LocalDate startDate, LocalDate endDate,
                     Double monthlyRent, Double securityDeposit) {
        this.asset = asset;
        this.tenant = tenant;
        this.startDate = startDate;
        this.endDate = endDate;
        this.monthlyRent = monthlyRent;
        this.securityDeposit = securityDeposit;
    }

    public enum AssetRentStatus {
        ACTIVE, ENDED, TERMINATED
    }

    public Long getId() { return id; }
    public Asset getAsset() { return asset; }
    public User getTenant() { return tenant; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Double getMonthlyRent() { return monthlyRent; }
    public Double getSecurityDeposit() { return securityDeposit; }
    public AssetRentStatus getStatus() { return status; }
    public String getAgreementUrl() { return agreementUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(AssetRentStatus status) { this.status = status; }
    public void setAgreementUrl(String agreementUrl) { this.agreementUrl = agreementUrl; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}