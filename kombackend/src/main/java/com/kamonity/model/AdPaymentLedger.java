package com.kamonity.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="ad_payment_ledger", uniqueConstraints={
    @UniqueConstraint(name="uk_ad_payment_transaction",columnNames="transaction_id"),
    @UniqueConstraint(name="uk_ad_payment_provider_event",columnNames="provider_event_id")
})
public class AdPaymentLedger {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="advert_id",nullable=false) private Advert advert;
    @Column(name="transaction_id",nullable=false,length=120) private String transactionId;
    @Column(name="provider_event_id",nullable=false,length=160) private String providerEventId;
    @Column(name="paid_amount",nullable=false,precision=19,scale=4) private BigDecimal paidAmount;
    @Column(nullable=false,length=10) private String currency;
    @Column(name="campaign_start_at",nullable=false) private Instant campaignStartAt;
    @Column(name="campaign_end_at",nullable=false) private Instant campaignEndAt;
    @Column(name="verified_at",nullable=false) private Instant verifiedAt;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();

    protected AdPaymentLedger(){}
    public AdPaymentLedger(Advert advert,String transactionId,String providerEventId,BigDecimal paidAmount,String currency,Instant start,Instant end,Instant verifiedAt){
        if(paidAmount==null||paidAmount.signum()<=0)throw new IllegalArgumentException("Paid amount must be positive.");
        if(!end.isAfter(start))throw new IllegalArgumentException("Campaign end must be after start.");
        this.advert=advert;this.transactionId=transactionId;this.providerEventId=providerEventId;this.paidAmount=paidAmount;this.currency=currency;this.campaignStartAt=start;this.campaignEndAt=end;this.verifiedAt=verifiedAt;
    }
    public Long getId(){return id;} public Advert getAdvert(){return advert;} public String getTransactionId(){return transactionId;} public String getProviderEventId(){return providerEventId;} public BigDecimal getPaidAmount(){return paidAmount;} public String getCurrency(){return currency;} public Instant getCampaignStartAt(){return campaignStartAt;} public Instant getCampaignEndAt(){return campaignEndAt;} public Instant getVerifiedAt(){return verifiedAt;}
    public BigDecimal earnedAt(Instant asOf){
        if(asOf==null||asOf.isBefore(campaignStartAt))return BigDecimal.ZERO.setScale(4);
        if(!asOf.isBefore(campaignEndAt))return paidAmount;
        long totalDays=java.time.Duration.between(campaignStartAt,campaignEndAt).toDays();
        long elapsedDays=java.time.Duration.between(campaignStartAt,asOf).toDays()+1;
        if(totalDays<=0)return paidAmount;
        if(elapsedDays<=0)return BigDecimal.ZERO.setScale(4);
        if(elapsedDays>=totalDays)return paidAmount;
        return paidAmount.multiply(BigDecimal.valueOf(elapsedDays)).divide(BigDecimal.valueOf(totalDays),4,java.math.RoundingMode.DOWN);
    }
}
