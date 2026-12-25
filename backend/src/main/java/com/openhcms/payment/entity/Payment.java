package com.openhcms.payment.entity;

import com.openhcms.billing.entity.Invoice;
import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "invoice_id", nullable = false) private Invoice invoice;
    @Column(name = "amount", precision = 12, scale = 2, nullable = false) private BigDecimal amount;
    @Column(name = "payment_method", length = 30, nullable = false) private String paymentMethod;
    @Column(name = "reference_number", length = 120) private String referenceNumber;
    @Column(name = "is_refund", nullable = false) private boolean refund;
    @Column(name = "recorded_by_user_id", nullable = false) private Long recordedByUserId;
    @Column(name = "paid_at", nullable = false) private Instant paidAt = Instant.now();

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice i) { this.invoice = i; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal a) { this.amount = a; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String m) { this.paymentMethod = m; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String r) { this.referenceNumber = r; }
    public boolean isRefund() { return refund; }
    public void setRefund(boolean r) { this.refund = r; }
    public Long getRecordedByUserId() { return recordedByUserId; }
    public void setRecordedByUserId(Long u) { this.recordedByUserId = u; }
    public Instant getPaidAt() { return paidAt; }
}
