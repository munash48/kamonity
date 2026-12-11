package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "lands", indexes = {
    @Index(name = "idx_lands_plot_district", columnList = "plot_number,district"),
    @Index(name = "idx_lands_owner", columnList = "owner_id")
})
public class Land {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "plot_number", nullable = false, length = 100)
    private String plotNumber;

    @Column(name = "district", nullable = false, length = 100)
    private String district;

    @Column(name = "location_json", columnDefinition = "TEXT")
    private String locationJson;

    @Column(name = "size_value")
    private Double sizeValue;

    @Column(name = "size_unit", length = 20)
    private String sizeUnit;

    @Column(name = "tenure_type", length = 50)
    private String tenureType;

    @Column(name = "land_use", length = 50)
    private String landUse;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "rent_amount")
    private Double rentAmount;

    @Column(name = "deposit_amount")
    private Double depositAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30)
    private LandStatus status = LandStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "land", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Building> buildings;

    protected Land() {}

    public Land(User owner, String name, String plotNumber, String district) {
        this.owner = owner;
        this.name = name;
        this.plotNumber = plotNumber;
        this.district = district;
    }

    public enum LandStatus {
        DRAFT, PENDING_APPROVAL, AVAILABLE, LEASED, HIDDEN, DEACTIVATED
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public Long getManagerId() { return managerId; }
    public String getName() { return name; }
    public String getPlotNumber() { return plotNumber; }
    public String getDistrict() { return district; }
    public String getLocationJson() { return locationJson; }
    public Double getSizeValue() { return sizeValue; }
    public String getSizeUnit() { return sizeUnit; }
    public String getTenureType() { return tenureType; }
    public String getLandUse() { return landUse; }
    public String getDescription() { return description; }
    public Double getRentAmount() { return rentAmount; }
    public Double getDepositAmount() { return depositAmount; }
    public LandStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<Building> getBuildings() { return buildings; }

    public void setManagerId(Long managerId) { this.managerId = managerId; }
    public void setLocationJson(String locationJson) { this.locationJson = locationJson; }
    public void setSizeValue(Double sizeValue) { this.sizeValue = sizeValue; }
    public void setSizeUnit(String sizeUnit) { this.sizeUnit = sizeUnit; }
    public void setTenureType(String tenureType) { this.tenureType = tenureType; }
    public void setLandUse(String landUse) { this.landUse = landUse; }
    public void setDescription(String description) { this.description = description; }
    public void setRentAmount(Double rentAmount) { this.rentAmount = rentAmount; }
    public void setDepositAmount(Double depositAmount) { this.depositAmount = depositAmount; }
    public void setStatus(LandStatus status) { this.status = status; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}