package com.openhcms.user.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.user.dto.CreateUserRequest;
import com.openhcms.user.dto.UpdateUserRequest;
import com.openhcms.user.dto.UserProfileResponse;
import com.openhcms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Organization user management and role assignment")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    @Operation(summary = "List users within authorized organization scope")
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.list(organizationId)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:read')")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Create a user in organization scope")
    public ResponseEntity<ApiResponse<UserProfileResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        UserProfileResponse created = userService.create(
                organizationId,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User created successfully", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Update user profile, branch, and assigned roles")
    public ResponseEntity<ApiResponse<UserProfileResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        UserProfileResponse updated = userService.update(
                id,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("User updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('user:manage')")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        UserProfileResponse updated = userService.updateStatus(
                id,
                request.active(),
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("User status updated", updated));
    }

    public record UserStatusRequest(@NotNull Boolean active) {
    }
}
