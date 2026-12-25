package com.openhcms.pricing.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.pricing.service.PricingService;
import com.openhcms.security.OpenHcmsUserDetails;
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
@RequestMapping("/api/v1/pricing")
@Tag(name = "Pricing", description = "Transparent healthcare pricing with immutable history")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('pricing:read')")
    public ResponseEntity<ApiResponse<List<PricingService.PricingResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(pricingService.list(organizationId)));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAuthority('pricing:read')")
    public ResponseEntity<ApiResponse<List<PricingService.PricingHistoryResponse>>> history(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(pricingService.getHistory(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('pricing:manage')")
    public ResponseEntity<ApiResponse<PricingService.PricingResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody PricingService.PricingRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Price created",
                pricingService.create(organizationId, request, principal.getEmail(),
                        RequestUtils.extractClientIp(httpRequest), RequestUtils.extractUserAgent(httpRequest))));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('pricing:manage')")
    public ResponseEntity<ApiResponse<PricingService.PricingResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody PricingService.PricingRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.ok("Price updated (history preserved)",
                pricingService.update(id, request, principal.getEmail(),
                        RequestUtils.extractClientIp(httpRequest), RequestUtils.extractUserAgent(httpRequest))));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('pricing:publish')")
    public ResponseEntity<ApiResponse<PricingService.PricingResponse>> publish(
            @PathVariable Long id,
            @Valid @RequestBody PublishBody body,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.ok("Publish status updated",
                pricingService.setPublished(id, body.published(), principal.getEmail(),
                        RequestUtils.extractClientIp(httpRequest), RequestUtils.extractUserAgent(httpRequest))));
    }

    public record PublishBody(@NotNull Boolean published) {}
}
