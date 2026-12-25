package com.openhcms.billing.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "invoice_items")
public class InvoiceItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "invoice_id", nullable = false) private Invoice invoice;
    @Column(name = "item_type", length = 30, nullable = false) private String itemType = "SERVICE";
    @Column(name = "description", length = 255, nullable = false) private String description;
    @Column(name = "quantity", nullable = false) private int quantity = 1;
    @Column(name = "unit_price", precision = 12, scale = 2, nullable = false) private BigDecimal unitPrice;
    @Column(name = "line_total", precision = 12, scale = 2, nullable = false) private BigDecimal lineTotal;

    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice i) { this.invoice = i; }
    public String getItemType() { return itemType; }
    public void setItemType(String t) { this.itemType = t; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int q) { this.quantity = q; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal p) { this.unitPrice = p; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal t) { this.lineTotal = t; }
}
