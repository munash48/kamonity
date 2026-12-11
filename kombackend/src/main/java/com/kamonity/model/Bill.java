package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "bills", indexes = {
    @Index(name = "idx_bills_meter", columnList = "meter_id"),
    @Index(name = "idx_bills_status", columnList = "status"),
    @Index(name = "idx_bills_period", columnList = "billing_period")
})
public class Bill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private Meter meter;

    @Column(name = "billing_period", nullable = false, length = 20)
    private String billingPeriod;

    @Column(name = "consumption")
    private Double consumption;

    @Column(name = "rate_per_unit")
    private Double ratePerUnit;

    @Column(name = "tariff_id")
    private Long tariffId;

    @Column(name = "fixed_charge")
    private Double fixedCharge = 0.0;

    @Column(name = "tax_percent")
    private Double taxPercent = 0.0;

    @Column(name = "total_amount")
    private Double totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 25)
    private BillStatus status = BillStatus.ISSUED;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "payment_reference")
    private String paymentReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Bill() {}

    public Bill(Meter meter, String billingPeriod, Double consumption,
                Double ratePerUnit, Double fixedCharge, Double taxPercent) {
        this.meter = meter;
        this.billingPeriod = billingPeriod;
        this.consumption = consumption;
        this.ratePerUnit = ratePerUnit;
        this.fixedCharge = fixedCharge;
        this.taxPercent = taxPercent;
        this.totalAmount = calculateTotal();
    }

    public enum BillStatus {
        ISSUED, PAID, PARTIAL, OVERDUE, VOID
    }

    private Double calculateTotal() {
        Double base = (consumption != null ? consumption : 0.0) * (ratePerUnit != null ? ratePerUnit : 0.0) + (fixedCharge != null ? fixedCharge : 0.0);
        Double tax = base * (taxPercent != null ? taxPercent / 100.0 : 0.0);
        return base + tax;
    }

    public Long getId() { return id; }
    public Meter getMeter() { return meter; }
    public String getBillingPeriod() { return billingPeriod; }
    public Double getConsumption() { return consumption; }
    public Double getRatePerUnit() { return ratePerUnit; }
    public Long getTariffId() { return tariffId; }
    public Double getFixedCharge() { return fixedCharge; }
    public Double getTaxPercent() { return taxPercent; }
    public Double getTotalAmount() { return totalAmount; }
    public BillStatus getStatus() { return status; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getPaidAt() { return paidAt; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getCreatedAt() { return createdAt; }

    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }
    public void setStatus(BillStatus status) { this.status = status; }
    public void setTariffId(Long tariffId) { this.tariffId = tariffId; }
    public void setPaidAt(Instant paidAt) { this.paidAt = paidAt; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
}