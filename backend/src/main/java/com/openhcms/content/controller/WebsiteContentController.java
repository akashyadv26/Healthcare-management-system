package com.openhcms.content.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.content.service.WebsiteContentService;
import com.openhcms.security.OpenHcmsUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pages")
@Tag(name = "Website Content", description = "Admin management of multilingual public website pages")
public class WebsiteContentController {

    private final WebsiteContentService contentService;

    public WebsiteContentController(WebsiteContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('content:read')")
    public ResponseEntity<ApiResponse<List<WebsiteContentService.PageResponse>>> list(@RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(ApiResponse.ok(contentService.list(organizationId)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('content:manage')")
    public ResponseEntity<ApiResponse<WebsiteContentService.PageResponse>> create(
            @RequestParam(required = false) Long organizationId,
            @Valid @RequestBody WebsiteContentService.PageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Page created", contentService.create(organizationId, request)));
    }

    @PutMapping("/{id}/translations")
    @PreAuthorize("hasAuthority('translation:manage')")
    public ResponseEntity<ApiResponse<WebsiteContentService.PageResponse>> upsertTranslation(
            @PathVariable Long id,
            @Valid @RequestBody WebsiteContentService.PageTranslationRequest request,
            @AuthenticationPrincipal OpenHcmsUserDetails principal) {
        boolean canPublish = principal.getPermissionCodes().contains("translation:review");
        return ResponseEntity.ok(ApiResponse.ok("Page translation saved", contentService.upsertTranslation(id, request, canPublish)));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('content:manage')")
    public ResponseEntity<ApiResponse<WebsiteContentService.PageResponse>> publish(
            @PathVariable Long id,
            @Valid @RequestBody PublishBody body) {
        return ResponseEntity.ok(ApiResponse.ok("Page publish status updated", contentService.setPublished(id, body.published())));
    }

    public record PublishBody(@NotNull Boolean published) {}
}
