package com.openhcms.auth.controller;

import com.openhcms.auth.dto.AuthResponse;
import com.openhcms.auth.dto.SetupInitializeRequest;
import com.openhcms.auth.dto.SetupStatusResponse;
import com.openhcms.auth.service.SetupService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/setup")
@Tag(name = "Setup", description = "One-time bootstrap for initial organization and administrator")
public class SetupController {

    private final SetupService setupService;

    public SetupController(SetupService setupService) {
        this.setupService = setupService;
    }

    @GetMapping("/status")
    @Operation(summary = "Check whether OpenHCMS initial setup is complete")
    public ResponseEntity<ApiResponse<SetupStatusResponse>> status() {
        return ResponseEntity.ok(ApiResponse.ok(setupService.getStatus()));
    }

    @PostMapping("/initialize")
    @Operation(summary = "Initialize first organization, main branch, and platform administrator")
    public ResponseEntity<ApiResponse<AuthResponse>> initialize(
            @Valid @RequestBody SetupInitializeRequest request,
            @RequestHeader(value = "X-Setup-Token", required = false) String headerSetupToken,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = setupService.initialize(
                request,
                headerSetupToken,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("OpenHCMS initialized successfully", response));
    }
}
