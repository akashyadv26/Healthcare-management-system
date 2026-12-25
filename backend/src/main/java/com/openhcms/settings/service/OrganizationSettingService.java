package com.openhcms.settings.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import com.openhcms.settings.dto.SettingResponse;
import com.openhcms.settings.dto.UpdateSettingsRequest;
import com.openhcms.settings.entity.OrganizationSetting;
import com.openhcms.settings.repository.OrganizationSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class OrganizationSettingService {

    private final OrganizationSettingRepository settingRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public OrganizationSettingService(OrganizationSettingRepository settingRepository,
                                      OrganizationService organizationService,
                                      TenantAccessValidator tenantAccessValidator,
                                      AuditLogService auditLogService) {
        this.settingRepository = settingRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<SettingResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return settingRepository.findAllByOrganizationId(orgId).stream()
                .sorted(Comparator.comparing(OrganizationSetting::getSettingKey))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<SettingResponse> upsert(Long requestedOrgId,
                                        UpdateSettingsRequest request,
                                        String actorEmail,
                                        String ip,
                                        String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);

        for (UpdateSettingsRequest.SettingEntry entry : request.settings()) {
            String key = entry.settingKey().trim();
            OrganizationSetting setting = settingRepository.findByOrganizationIdAndSettingKey(orgId, key)
                    .orElseGet(() -> new OrganizationSetting(
                            org,
                            key,
                            entry.settingValue(),
                            StringUtils.hasText(entry.valueType()) ? entry.valueType().trim().toUpperCase() : "STRING",
                            entry.description()
                    ));
            setting.setSettingValue(entry.settingValue());
            settingRepository.save(setting);
        }

        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                "SETTINGS_UPDATED", "ORGANIZATION_SETTING", String.valueOf(orgId),
                AuditOutcome.SUCCESS,
                Map.of("keysUpdated", request.settings().stream().map(UpdateSettingsRequest.SettingEntry::settingKey).toList()),
                ip, ua);

        return list(orgId);
    }

    @Transactional(readOnly = true)
    public boolean isModuleEnabled(Long orgId, String moduleKey, boolean defaultValue) {
        return settingRepository.findByOrganizationIdAndSettingKey(orgId, moduleKey)
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(defaultValue);
    }

    private SettingResponse toResponse(OrganizationSetting s) {
        return new SettingResponse(
                s.getId(),
                s.getSettingKey(),
                s.getSettingValue(),
                s.getValueType(),
                s.getDescription(),
                s.getUpdatedAt()
        );
    }
}
