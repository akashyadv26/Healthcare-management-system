package com.openhcms.auth.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.auth.dto.AuthResponse;
import com.openhcms.auth.dto.SetupInitializeRequest;
import com.openhcms.auth.dto.SetupStatusResponse;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.config.AppProperties;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.UnauthorizedException;
import com.openhcms.localization.entity.Language;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.repository.OrganizationRepository;
import com.openhcms.role.entity.Role;
import com.openhcms.role.repository.RoleRepository;
import com.openhcms.security.TokenHashUtils;
import com.openhcms.settings.entity.OrganizationSetting;
import com.openhcms.settings.repository.OrganizationSettingRepository;
import com.openhcms.user.entity.User;
import com.openhcms.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles secure one-time bootstrap of the initial healthcare organization and administrator.
 * Avoids shipping hardcoded default credentials in migrations or source code.
 */
@Service
public class SetupService {

    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;
    private final OrganizationSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final LanguageService languageService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    public SetupService(OrganizationRepository organizationRepository,
                        BranchRepository branchRepository,
                        OrganizationSettingRepository settingRepository,
                        UserRepository userRepository,
                        RoleRepository roleRepository,
                        LanguageService languageService,
                        PasswordEncoder passwordEncoder,
                        AuthService authService,
                        AuditLogService auditLogService,
                        AppProperties appProperties) {
        this.organizationRepository = organizationRepository;
        this.branchRepository = branchRepository;
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.languageService = languageService;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public SetupStatusResponse getStatus() {
        return new SetupStatusResponse(
                isInitialized(),
                StringUtils.hasText(appProperties.getSetupToken()),
                appProperties.getDeploymentMode()
        );
    }

    @Transactional
    public AuthResponse initialize(SetupInitializeRequest request,
                                   String headerSetupToken,
                                   String ipAddress,
                                   String userAgent) {
        if (isInitialized()) {
            throw new ConflictException("OpenHCMS is already initialized");
        }

        String configuredToken = appProperties.getSetupToken();
        if (StringUtils.hasText(configuredToken)) {
            String supplied = StringUtils.hasText(headerSetupToken) ? headerSetupToken : request.setupToken();
            if (!TokenHashUtils.constantTimeEquals(configuredToken, supplied)) {
                auditLogService.record(null, null, request.adminEmail(), "SETUP_DENIED", "SYSTEM", null,
                        AuditOutcome.DENIED, Map.of("reason", "invalid_setup_token"), ipAddress, userAgent);
                throw new UnauthorizedException("Invalid or missing setup token");
            }
        }

        Language language = languageService.requireActiveLanguage(request.defaultLanguageCode().trim().toLowerCase());

        Organization org = new Organization();
        org.setName(request.organizationName().trim());
        org.setSlug(request.organizationSlug().trim().toLowerCase());
        org.setOrganizationType(request.organizationType());
        org.setDefaultLanguageCode(language.getCode());
        org.setEnabledLanguages("en,mr,hi");
        org.setCity(trimOrNull(request.city()));
        org.setState(StringUtils.hasText(request.state()) ? request.state().trim() : "Maharashtra");
        org.setCountry("India");
        org.setTimezone("Asia/Kolkata");
        org.setCurrency("INR");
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
        branch = branchRepository.save(branch);

        settingRepository.saveAll(List.of(
                new OrganizationSetting(org, "date_format", "dd/MM/yyyy", "STRING", "Default display date format"),
                new OrganizationSetting(org, "module.pharmacy.enabled", "false", "BOOLEAN", "Toggle optional pharmacy module"),
                new OrganizationSetting(org, "module.laboratory.enabled", "true", "BOOLEAN", "Toggle laboratory module"),
                new OrganizationSetting(org, "appointment.default_duration_minutes", "15", "INTEGER", "Default slot duration in minutes")
        ));

        Role platformAdminRole = roleRepository.findByRoleScopeAndCode(Role.SYSTEM_SCOPE, "PLATFORM_ADMIN")
                .orElseThrow(() -> new IllegalStateException("System role PLATFORM_ADMIN not found"));
        Role orgAdminRole = roleRepository.findByRoleScopeAndCode(Role.SYSTEM_SCOPE, "ORG_ADMIN")
                .orElseThrow(() -> new IllegalStateException("System role ORG_ADMIN not found"));

        User admin = new User();
        admin.setOrganization(org);
        admin.setDefaultBranch(branch);
        admin.setFullName(request.adminFullName().trim());
        admin.setEmail(request.adminEmail().trim().toLowerCase());
        admin.setPhone(trimOrNull(request.adminPhone()));
        admin.setPreferredLanguageCode(language.getCode());
        admin.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
        admin.setPlatformAdmin(true);
        admin.setActive(true);
        admin.setEmailVerified(true);
        admin.setRoles(Set.of(platformAdminRole, orgAdminRole));
        admin = userRepository.save(admin);

        User reloadedAdmin = userRepository.findWithAccessById(admin.getId()).orElse(admin);

        auditLogService.record(org.getId(), reloadedAdmin.getId(), reloadedAdmin.getEmail(),
                "SETUP_INITIALIZED", "ORGANIZATION", String.valueOf(org.getId()),
                AuditOutcome.SUCCESS,
                Map.of("slug", org.getSlug(), "type", org.getOrganizationType().name()),
                ipAddress, userAgent);

        return authService.issueTokenPairForNewUser(reloadedAdmin, ipAddress, userAgent);
    }

    private boolean isInitialized() {
        return organizationRepository.countByDeletedAtIsNull() > 0
                || userRepository.countByPlatformAdminTrueAndDeletedAtIsNull() > 0;
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
