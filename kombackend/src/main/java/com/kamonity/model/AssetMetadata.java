package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "asset_metadata", indexes = {
    @Index(name = "idx_asset_metadata_asset", columnList = "asset_id")
})
public class AssetMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(name = "manufacturer")
    private String manufacturer;

    @Column(name = "model")
    private String model;

    @Column(name = "warranty_period_months")
    private Integer warrantyPeriodMonths;

    @Column(name = "warranty_expiry_date")
    private java.time.LocalDate warrantyExpiryDate;

    @Column(name = "maintenance_schedule", columnDefinition = "TEXT")
    private String maintenanceSchedule;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected AssetMetadata() {}

    public AssetMetadata(Asset asset) {
        this.asset = asset;
    }

    public Long getId() { return id; }
    public Asset getAsset() { return asset; }
    public String getManufacturer() { return manufacturer; }
    public String getModel() { return model; }
    public Integer getWarrantyPeriodMonths() { return warrantyPeriodMonths; }
    public java.time.LocalDate getWarrantyExpiryDate() { return warrantyExpiryDate; }
    public String getMaintenanceSchedule() { return maintenanceSchedule; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public void setModel(String model) { this.model = model; }
    public void setWarrantyPeriodMonths(Integer warrantyPeriodMonths) { this.warrantyPeriodMonths = warrantyPeriodMonths; }
    public void setWarrantyExpiryDate(java.time.LocalDate warrantyExpiryDate) { this.warrantyExpiryDate = warrantyExpiryDate; }
    public void setMaintenanceSchedule(String maintenanceSchedule) { this.maintenanceSchedule = maintenanceSchedule; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}