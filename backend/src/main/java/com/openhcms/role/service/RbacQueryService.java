package com.openhcms.role.service;

import com.openhcms.permission.dto.PermissionResponse;
import com.openhcms.permission.entity.Permission;
import com.openhcms.permission.repository.PermissionRepository;
import com.openhcms.role.dto.RoleResponse;
import com.openhcms.role.entity.Role;
import com.openhcms.role.repository.RoleRepository;
import com.openhcms.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RbacQueryService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public RbacQueryService(RoleRepository roleRepository, PermissionRepository permissionRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listVisibleRoles() {
        Long orgId = TenantContext.getOrganizationId();
        boolean isPlatformAdmin = TenantContext.isPlatformAdmin();

        List<Role> roles = (isPlatformAdmin || orgId == null)
                ? roleRepository.findAllSystemRoles()
                : roleRepository.findVisibleRolesForOrganization(orgId)
                    .stream()
                    .filter(r -> !"PLATFORM_ADMIN".equals(r.getCode()))
                    .toList();

        return roles.stream()
                .map(role -> new RoleResponse(
                        role.getId(),
                        role.getCode(),
                        role.getName(),
                        role.getDescription(),
                        role.isSystem(),
                        role.getOrganization() != null ? role.getOrganization().getId() : null,
                        role.getPermissions().stream().map(Permission::getCode).sorted().toList()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissionRepository.findAllByOrderByModuleNameAscCodeAsc()
                .stream()
                .map(p -> new PermissionResponse(p.getId(), p.getCode(), p.getName(), p.getModuleName(), p.getDescription()))
                .toList();
    }
}
