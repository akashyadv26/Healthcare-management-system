package com.openhcms.role.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.permission.dto.PermissionResponse;
import com.openhcms.role.dto.CreateRoleRequest;
import com.openhcms.role.dto.RoleResponse;
import com.openhcms.role.service.RbacQueryService;
import com.openhcms.role.service.RoleManagementService;
import com.openhcms.security.OpenHcmsUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/rbac")
@Tag(name = "RBAC", description = "Roles and granular permissions catalog and management")
public class RbacController {

    private final RbacQueryService rbacQueryService;
    private final RoleManagementService roleManagementService;

    public RbacController(RbacQueryService rbacQueryService, RoleManagementService roleManagementService) {
        this.rbacQueryService = rbacQueryService;
        this.roleManagementService = roleManagementService;
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('role:read')")
    @Operation(summary = "List visible roles with their granted permissions")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok(rbacQueryService.listVisibleRoles()));
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('role:read')")
    @Operation(summary = "List all registered granular permissions")
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> listPermissions() {
        return ResponseEntity.ok(ApiResponse.ok(rbacQueryService.listPermissions()));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('role:manage')")
    @Operation(summary = "Create a custom organization role")
    public ResponseEntity<ApiResponse<RoleResponse>> createRole(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody CreateRoleRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        RoleResponse created = roleManagementService.createCustomRole(
                organizationId,
                request,
                principal,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Custom role created", created));
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('role:manage')")
    @Operation(summary = "Update permissions assigned to a custom organization role")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRolePermissions(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePermissionsBody body,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        RoleResponse updated = roleManagementService.updateCustomRolePermissions(
                id,
                body.permissionCodes(),
                principal,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Role permissions updated", updated));
    }

    public record UpdatePermissionsBody(@NotEmpty Set<String> permissionCodes) {
    }
}
