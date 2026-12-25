package com.openhcms.audit.dto;

import com.openhcms.audit.entity.AuditOutcome;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long organizationId,
        Long userId,
        String actorEmail,
        String action,
        String entityType,
        String entityId,
        AuditOutcome outcome,
        String metadataJson,
        String ipAddress,
        String correlationId,
        Instant createdAt
) {
}
