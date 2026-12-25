package com.openhcms.pharmacy.entity;

import com.openhcms.common.BaseEntity;
import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;

@Entity
@Table(name = "medicines")
public class Medicine extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @Column(name = "code", length = 60, nullable = false) private String code;
    @Column(name = "name", length = 200, nullable = false) private String name;
    @Column(name = "category", length = 80) private String category;
    @Column(name = "unit", length = 40, nullable = false) private String unit = "TABLET";
    @Column(name = "reorder_level", nullable = false) private int reorderLevel = 10;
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
    public String getUnit() { return unit; }
    public void setUnit(String u) { this.unit = u; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int r) { this.reorderLevel = r; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }
}
