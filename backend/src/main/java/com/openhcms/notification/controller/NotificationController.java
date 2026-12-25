package com.openhcms.notification.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.notification.entity.Notification;
import com.openhcms.notification.repository.NotificationRepository;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "In-app notifications (email/SMS provider pluggable)")
public class NotificationController {

    private final NotificationRepository repo;
    private final OrganizationService orgService;
    private final TenantAccessValidator tenantAccessValidator;

    public NotificationController(NotificationRepository repo, OrganizationService orgService,
                                  TenantAccessValidator tenantAccessValidator) {
        this.repo = repo;
        this.orgService = orgService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<List<NotificationDto>>> list(@RequestParam(required = false) Long organizationId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        return ResponseEntity.ok(ApiResponse.ok(repo.findAllByOrganizationIdOrderByCreatedAtDesc(orgId).stream()
                .map(n -> new NotificationDto(n.getId(), n.getChannel(), n.getCategory(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt())).toList()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('notification:manage')")
    @Transactional
    public ResponseEntity<ApiResponse<NotificationDto>> send(@RequestParam(required = false) Long organizationId,
                                                             @Valid @RequestBody CreateNotificationReq req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        Notification n = new Notification();
        n.setOrganization(orgService.requireActiveEntity(orgId));
        n.setUserId(req.userId());
        n.setChannel("IN_APP");
        n.setCategory(req.category() != null ? req.category().toUpperCase() : "SYSTEM");
        n.setTitle(req.title().trim());
        n.setMessage(req.message());
        n = repo.save(n);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Notification sent",
                new NotificationDto(n.getId(), n.getChannel(), n.getCategory(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt())));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAuthority('notification:read')")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id) {
        Notification n = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        tenantAccessValidator.assertCanAccessRecord(n.getOrganization().getId());
        n.setRead(true);
        repo.save(n);
        return ResponseEntity.ok(ApiResponse.ok("Marked as read", null));
    }

    public record CreateNotificationReq(Long userId, String category, @NotBlank String title, @NotBlank String message) {}
    public record NotificationDto(Long id, String channel, String category, String title, String message, boolean read, Instant createdAt) {}
}
