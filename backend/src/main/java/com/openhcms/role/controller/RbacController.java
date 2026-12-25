package com.openhcms.role.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.permission.dto.PermissionResponse;
import com.openhcms.role.dto.RoleResponse;
import com.openhcms.role.service.RbacQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rbac")
@Tag(name = "RBAC", description = "Roles and granular permissions catalog")
public class RbacController {

    private final RbacQueryService rbacQueryService;

    public RbacController(RbacQueryService rbacQueryService) {
        this.rbacQueryService = rbacQueryService;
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
}
