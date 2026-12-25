package com.openhcms.pharmacy.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "medicine_batches")
public class MedicineBatch {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "medicine_id", nullable = false) private Medicine medicine;
    @Column(name = "batch_number", length = 80, nullable = false) private String batchNumber;
    @Column(name = "expiry_date", nullable = false) private LocalDate expiryDate;
    @Column(name = "purchase_price", precision = 12, scale = 2, nullable = false) private BigDecimal purchasePrice = BigDecimal.ZERO;
    @Column(name = "selling_price", precision = 12, scale = 2, nullable = false) private BigDecimal sellingPrice = BigDecimal.ZERO;
    @Column(name = "quantity_available", nullable = false) private int quantityAvailable;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Medicine getMedicine() { return medicine; }
    public void setMedicine(Medicine m) { this.medicine = m; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String b) { this.batchNumber = b; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate d) { this.expiryDate = d; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal p) { this.purchasePrice = p; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal p) { this.sellingPrice = p; }
    public int getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(int q) { this.quantityAvailable = q; }
}
