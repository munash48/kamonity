package com.kamonity.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "adverts")
public class Advert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "media_key")
    private String mediaKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type")
    private MediaType mediaType;

    public enum MediaType {
        IMAGE, VIDEO, GIF
    }

    @Column(name = "title", length = 100)
    private String title;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "line1", length = 60)
    private String line1;

    @Column(name = "line2", length = 60)
    private String line2;

    @Column(name = "line3", length = 60)
    private String line3;

    @Column(name = "link_url")
    private String linkUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    public enum Status {
        PENDING, APPROVED, REJECTED, EXPIRED
    }

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "amount")
    private Double amount = 100.0;

    @Column(name = "currency")
    private String currency = "USD";

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "last_modified_by")
    private Long lastModifiedBy;

    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "rejected_at")
    private LocalDateTime rejectedAt;

    @Column(name = "active_flag", nullable = false)
    private boolean active = true;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supersedes_id")
    private Advert supersedes;

    @Column(name = "approval_version", nullable = false)
    private int approvalVersion = 1;

    @Column(name = "duration_days")
    private Integer durationDays;

    @Column(name = "price_per_day_ugx")
    private Long pricePerDayUgx;

    @Column(name = "transaction_details", length = 1000)
    private String transactionDetails;

    @Column(name = "payment_currency", nullable = false, length = 10)
    private String paymentCurrency = "UGX";

    protected Advert() {}

    public Advert(User owner, String mediaKey, MediaType mediaType, String line1, String line2, String line3, String linkUrl) {
        this.owner = owner;
        this.ownerName = owner.getName();
        this.mediaKey = mediaKey;
        this.mediaType = mediaType;
        this.line1 = line1;
        this.line2 = line2;
        this.line3 = line3;
        this.linkUrl = linkUrl;
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public String getOwnerName() { return ownerName; }
    public String getMediaKey() { return mediaKey; }
    public MediaType getMediaType() { return mediaType; }
    public String getTitle() { return title == null ? line1 : title; }
    public String getDescription() { return description == null ? String.join(" ", java.util.stream.Stream.of(line2, line3).filter(java.util.Objects::nonNull).toList()).trim() : description; }
    public boolean isActive() { return active; }
    public LocalDateTime getRejectedAt() { return rejectedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public Long getLastModifiedBy() { return lastModifiedBy; }
    public LocalDateTime getLastModifiedDate() { return lastModifiedDate; }
    public Advert getSupersedes() { return supersedes; }
    public int getApprovalVersion() { return approvalVersion; }
    public Integer getDurationDays() { return durationDays; }
    public Long getPricePerDayUgx() { return pricePerDayUgx; }
    public Long getTotalAmountUgx() { return durationDays==null||pricePerDayUgx==null?null:durationDays*pricePerDayUgx; }
    public String getTransactionDetails() { return transactionDetails; }
    public String getPaymentCurrency() { return paymentCurrency; }
    public String getLine1() { return line1; }
    public String getLine2() { return line2; }
    public String getLine3() { return line3; }
    public String getLinkUrl() { return linkUrl; }
    public Status getStatus() { return status; }
    public String getTransactionId() { return transactionId; }
    public Double getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setStatus(Status status) { this.status = status; if(status==Status.REJECTED)this.rejectedAt=LocalDateTime.now(); }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public void setRejectedReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public void approve() { this.status = Status.APPROVED; this.approvedAt = LocalDateTime.now(); this.rejectedAt=null; if(durationDays!=null&&durationDays>0)this.expiresAt=this.approvedAt.plusDays(durationDays); }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public void setPricing(Integer days,Long dailyRate,String transactionDetails){this.durationDays=days;this.pricePerDayUgx=dailyRate;this.transactionDetails=transactionDetails;this.paymentCurrency="UGX";this.amount=days==null||dailyRate==null?null:(double)days*dailyRate;this.currency="UGX";}
    public void setAdContent(String title,String description,String imageKey,String linkUrl,Advert.MediaType type,Long modifier){this.title=title;this.description=description;this.line1=title.length()>60?title.substring(0,60):title;this.line2=description.length()>60?description.substring(0,60):description;this.line3=description.length()>120?description.substring(60,120):null;this.mediaKey=imageKey;this.mediaType=type;this.linkUrl=linkUrl;this.lastModifiedBy=modifier;this.lastModifiedDate=LocalDateTime.now();this.active=true;}
    public void setSupersedes(Advert parent){this.supersedes=parent;this.approvalVersion=parent==null?1:parent.approvalVersion+1;}
    public void softDelete(){this.active=false;this.deletedAt=LocalDateTime.now();}

}