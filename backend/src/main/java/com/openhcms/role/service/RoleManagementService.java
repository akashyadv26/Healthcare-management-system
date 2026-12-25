package com.openhcms.role.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.exception.TenantAccessDeniedException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.permission.entity.Permission;
import com.openhcms.permission.repository.PermissionRepository;
import com.openhcms.role.dto.CreateRoleRequest;
import com.openhcms.role.dto.RoleResponse;
import com.openhcms.role.entity.Role;
import com.openhcms.role.repository.RoleRepository;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
public class RoleManagementService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public RoleManagementService(RoleRepository roleRepository,
                                 PermissionRepository permissionRepository,
                                 OrganizationService organizationService,
                                 TenantAccessValidator tenantAccessValidator,
                                 AuditLogService auditLogService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public RoleResponse createCustomRole(Long requestedOrgId,
                                         CreateRoleRequest request,
                                         OpenHcmsUserDetails actor,
                                         String ip,
                                         String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        String code = request.code().trim().toUpperCase();
        String scope = "ORG_" + orgId;

        if (roleRepository.findByRoleScopeAndCode(scope, code).isPresent()
                || roleRepository.findByRoleScopeAndCode(Role.SYSTEM_SCOPE, code).isPresent()) {
            throw new ConflictException("Role code already exists: " + code);
        }

        Set<Permission> permissions = resolvePermittedAssignments(request.permissionCodes(), actor);

        Role role = new Role();
        role.setOrganization(org);
        role.setRoleScope(scope);
        role.setCode(code);
        role.setName(request.name().trim());
        role.setDescription(request.description());
        role.setSystem(false);
        role.setActive(true);
        role.setPermissions(permissions);
        role = roleRepository.save(role);

        auditLogService.record(orgId, actor.getUserId(), actor.getEmail(),
                "ROLE_CREATED", "ROLE", String.valueOf(role.getId()),
                AuditOutcome.SUCCESS, Map.of("code", code, "permissionCount", permissions.size()), ip, ua);
        return toResponse(role);
    }

    @Transactional
    public RoleResponse updateCustomRolePermissions(Long roleId,
                                                    Set<String> permissionCodes,
                                                    OpenHcmsUserDetails actor,
                                                    String ip,
                                                    String ua) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        if (role.isSystem()) {
            throw new BadRequestException("System default roles cannot be modified");
        }
        tenantAccessValidator.assertCanAccessRecord(role.getOrganization().getId());

        Set<Permission> permissions = resolvePermittedAssignments(permissionCodes, actor);
        role.setPermissions(permissions);
        role = roleRepository.save(role);

        auditLogService.record(role.getOrganization().getId(), actor.getUserId(), actor.getEmail(),
                "ROLE_PERMISSIONS_UPDATED", "ROLE", String.valueOf(role.getId()),
                AuditOutcome.SUCCESS, Map.of("code", role.getCode(), "permissionCount", permissions.size()), ip, ua);
        return toResponse(role);
    }

    private Set<Permission> resolvePermittedAssignments(Set<String> codes, OpenHcmsUserDetails actor) {
        Set<Permission> resolved = new HashSet<>();
        for (String code : codes) {
            Permission perm = permissionRepository.findByCode(code.trim())
                    .orElseThrow(() -> new BadRequestException("Unknown permission code: " + code));
            // Prevent privilege escalation: non-platform admins can only grant permissions they hold
            if (!actor.isPlatformAdmin() && !actor.getPermissionCodes().contains(perm.getCode())) {
                throw new TenantAccessDeniedException("Cannot grant permission you do not possess: " + perm.getCode());
            }
            resolved.add(perm);
        }
        return resolved;
    }

    private RoleResponse toResponse(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.isSystem(),
                role.getOrganization() != null ? role.getOrganization().getId() : null,
                role.getPermissions().stream().map(Permission::getCode).sorted().toList()
        );
    }
}
