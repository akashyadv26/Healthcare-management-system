package com.openhcms.settings.repository;

import com.openhcms.settings.entity.OrganizationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationSettingRepository extends JpaRepository<OrganizationSetting, Long> {
    List<OrganizationSetting> findAllByOrganizationId(Long organizationId);
    Optional<OrganizationSetting> findByOrganizationIdAndSettingKey(Long organizationId, String settingKey);
}
