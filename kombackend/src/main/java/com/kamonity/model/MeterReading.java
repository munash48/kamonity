package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "meter_readings", indexes = {
    @Index(name = "idx_readings_meter", columnList = "meter_id"),
    @Index(name = "idx_readings_date", columnList = "reading_date"),
    @Index(name = "idx_readings_status", columnList = "status")
})
public class MeterReading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private Meter meter;

    @Column(name = "reading_date", nullable = false)
    private LocalDate readingDate;

    @Column(name = "value", nullable = false)
    private Double value;

    @Column(name = "photo_url")
    private String photoUrl;

    @Column(name = "consumption")
    private Double consumption;

    @Column(name = "consumption_flagged")
    private Boolean consumptionFlagged = false;

    @Column(name = "confirmed_by")
    private Long confirmedBy;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private ReadingStatus status = ReadingStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected MeterReading() {}

    public MeterReading(Meter meter, LocalDate readingDate, Double value) {
        this.meter = meter;
        this.readingDate = readingDate;
        this.value = value;
    }

    public enum ReadingStatus {
        PENDING, CONFIRMED, REJECTED
    }

    public Long getId() { return id; }
    public Meter getMeter() { return meter; }
    public LocalDate getReadingDate() { return readingDate; }
    public Double getValue() { return value; }
    public String getPhotoUrl() { return photoUrl; }
    public Double getConsumption() { return consumption; }
    public Boolean getConsumptionFlagged() { return consumptionFlagged; }
    public Long getConfirmedBy() { return confirmedBy; }
    public String getReason() { return reason; }
    public ReadingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public void setConsumption(Double consumption) { this.consumption = consumption; }
    public void setConsumptionFlagged(Boolean consumptionFlagged) { this.consumptionFlagged = consumptionFlagged; }
    public void setConfirmedBy(Long confirmedBy) { this.confirmedBy = confirmedBy; }
    public void setReason(String reason) { this.reason = reason; }
    public void setStatus(ReadingStatus status) { this.status = status; }
}