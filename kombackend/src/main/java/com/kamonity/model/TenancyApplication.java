package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "tenancy_applications", indexes = {
    @Index(name = "idx_apps_applicant", columnList = "applicant_id"),
    @Index(name = "idx_apps_status", columnList = "status"),
    @Index(name = "idx_apps_room", columnList = "room_id")
})
public class TenancyApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id", nullable = false)
    private User applicant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "occupants")
    private Integer occupants;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 25)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected TenancyApplication() {}

    public TenancyApplication(User applicant, Room room, LocalDate startDate, Integer occupants, String note) {
        this.applicant = applicant;
        this.room = room;
        this.startDate = startDate;
        this.occupants = occupants;
        this.note = note;
    }

    public enum ApplicationStatus {
        PENDING, APPROVED, DECLINED
    }

    public Long getId() { return id; }
    public User getApplicant() { return applicant; }
    public Room getRoom() { return room; }
    public LocalDate getStartDate() { return startDate; }
    public Integer getOccupants() { return occupants; }
    public String getNote() { return note; }
    public ApplicationStatus getStatus() { return status; }
    public User getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }

    public void setStatus(ApplicationStatus status) { this.status = status; }
    public void setDecidedBy(User decidedBy) { this.decidedBy = decidedBy; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public void setReason(String reason) { this.reason = reason; }
}