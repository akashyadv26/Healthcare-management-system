package com.openhcms.services.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.services.service.ServiceCatalogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/services")
@Tag(name = "Services", description = "Healthcare service catalogue and multilingual translations")
public class ServiceCatalogController {

    private final ServiceCatalogService serviceCatalogService;

    public ServiceCatalogController(ServiceCatalogService serviceCatalogService) {
        this.serviceCatalogService = serviceCatalogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('service:read')")
    public ResponseEntity<ApiResponse<List<ServiceCatalogService.ServiceResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(serviceCatalogService.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('service:manage')")
    public ResponseEntity<ApiResponse<ServiceCatalogService.ServiceResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody ServiceCatalogService.ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service created", serviceCatalogService.create(organizationId, request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('service:manage')")
    public ResponseEntity<ApiResponse<ServiceCatalogService.ServiceResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody ServiceCatalogService.ServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Service updated", serviceCatalogService.update(id, request)));
    }

    @PutMapping("/{id}/translations")
    @PreAuthorize("hasAuthority('translation:manage')")
    public ResponseEntity<ApiResponse<ServiceCatalogService.ServiceResponse>> upsertTranslation(
            @PathVariable Long id,
            @Valid @RequestBody ServiceCatalogService.TranslationRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal) {
        boolean canPublish = principal.getPermissionCodes().contains("translation:review");
        return ResponseEntity.ok(ApiResponse.ok("Translation saved", serviceCatalogService.upsertTranslation(id, request, canPublish)));
    }
}
