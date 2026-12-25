package com.openhcms.pricing.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.pricing.service.ComplianceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/compliance")
@Tag(name = "Compliance", description = "Configurable regulatory and organizational compliance checklist")
public class ComplianceController {

    private final ComplianceService complianceService;

    public ComplianceController(ComplianceService complianceService) {
        this.complianceService = complianceService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('compliance:read')")
    public ResponseEntity<ApiResponse<List<ComplianceService.ComplianceDto>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(complianceService.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('compliance:manage')")
    public ResponseEntity<ApiResponse<ComplianceService.ComplianceDto>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody ComplianceService.ComplianceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Compliance item added", complianceService.create(organizationId, request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('compliance:manage')")
    public ResponseEntity<ApiResponse<ComplianceService.ComplianceDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody ComplianceService.ComplianceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Compliance item updated", complianceService.update(id, request)));
    }
}
