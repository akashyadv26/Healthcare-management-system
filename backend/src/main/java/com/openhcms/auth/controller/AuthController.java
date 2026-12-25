package com.openhcms.auth.controller;

import com.openhcms.auth.dto.*;
import com.openhcms.auth.service.AuthService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.user.dto.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "JWT authentication, refresh token rotation, logout, and password management")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive JWT access token + rotating refresh token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletRequest httpRequest) {
        AuthResponse response = authService.login(
                request,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Signed in successfully", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a fresh token pair")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request,
                                                             HttpServletRequest httpRequest) {
        AuthResponse response = authService.refresh(
                request.refreshToken(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", response));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token (or all active sessions for authenticated user)")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestBody(required = false) LogoutRequest request,
                                                    @AuthenticationPrincipal OpenHcmsUserDetails principal,
                                                    HttpServletRequest httpRequest) {
        Long userId = principal != null ? principal.getUserId() : null;
        authService.logout(
                request,
                userId,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Signed out successfully", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile, roles, and resolved permissions")
    public ResponseEntity<ApiResponse<UserProfileResponse>> me(@AuthenticationPrincipal OpenHcmsUserDetails principal) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUserProfile(principal.getUserId())));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password and revoke all existing tokens")
    public ResponseEntity<ApiResponse<Void>> changePassword(@AuthenticationPrincipal OpenHcmsUserDetails principal,
                                                            @Valid @RequestBody ChangePasswordRequest request,
                                                            HttpServletRequest httpRequest) {
        authService.changePassword(
                principal.getUserId(),
                request,
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Password updated. Please sign in again.", null));
    }
}
