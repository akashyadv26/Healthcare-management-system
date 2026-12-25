package com.openhcms.organization.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.organization.dto.CreateOrganizationRequest;
import com.openhcms.organization.dto.OrganizationResponse;
import com.openhcms.organization.dto.UpdateOrganizationRequest;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.OpenHcmsUserDetails;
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
@RequestMapping("/api/v1/organizations")
@Tag(name = "Organizations", description = "Multi-organization lifecycle and profile management")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('org:read')")
    @Operation(summary = "List organizations visible to the caller")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.listAccessible()));
    }

    @GetMapping("/current")
    @PreAuthorize("hasAuthority('org:read')")
    @Operation(summary = "Get current organization profile")
    public ResponseEntity<ApiResponse<OrganizationResponse>> getCurrent(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getCurrent(organizationId)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('org:read')")
    @Operation(summary = "Get organization by ID")
    public ResponseEntity<ApiResponse<OrganizationResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('platform:manage')")
    @Operation(summary = "Create a new healthcare organization (Platform Administrator)")
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(
            @Valid @RequestBody CreateOrganizationRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        OrganizationResponse created = organizationService.create(
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Organization created successfully", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('org:manage')")
    @Operation(summary = "Update organization profile and branding")
    public ResponseEntity<ApiResponse<OrganizationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrganizationRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        OrganizationResponse updated = organizationService.update(
                id,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Organization updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('platform:manage')")
    @Operation(summary = "Change organization status (Platform Administrator)")
    public ResponseEntity<ApiResponse<OrganizationResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        OrganizationResponse updated = organizationService.updateStatus(
                id,
                request.status(),
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Organization status updated", updated));
    }

    public record StatusUpdateRequest(@NotNull OrganizationStatus status) {
    }
}
