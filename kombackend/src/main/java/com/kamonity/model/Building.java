package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "buildings", indexes = {
    @Index(name = "idx_buildings_parent_land", columnList = "land_id"),
    @Index(name = "idx_buildings_owner", columnList = "owner_id")
})
public class Building {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "manager_id")
    private Long managerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_id")
    private Land land;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "location_json", columnDefinition = "TEXT")
    private String locationJson;

    @Column(name = "building_type", length = 50)
    private String buildingType;

    @Column(name = "floors")
    private Integer floors;

    @Column(name = "year_built")
    private Integer yearBuilt;

    @Column(name = "amenities", columnDefinition = "TEXT")
    private String amenitiesJson;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "rent_amount")
    private Double rentAmount;

    @Column(name = "deposit_amount")
    private Double depositAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30)
    private BuildingStatus status = BuildingStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "building", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Room> rooms;

    protected Building() {}

    public Building(User owner, String name) {
        this.owner = owner;
        this.name = name;
    }

    public enum BuildingStatus {
        DRAFT, PENDING_APPROVAL, ACTIVE, HIDDEN, DEACTIVATED
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public Long getManagerId() { return managerId; }
    public Land getLand() { return land; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getLocationJson() { return locationJson; }
    public String getBuildingType() { return buildingType; }
    public Integer getFloors() { return floors; }
    public Integer getYearBuilt() { return yearBuilt; }
    public String getAmenitiesJson() { return amenitiesJson; }
    public String getDescription() { return description; }
    public Double getRentAmount() { return rentAmount; }
    public Double getDepositAmount() { return depositAmount; }
    public BuildingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<Room> getRooms() { return rooms; }

    public void setManagerId(Long managerId) { this.managerId = managerId; }
    public void setLand(Land land) { this.land = land; }
    public void setAddress(String address) { this.address = address; }
    public void setLocationJson(String locationJson) { this.locationJson = locationJson; }
    public void setBuildingType(String buildingType) { this.buildingType = buildingType; }
    public void setFloors(Integer floors) { this.floors = floors; }
    public void setYearBuilt(Integer yearBuilt) { this.yearBuilt = yearBuilt; }
    public void setAmenitiesJson(String amenitiesJson) { this.amenitiesJson = amenitiesJson; }
    public void setDescription(String description) { this.description = description; }
    public void setRentAmount(Double rentAmount) { this.rentAmount = rentAmount; }
    public void setDepositAmount(Double depositAmount) { this.depositAmount = depositAmount; }
    public void setStatus(BuildingStatus status) { this.status = status; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}