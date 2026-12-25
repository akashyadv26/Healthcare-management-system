package com.openhcms.pharmacy.entity;

import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pharmacy_transactions")
public class PharmacyTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "batch_id", nullable = false) private MedicineBatch batch;
    @Column(name = "patient_id") private Long patientId;
    @Column(name = "prescription_id") private Long prescriptionId;
    @Column(name = "transaction_type", length = 30, nullable = false) private String transactionType;
    @Column(name = "quantity", nullable = false) private int quantity;
    @Column(name = "unit_price", precision = 12, scale = 2, nullable = false) private BigDecimal unitPrice;
    @Column(name = "total_amount", precision = 12, scale = 2, nullable = false) private BigDecimal totalAmount;
    @Column(name = "created_by_user_id", nullable = false) private Long createdByUserId;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public MedicineBatch getBatch() { return batch; }
    public void setBatch(MedicineBatch b) { this.batch = b; }
    public Long getPatientId() { return patientId; }
    public void setPatientId(Long p) { this.patientId = p; }
    public Long getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(Long p) { this.prescriptionId = p; }
    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String t) { this.transactionType = t; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int q) { this.quantity = q; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal p) { this.unitPrice = p; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal t) { this.totalAmount = t; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(Long u) { this.createdByUserId = u; }
}
