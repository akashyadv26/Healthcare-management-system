package com.openhcms.billing.entity;

import com.openhcms.branch.entity.Branch;
import com.openhcms.common.BaseEntity;
import com.openhcms.organization.entity.Organization;
import com.openhcms.patient.entity.Patient;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "branch_id", nullable = false) private Branch branch;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "patient_id", nullable = false) private Patient patient;
    @Column(name = "invoice_number", length = 60, nullable = false) private String invoiceNumber;
    @Column(name = "subtotal_amount", precision = 12, scale = 2, nullable = false) private BigDecimal subtotalAmount = BigDecimal.ZERO;
    @Column(name = "discount_amount", precision = 12, scale = 2, nullable = false) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(name = "total_amount", precision = 12, scale = 2, nullable = false) private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(name = "paid_amount", precision = 12, scale = 2, nullable = false) private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(name = "balance_amount", precision = 12, scale = 2, nullable = false) private BigDecimal balanceAmount = BigDecimal.ZERO;
    @Column(name = "currency", length = 10, nullable = false) private String currency = "INR";
    @Column(name = "status", length = 30, nullable = false) private String status = "ISSUED";
    @Column(name = "issued_at", nullable = false) private Instant issuedAt = Instant.now();
    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true) private List<InvoiceItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public Branch getBranch() { return branch; }
    public void setBranch(Branch b) { this.branch = b; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient p) { this.patient = p; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String n) { this.invoiceNumber = n; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public void setSubtotalAmount(BigDecimal v) { this.subtotalAmount = v; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal v) { this.discountAmount = v; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal v) { this.totalAmount = v; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal v) { this.paidAmount = v; }
    public BigDecimal getBalanceAmount() { return balanceAmount; }
    public void setBalanceAmount(BigDecimal v) { this.balanceAmount = v; }
    public String getCurrency() { return currency; }
    public void setCurrency(String c) { this.currency = c; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public Instant getIssuedAt() { return issuedAt; }
    public List<InvoiceItem> getItems() { return items; }
}
