package com.openhcms.settings.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.settings.dto.SettingResponse;
import com.openhcms.settings.dto.UpdateSettingsRequest;
import com.openhcms.settings.service.OrganizationSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/settings")
@Tag(name = "Settings", description = "Configurable organization-level settings")
public class OrganizationSettingController {

    private final OrganizationSettingService settingService;

    public OrganizationSettingController(OrganizationSettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('settings:read')")
    @Operation(summary = "List settings for the authorized organization")
    public ResponseEntity<ApiResponse<List<SettingResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(settingService.list(organizationId)));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('settings:manage')")
    @Operation(summary = "Create or update organization settings")
    public ResponseEntity<ApiResponse<List<SettingResponse>>> update(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody UpdateSettingsRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        List<SettingResponse> updated = settingService.upsert(
                organizationId,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Settings updated successfully", updated));
    }
}
