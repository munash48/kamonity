package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assets", indexes = {
    @Index(name = "idx_assets_owner", columnList = "owner_id"),
    @Index(name = "idx_assets_status", columnList = "status"),
    @Index(name = "idx_assets_category", columnList = "category")
})
public class Asset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "asset_tag", nullable = false, unique = true, length = 100)
    private String assetTag;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "category", length = 50)
    private String category;

    @Column(name = "location")
    private String location;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Column(name = "purchase_date")
    private java.time.LocalDate purchaseDate;

    @Column(name = "purchase_price")
    private Double purchasePrice;

    @Column(name = "status", length = 30)
    private String status = "ACTIVE";

    @Column(name = "assigned_to_id")
    private Long assignedToId;

    @Column(name = "assigned_date")
    private java.time.LocalDate assignedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Asset() {}

    public Asset(User owner, String assetTag, String name, String category) {
        this.owner = owner;
        this.assetTag = assetTag;
        this.name = name;
        this.category = category;
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public String getAssetTag() { return assetTag; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getLocation() { return location; }
    public String getSerialNumber() { return serialNumber; }
    public java.time.LocalDate getPurchaseDate() { return purchaseDate; }
    public Double getPurchasePrice() { return purchasePrice; }
    public String getStatus() { return status; }
    public Long getAssignedToId() { return assignedToId; }
    public java.time.LocalDate getAssignedDate() { return assignedDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDescription(String description) { this.description = description; }
    public void setCategory(String category) { this.category = category; }
    public void setLocation(String location) { this.location = location; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public void setPurchaseDate(java.time.LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public void setPurchasePrice(Double purchasePrice) { this.purchasePrice = purchasePrice; }
    public void setStatus(String status) { this.status = status; }
    public void setAssignedToId(Long assignedToId) { this.assignedToId = assignedToId; }
    public void setAssignedDate(java.time.LocalDate assignedDate) { this.assignedDate = assignedDate; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}