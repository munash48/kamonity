package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "rooms", indexes = {
    @Index(name = "idx_rooms_building", columnList = "building_id"),
    @Index(name = "idx_rooms_owner", columnList = "owner_id")
})
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "manager_id")
    private Long managerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "building_id")
    private Building building;

    @Column(name = "room_name", nullable = false, length = 100)
    private String roomName;

    @Column(name = "floor")
    private Integer floor;

    @Column(name = "room_type", length = 50)
    private String roomType;

    @Column(name = "size_sqm")
    private Double sizeSqm;

    @Column(name = "rent_amount")
    private Double rentAmount;

    @Column(name = "rent_period", length = 20)
    private String rentPeriod = "MONTHLY";

    @Column(name = "deposit_amount")
    private Double depositAmount;

    @Column(name = "utilities_included_electricity")
    private Boolean utilitiesIncludedElectricity = false;

    @Column(name = "utilities_included_water")
    private Boolean utilitiesIncludedWater = false;

    @Column(name = "furnished")
    private Boolean furnished = false;

    @Column(name = "features_json", columnDefinition = "TEXT")
    private String featuresJson;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30)
    private RoomStatus status = RoomStatus.VACANT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    protected Room() {}

    public Room(User owner, String roomName, Building building) {
        this.owner = owner;
        this.roomName = roomName;
        this.building = building;
    }

    public enum RoomStatus {
        VACANT, RESERVED, OCCUPIED, MAINTENANCE, HIDDEN
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public Long getManagerId() { return managerId; }
    public Building getBuilding() { return building; }
    public String getRoomName() { return roomName; }
    public Integer getFloor() { return floor; }
    public String getRoomType() { return roomType; }
    public Double getSizeSqm() { return sizeSqm; }
    public Double getRentAmount() { return rentAmount; }
    public Double getMonthlyRent() { return rentAmount; }
    public String getRentPeriod() { return rentPeriod; }
    public Double getDepositAmount() { return depositAmount; }
    public Boolean getUtilitiesIncludedElectricity() { return utilitiesIncludedElectricity; }
    public Boolean getUtilitiesIncludedWater() { return utilitiesIncludedWater; }
    public Boolean getFurnished() { return furnished; }
    public String getFeaturesJson() { return featuresJson; }
    public String getDescription() { return description; }
    public RoomStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setManagerId(Long managerId) { this.managerId = managerId; }
    public void setFloor(Integer floor) { this.floor = floor; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public void setSizeSqm(Double sizeSqm) { this.sizeSqm = sizeSqm; }
    public void setRentAmount(Double rentAmount) { this.rentAmount = rentAmount; }
    public void setRentPeriod(String rentPeriod) { this.rentPeriod = rentPeriod; }
    public void setDepositAmount(Double depositAmount) { this.depositAmount = depositAmount; }
    public void setUtilitiesIncludedElectricity(Boolean utilitiesIncludedElectricity) { this.utilitiesIncludedElectricity = utilitiesIncludedElectricity; }
    public void setUtilitiesIncludedWater(Boolean utilitiesIncludedWater) { this.utilitiesIncludedWater = utilitiesIncludedWater; }
    public void setFurnished(Boolean furnished) { this.furnished = furnished; }
    public void setFeaturesJson(String featuresJson) { this.featuresJson = featuresJson; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(RoomStatus status) { this.status = status; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}