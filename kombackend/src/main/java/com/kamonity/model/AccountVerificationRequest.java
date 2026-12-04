package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="account_verification_requests",indexes={@Index(name="idx_verification_user_status",columnList="user_id,status,requested_at"),@Index(name="idx_verification_review",columnList="status,requested_at")})
public class AccountVerificationRequest {
    public enum Status { PENDING, APPROVED, REJECTED, EXPIRED }
    public enum PaymentMethod { MOBILE_MONEY, BANK_TRANSFER }
    public enum SubscriptionTerm { MONTHLY, ANNUAL }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @Enumerated(EnumType.STRING) @Column(name="payment_method",nullable=false,length=24) private PaymentMethod paymentMethod;
    @Enumerated(EnumType.STRING) @Column(name="subscription_term",nullable=false,length=16) private SubscriptionTerm subscriptionTerm=SubscriptionTerm.MONTHLY;
    @Column(name="transaction_id",length=120) private String transactionId;
    @Column(name="amount_ugx",nullable=false) private long amountUgx=10000;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Status status=Status.PENDING;
    @Column(name="requested_at",nullable=false,updatable=false) private Instant requestedAt=Instant.now();
    @Column(name="reviewed_at") private Instant reviewedAt;
    @Column(name="expires_at") private Instant expiresAt;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reviewed_by_user_id") private User reviewedBy;
    @Column(name="admin_note",length=500) private String adminNote;
    protected AccountVerificationRequest(){}
    public AccountVerificationRequest(User user,PaymentMethod paymentMethod,String transactionId,SubscriptionTerm subscriptionTerm){this.user=user;this.paymentMethod=paymentMethod;this.transactionId=transactionId;this.subscriptionTerm=subscriptionTerm;this.amountUgx=subscriptionTerm==SubscriptionTerm.ANNUAL?120000:10000;}
    public Long getId(){return id;} public User getUser(){return user;} public PaymentMethod getPaymentMethod(){return paymentMethod;} public SubscriptionTerm getSubscriptionTerm(){return subscriptionTerm;} public String getTransactionId(){return transactionId;} public long getAmountUgx(){return amountUgx;} public Status getStatus(){return status;} public Instant getRequestedAt(){return requestedAt;} public Instant getReviewedAt(){return reviewedAt;} public Instant getExpiresAt(){return expiresAt;} public User getReviewedBy(){return reviewedBy;} public String getAdminNote(){return adminNote;}
    public void approve(User admin,String note){status=Status.APPROVED;reviewedBy=admin;reviewedAt=Instant.now();expiresAt=subscriptionTerm==SubscriptionTerm.ANNUAL?reviewedAt.plus(java.time.Duration.ofDays(365)):reviewedAt.plus(java.time.Duration.ofDays(30));adminNote=note;}
    public void reject(User admin,String note){status=Status.REJECTED;reviewedBy=admin;reviewedAt=Instant.now();adminNote=note;}
}
