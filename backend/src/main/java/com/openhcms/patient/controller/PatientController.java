package com.openhcms.patient.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.patient.service.PatientService;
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
@RequestMapping("/api/v1/patients")
@Tag(name = "Patients", description = "Patient registration, search, and access-controlled profiles")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('patient:read')")
    public ResponseEntity<ApiResponse<List<PatientService.PatientResponse>>> search(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.search(organizationId, q)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('patient:read')")
    public ResponseEntity<ApiResponse<PatientService.PatientResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.getById(id, principal.getEmail(),
                RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('patient:write')")
    public ResponseEntity<ApiResponse<PatientService.PatientResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody PatientService.PatientRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Patient registered",
                patientService.create(organizationId, request, principal.getEmail(),
                        RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('patient:write')")
    public ResponseEntity<ApiResponse<PatientService.PatientResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody PatientService.PatientRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Patient updated",
                patientService.update(id, request, principal.getEmail(),
                        RequestUtils.extractClientIp(req), RequestUtils.extractUserAgent(req))));
    }
}
