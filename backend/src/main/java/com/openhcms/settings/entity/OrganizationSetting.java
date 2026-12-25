package com.openhcms.settings.entity;

import com.openhcms.common.BaseEntity;
import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;

@Entity
@Table(name = "organization_settings")
public class OrganizationSetting extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "setting_key", length = 120, nullable = false)
    private String settingKey;

    @Column(name = "setting_value", columnDefinition = "TEXT")
    private String settingValue;

    @Column(name = "value_type", length = 30, nullable = false)
    private String valueType = "STRING";

    @Column(name = "description", length = 255)
    private String description;

    public OrganizationSetting() {
    }

    public OrganizationSetting(Organization organization, String settingKey, String settingValue, String valueType, String description) {
        this.organization = organization;
        this.settingKey = settingKey;
        this.settingValue = settingValue;
        this.valueType = valueType;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getSettingKey() {
        return settingKey;
    }

    public String getSettingValue() {
        return settingValue;
    }

    public void setSettingValue(String settingValue) {
        this.settingValue = settingValue;
    }

    public String getValueType() {
        return valueType;
    }

    public String getDescription() {
        return description;
    }
}
