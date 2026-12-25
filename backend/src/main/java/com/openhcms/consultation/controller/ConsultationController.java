package com.openhcms.consultation.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.consultation.service.ConsultationService;
import com.openhcms.security.OpenHcmsUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/consultations")
@Tag(name = "Consultations", description = "Clinical consultations, symptoms, and diagnosis")
public class ConsultationController {

    private final ConsultationService service;

    public ConsultationController(ConsultationService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('consultation:read')")
    public ResponseEntity<ApiResponse<List<ConsultationService.ConsultationResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(service.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('consultation:write')")
    public ResponseEntity<ApiResponse<ConsultationService.ConsultationResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody ConsultationService.ConsultationRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Consultation recorded",
                service.create(organizationId, request, principal.getEmail(),
                        RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }
}
