package com.openhcms.organization.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.organization.dto.CreateOrganizationRequest;
import com.openhcms.organization.dto.OrganizationResponse;
import com.openhcms.organization.dto.UpdateOrganizationRequest;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.mapper.OrganizationMapper;
import com.openhcms.organization.repository.OrganizationRepository;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import com.openhcms.settings.entity.OrganizationSetting;
import com.openhcms.settings.repository.OrganizationSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;
    private final OrganizationSettingRepository settingRepository;
    private final LanguageService languageService;
    private final OrganizationMapper organizationMapper;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public OrganizationService(OrganizationRepository organizationRepository,
                               BranchRepository branchRepository,
                               OrganizationSettingRepository settingRepository,
                               LanguageService languageService,
                               OrganizationMapper organizationMapper,
                               TenantAccessValidator tenantAccessValidator,
                               AuditLogService auditLogService) {
        this.organizationRepository = organizationRepository;
        this.branchRepository = branchRepository;
        this.settingRepository = settingRepository;
        this.languageService = languageService;
        this.organizationMapper = organizationMapper;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<OrganizationResponse> listAccessible() {
        if (TenantContext.isPlatformAdmin()) {
            return organizationRepository.findAll().stream()
                    .filter(o -> o.getDeletedAt() == null)
                    .map(organizationMapper::toResponse)
                    .toList();
        }
        Long orgId = tenantAccessValidator.requireOrganizationAccess(null);
        return organizationRepository.findById(orgId)
                .filter(o -> o.getDeletedAt() == null)
                .map(organizationMapper::toResponse)
                .stream()
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getCurrent(Long requestedOrgId) {
        Long effectiveOrgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationRepository.findById(effectiveOrgId)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        return organizationMapper.toResponse(org);
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getById(Long id) {
        tenantAccessValidator.assertCanAccessRecord(id);
        Organization org = organizationRepository.findById(id)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        return organizationMapper.toResponse(org);
    }

    @Transactional
    public OrganizationResponse create(CreateOrganizationRequest request, String actorEmail, String ip, String ua) {
        String slug = request.slug().trim().toLowerCase();
        if (organizationRepository.existsBySlug(slug)) {
            throw new ConflictException("Organization slug already exists: " + slug);
        }

        String defaultLang = StringUtils.hasText(request.defaultLanguageCode())
                ? request.defaultLanguageCode().trim().toLowerCase()
                : "en";
        languageService.requireActiveLanguage(defaultLang);

        Organization org = new Organization();
        org.setName(request.name().trim());
        org.setSlug(slug);
        org.setOrganizationType(request.organizationType());
        org.setRegistrationNumber(trimOrNull(request.registrationNumber()));
        org.setLicenseNumber(trimOrNull(request.licenseNumber()));
        org.setEmail(trimOrNull(request.email()));
        org.setPhone(trimOrNull(request.phone()));
        org.setAddressLine1(trimOrNull(request.addressLine1()));
        org.setAddressLine2(trimOrNull(request.addressLine2()));
        org.setCity(trimOrNull(request.city()));
        org.setDistrict(trimOrNull(request.district()));
        org.setState(StringUtils.hasText(request.state()) ? request.state().trim() : "Maharashtra");
        org.setCountry(StringUtils.hasText(request.country()) ? request.country().trim() : "India");
        org.setPostalCode(trimOrNull(request.postalCode()));
        org.setDefaultLanguageCode(defaultLang);
        org.setEnabledLanguages(StringUtils.hasText(request.enabledLanguages()) ? request.enabledLanguages().trim() : "en,mr,hi");
        org.setTimezone(StringUtils.hasText(request.timezone()) ? request.timezone().trim() : "Asia/Kolkata");
        org.setCurrency(StringUtils.hasText(request.currency()) ? request.currency().trim().toUpperCase() : "INR");
        org.setStatus(OrganizationStatus.ACTIVE);
        org = organizationRepository.save(org);

        Branch branch = new Branch();
        branch.setOrganization(org);
        branch.setName(request.mainBranchName().trim());
        branch.setCode(request.mainBranchCode().trim().toUpperCase());
        branch.setCity(org.getCity());
        branch.setState(org.getState());
        branch.setCountry(org.getCountry());
        branch.setMainBranch(true);
        branch.setActive(true);
        branchRepository.save(branch);

        settingRepository.saveAll(List.of(
                new OrganizationSetting(org, "date_format", "dd/MM/yyyy", "STRING", "Default display date format"),
                new OrganizationSetting(org, "module.pharmacy.enabled", "false", "BOOLEAN", "Toggle optional pharmacy module"),
                new OrganizationSetting(org, "module.laboratory.enabled", "true", "BOOLEAN", "Toggle laboratory module"),
                new OrganizationSetting(org, "appointment.default_duration_minutes", "15", "INTEGER", "Default slot duration in minutes")
        ));

        auditLogService.record(org.getId(), TenantContext.getUserId(), actorEmail,
                "ORGANIZATION_CREATED", "ORGANIZATION", String.valueOf(org.getId()),
                AuditOutcome.SUCCESS, Map.of("slug", org.getSlug()), ip, ua);

        return organizationMapper.toResponse(org);
    }

    @Transactional
    public OrganizationResponse update(Long id, UpdateOrganizationRequest request, String actorEmail, String ip, String ua) {
        tenantAccessValidator.assertCanAccessRecord(id);
        Organization org = organizationRepository.findById(id)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        languageService.requireActiveLanguage(request.defaultLanguageCode().trim().toLowerCase());

        org.setName(request.name().trim());
        org.setOrganizationType(request.organizationType());
        org.setRegistrationNumber(trimOrNull(request.registrationNumber()));
        org.setLicenseNumber(trimOrNull(request.licenseNumber()));
        org.setEmail(trimOrNull(request.email()));
        org.setPhone(trimOrNull(request.phone()));
        org.setAddressLine1(trimOrNull(request.addressLine1()));
        org.setAddressLine2(trimOrNull(request.addressLine2()));
        org.setCity(trimOrNull(request.city()));
        org.setDistrict(trimOrNull(request.district()));
        org.setState(StringUtils.hasText(request.state()) ? request.state().trim() : org.getState());
        org.setCountry(StringUtils.hasText(request.country()) ? request.country().trim() : org.getCountry());
        org.setPostalCode(trimOrNull(request.postalCode()));
        org.setLogoUrl(trimOrNull(request.logoUrl()));
        org.setDefaultLanguageCode(request.defaultLanguageCode().trim().toLowerCase());
        org.setEnabledLanguages(request.enabledLanguages().trim());
        org.setTimezone(request.timezone().trim());
        org.setCurrency(request.currency().trim().toUpperCase());
        org = organizationRepository.save(org);

        auditLogService.record(org.getId(), TenantContext.getUserId(), actorEmail,
                "ORGANIZATION_UPDATED", "ORGANIZATION", String.valueOf(org.getId()),
                AuditOutcome.SUCCESS, Map.of("name", org.getName()), ip, ua);

        return organizationMapper.toResponse(org);
    }

    @Transactional
    public OrganizationResponse updateStatus(Long id, OrganizationStatus status, String actorEmail, String ip, String ua) {
        Organization org = organizationRepository.findById(id)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        org.setStatus(status);
        org = organizationRepository.save(org);

        auditLogService.record(org.getId(), TenantContext.getUserId(), actorEmail,
                "ORGANIZATION_STATUS_CHANGED", "ORGANIZATION", String.valueOf(org.getId()),
                AuditOutcome.SUCCESS, Map.of("status", status.name()), ip, ua);

        return organizationMapper.toResponse(org);
    }

    public Organization requireActiveEntity(Long organizationId) {
        return organizationRepository.findById(organizationId)
                .filter(o -> o.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
    }

    private String trimOrNull(String v) {
        return StringUtils.hasText(v) ? v.trim() : null;
    }
}
