package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "tenancies", indexes = {
    @Index(name = "idx_tenancies_room", columnList = "room_id"),
    @Index(name = "idx_tenancies_tenant", columnList = "tenant_id"),
    @Index(name = "idx_tenancies_status", columnList = "status")
})
public class Tenancy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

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
    private TenancyStatus status = TenancyStatus.ACTIVE;

    @Column(name = "agreement_url", length = 500)
    private String agreementUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Tenancy() {}

    public Tenancy(Room room, User tenant, LocalDate startDate, LocalDate endDate,
                   Double monthlyRent, Double securityDeposit) {
        this.room = room;
        this.tenant = tenant;
        this.startDate = startDate;
        this.endDate = endDate;
        this.monthlyRent = monthlyRent;
        this.securityDeposit = securityDeposit;
    }

    public enum TenancyStatus {
        ACTIVE, ENDED, TERMINATED
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public User getTenant() { return tenant; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Double getMonthlyRent() { return monthlyRent; }
    public Double getSecurityDeposit() { return securityDeposit; }
    public TenancyStatus getStatus() { return status; }
    public String getAgreementUrl() { return agreementUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(TenancyStatus status) { this.status = status; }
    public void setAgreementUrl(String agreementUrl) { this.agreementUrl = agreementUrl; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}