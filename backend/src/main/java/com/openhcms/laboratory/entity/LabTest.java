package com.openhcms.laboratory.entity;

import com.openhcms.common.BaseEntity;
import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "laboratory_tests")
public class LabTest extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @Column(name = "code", length = 60, nullable = false) private String code;
    @Column(name = "name", length = 180, nullable = false) private String name;
    @Column(name = "category", length = 80) private String category;
    @Column(name = "price", precision = 12, scale = 2, nullable = false) private BigDecimal price = BigDecimal.ZERO;
    @Column(name = "reference_range", length = 120) private String referenceRange;
    @Column(name = "is_active", nullable = false) private boolean active = true;

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public String getCode() { return code; }
    public void setCode(String c) { this.code = c; }
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public String getCategory() { return category; }
    public void setCategory(String c) { this.category = c; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal p) { this.price = p; }
    public String getReferenceRange() { return referenceRange; }
    public void setReferenceRange(String r) { this.referenceRange = r; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }
}
