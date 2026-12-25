package com.openhcms.user.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.auth.repository.RefreshTokenRepository;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.exception.TenantAccessDeniedException;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.role.entity.Role;
import com.openhcms.role.repository.RoleRepository;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import com.openhcms.user.dto.CreateUserRequest;
import com.openhcms.user.dto.UpdateUserRequest;
import com.openhcms.user.dto.UserProfileResponse;
import com.openhcms.user.entity.User;
import com.openhcms.user.mapper.UserMapper;
import com.openhcms.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.*;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final OrganizationService organizationService;
    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final LanguageService languageService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserMapper userMapper;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository,
                       OrganizationService organizationService,
                       BranchRepository branchRepository,
                       RoleRepository roleRepository,
                       LanguageService languageService,
                       PasswordEncoder passwordEncoder,
                       RefreshTokenRepository refreshTokenRepository,
                       UserMapper userMapper,
                       TenantAccessValidator tenantAccessValidator,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.organizationService = organizationService;
        this.branchRepository = branchRepository;
        this.roleRepository = roleRepository;
        this.languageService = languageService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userMapper = userMapper;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return userRepository.findAllWithAccessByOrganizationId(orgId).stream()
                .map(userMapper::toProfile)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getById(Long userId) {
        User user = requireAccessibleUser(userId);
        return userMapper.toProfile(user);
    }

    @Transactional
    public UserProfileResponse create(Long requestedOrgId,
                                      CreateUserRequest request,
                                      String actorEmail,
                                      String ip,
                                      String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with this email already exists");
        }

        String lang = StringUtils.hasText(request.preferredLanguageCode())
                ? request.preferredLanguageCode().trim().toLowerCase()
                : org.getDefaultLanguageCode();
        languageService.requireActiveLanguage(lang);

        Branch branch = resolveBranch(request.defaultBranchId(), orgId);
        Set<Role> roles = resolveAssignableRoles(request.roleCodes(), orgId);

        User user = new User();
        user.setOrganization(org);
        user.setDefaultBranch(branch);
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        user.setPreferredLanguageCode(lang);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPlatformAdmin(roles.stream().anyMatch(r -> "PLATFORM_ADMIN".equals(r.getCode())));
        user.setActive(true);
        user.setRoles(roles);
        user = userRepository.save(user);

        User reloaded = userRepository.findWithAccessById(user.getId()).orElse(user);
        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                "USER_CREATED", "USER", String.valueOf(reloaded.getId()),
                AuditOutcome.SUCCESS,
                Map.of("email", email, "roles", roles.stream().map(Role::getCode).toList()),
                ip, ua);
        return userMapper.toProfile(reloaded);
    }

    @Transactional
    public UserProfileResponse update(Long userId,
                                      UpdateUserRequest request,
                                      String actorEmail,
                                      String ip,
                                      String ua) {
        User user = requireAccessibleUser(userId);
        Long orgId = user.getOrganization().getId();

        if (StringUtils.hasText(request.preferredLanguageCode())) {
            String lang = request.preferredLanguageCode().trim().toLowerCase();
            languageService.requireActiveLanguage(lang);
            user.setPreferredLanguageCode(lang);
        }

        if (request.defaultBranchId() != null) {
            user.setDefaultBranch(resolveBranch(request.defaultBranchId(), orgId));
        }

        Set<Role> roles = resolveAssignableRoles(request.roleCodes(), orgId);
        user.setFullName(request.fullName().trim());
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        user.setRoles(roles);
        user.setTokenVersion(user.getTokenVersion() + 1);
        user = userRepository.save(user);

        User reloaded = userRepository.findWithAccessById(user.getId()).orElse(user);
        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                "USER_UPDATED", "USER", String.valueOf(reloaded.getId()),
                AuditOutcome.SUCCESS,
                Map.of("roles", roles.stream().map(Role::getCode).toList()),
                ip, ua);
        return userMapper.toProfile(reloaded);
    }

    @Transactional
    public UserProfileResponse updateStatus(Long userId, boolean active, String actorEmail, String ip, String ua) {
        User user = requireAccessibleUser(userId);
        if (!active && Objects.equals(user.getId(), TenantContext.getUserId())) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        user.setActive(active);
        if (!active) {
            user.setTokenVersion(user.getTokenVersion() + 1);
            refreshTokenRepository.revokeAllForUser(user.getId(), Instant.now());
        }
        user = userRepository.save(user);

        Long orgId = user.getOrganization() != null ? user.getOrganization().getId() : null;
        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER", String.valueOf(user.getId()),
                AuditOutcome.SUCCESS, Map.of("active", active), ip, ua);

        User reloaded = userRepository.findWithAccessById(user.getId()).orElse(user);
        return userMapper.toProfile(reloaded);
    }

    private User requireAccessibleUser(Long userId) {
        User user = userRepository.findWithAccessById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long userOrgId = user.getOrganization() != null ? user.getOrganization().getId() : null;
        tenantAccessValidator.assertCanAccessRecord(userOrgId);
        return user;
    }

    private Branch resolveBranch(Long branchId, Long orgId) {
        if (branchId == null) {
            return null;
        }
        return branchRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(branchId, orgId)
                .orElseThrow(() -> new BadRequestException("Selected branch does not belong to this organization"));
    }

    private Set<Role> resolveAssignableRoles(Set<String> roleCodes, Long orgId) {
        boolean isPlatformAdmin = TenantContext.isPlatformAdmin();
        String orgScope = "ORG_" + orgId;
        Set<Role> resolved = new HashSet<>();

        for (String rawCode : roleCodes) {
            String code = rawCode.trim().toUpperCase();
            if ("PLATFORM_ADMIN".equals(code) && !isPlatformAdmin) {
                throw new TenantAccessDeniedException("Only Platform Administrators can assign PLATFORM_ADMIN");
            }
            Role role = roleRepository.findByRoleScopeAndCode(orgScope, code)
                    .or(() -> roleRepository.findByRoleScopeAndCode(Role.SYSTEM_SCOPE, code))
                    .filter(Role::isActive)
                    .orElseThrow(() -> new BadRequestException("Unknown or inactive role code: " + code));
            resolved.add(role);
        }
        return resolved;
    }
}
