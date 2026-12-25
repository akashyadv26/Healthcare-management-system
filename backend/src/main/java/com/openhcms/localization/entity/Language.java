package com.openhcms.localization.entity;

import com.openhcms.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "languages")
public class Language extends BaseEntity {

    @Id
    @Column(name = "code", length = 10, nullable = false)
    private String code;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "native_name", length = 100, nullable = false)
    private String nativeName;

    @Column(name = "is_rtl", nullable = false)
    private boolean rtl;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected Language() {
    }

    public Language(String code, String name, String nativeName, boolean rtl, boolean active, int displayOrder) {
        this.code = code;
        this.name = name;
        this.nativeName = nativeName;
        this.rtl = rtl;
        this.active = active;
        this.displayOrder = displayOrder;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getNativeName() {
        return nativeName;
    }

    public boolean isRtl() {
        return rtl;
    }

    public boolean isActive() {
        return active;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
