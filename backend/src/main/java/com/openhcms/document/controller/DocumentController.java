package com.openhcms.document.controller;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.document.entity.DocumentMetadata;
import com.openhcms.document.repository.DocumentRepository;
import com.openhcms.document.service.DocumentStorageProvider;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents", description = "Access-controlled private file upload and download")
public class DocumentController {

    private static final long MAX_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".png", ".jpg", ".jpeg", ".webp", ".txt");

    private final DocumentRepository repo;
    private final DocumentStorageProvider storageProvider;
    private final OrganizationService orgService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public DocumentController(DocumentRepository repo, DocumentStorageProvider storageProvider,
                              OrganizationService orgService, TenantAccessValidator tenantAccessValidator,
                              AuditLogService auditLogService) {
        this.repo = repo;
        this.storageProvider = storageProvider;
        this.orgService = orgService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('document:write')")
    @Transactional
    public ResponseEntity<ApiResponse<DocumentDto>> upload(
            @RequestParam(required = false) Long organizationId,
            @RequestParam String ownerType,
            @RequestParam Long ownerId,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpReq) throws IOException {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new BadRequestException("File must be non-empty and at most 10 MB");
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        int dot = originalName.lastIndexOf('.');
        String ext = dot >= 0 ? originalName.substring(dot).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("File type not allowed. Permitted: " + ALLOWED_EXTENSIONS);
        }

        byte[] bytes = file.getBytes();
        String storageKey = storageProvider.store(orgId, ext, bytes);
        String checksum = sha256(bytes);

        DocumentMetadata meta = new DocumentMetadata();
        meta.setOrganization(orgService.requireActiveEntity(orgId));
        meta.setOwnerType(ownerType.trim().toUpperCase());
        meta.setOwnerId(ownerId);
        meta.setOriginalFilename(originalName.replaceAll("[\\r\\n/\\\\]", "_"));
        meta.setMimeType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
        meta.setSizeBytes(bytes.length);
        meta.setSha256Checksum(checksum);
        meta.setStorageProvider(storageProvider.providerName());
        meta.setStorageKey(storageKey);
        meta.setUploadedByUserId(principal.getUserId());
        meta = repo.save(meta);

        auditLogService.record(orgId, principal.getUserId(), principal.getEmail(), "DOCUMENT_UPLOADED", "DOCUMENT",
                String.valueOf(meta.getId()), AuditOutcome.SUCCESS,
                Map.of("ownerType", meta.getOwnerType(), "ownerId", meta.getOwnerId()),
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document uploaded",
                new DocumentDto(meta.getId(), meta.getOriginalFilename(), meta.getMimeType(), meta.getSizeBytes(), meta.getSha256Checksum(), meta.getUploadedAt())));
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAuthority('document:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> download(@PathVariable Long id,
                                           @AuthenticationPrincipal OpenHcmsUserDetails principal,
                                           HttpServletRequest httpReq) throws IOException {
        DocumentMetadata meta = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        tenantAccessValidator.assertCanAccessRecord(meta.getOrganization().getId());
        byte[] bytes = storageProvider.read(meta.getStorageKey());
        auditLogService.record(meta.getOrganization().getId(), principal.getUserId(), principal.getEmail(),
                "DOCUMENT_DOWNLOADED", "DOCUMENT", String.valueOf(meta.getId()), AuditOutcome.SUCCESS, null,
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getOriginalFilename() + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(meta.getMimeType()))
                .body(bytes);
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record DocumentDto(Long id, String originalFilename, String mimeType, long sizeBytes, String sha256Checksum, Instant uploadedAt) {}
}
