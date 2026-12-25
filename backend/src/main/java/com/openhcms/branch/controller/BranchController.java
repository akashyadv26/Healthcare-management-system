package com.openhcms.branch.controller;

import com.openhcms.branch.dto.BranchRequest;
import com.openhcms.branch.dto.BranchResponse;
import com.openhcms.branch.service.BranchService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.security.OpenHcmsUserDetails;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/branches")
@Tag(name = "Branches", description = "Branch management within an organization")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('branch:read')")
    @Operation(summary = "List branches in organization scope")
    public ResponseEntity<ApiResponse<List<BranchResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.list(organizationId)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('branch:read')")
    @Operation(summary = "Get branch by ID")
    public ResponseEntity<ApiResponse<BranchResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('branch:manage')")
    @Operation(summary = "Create a branch")
    public ResponseEntity<ApiResponse<BranchResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody BranchRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        BranchResponse created = branchService.create(
                organizationId,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Branch created successfully", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('branch:manage')")
    @Operation(summary = "Update a branch")
    public ResponseEntity<ApiResponse<BranchResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody BranchRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        BranchResponse updated = branchService.update(
                id,
                request,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Branch updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('branch:manage')")
    @Operation(summary = "Soft-delete a non-main branch")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        branchService.deactivate(
                id,
                principal.getEmail(),
                RequestUtils.extractClientIp(httpRequest),
                RequestUtils.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Branch removed successfully", null));
    }
}
