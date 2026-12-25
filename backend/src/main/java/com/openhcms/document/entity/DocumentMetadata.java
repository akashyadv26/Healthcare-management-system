package com.openhcms.document.entity;

import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "documents")
public class DocumentMetadata {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @Column(name = "owner_type", length = 40, nullable = false) private String ownerType;
    @Column(name = "owner_id", nullable = false) private Long ownerId;
    @Column(name = "original_filename", length = 255, nullable = false) private String originalFilename;
    @Column(name = "mime_type", length = 120, nullable = false) private String mimeType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(name = "sha256_checksum", length = 64, nullable = false) private String sha256Checksum;
    @Column(name = "storage_provider", length = 30, nullable = false) private String storageProvider = "LOCAL";
    @Column(name = "storage_key", length = 500, nullable = false) private String storageKey;
    @Column(name = "uploaded_by_user_id", nullable = false) private Long uploadedByUserId;
    @Column(name = "uploaded_at", nullable = false) private Instant uploadedAt = Instant.now();

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public String getOwnerType() { return ownerType; }
    public void setOwnerType(String t) { this.ownerType = t; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long id) { this.ownerId = id; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String n) { this.originalFilename = n; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String m) { this.mimeType = m; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long s) { this.sizeBytes = s; }
    public String getSha256Checksum() { return sha256Checksum; }
    public void setSha256Checksum(String c) { this.sha256Checksum = c; }
    public String getStorageProvider() { return storageProvider; }
    public void setStorageProvider(String p) { this.storageProvider = p; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String k) { this.storageKey = k; }
    public Long getUploadedByUserId() { return uploadedByUserId; }
    public void setUploadedByUserId(Long u) { this.uploadedByUserId = u; }
    public Instant getUploadedAt() { return uploadedAt; }
}
