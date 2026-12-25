package com.openhcms.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openhcms.audit.dto.AuditLogResponse;
import com.openhcms.audit.entity.AuditLog;
import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.repository.AuditLogRepository;
import com.openhcms.common.CorrelationIdFilter;
import com.openhcms.common.PagedResponse;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final TenantAccessValidator tenantAccessValidator;

    public AuditLogService(AuditLogRepository auditLogRepository,
                           ObjectMapper objectMapper,
                           TenantAccessValidator tenantAccessValidator) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    /**
     * Uses REQUIRES_NEW so failed authentication or denied access events persist even if outer transactions roll back.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long organizationId,
                       Long userId,
                       String actorEmail,
                       String action,
                       String entityType,
                       String entityId,
                       AuditOutcome outcome,
                       Map<String, ?> metadata,
                       String ipAddress,
                       String userAgent) {
        AuditLog entry = new AuditLog();
        entry.setOrganizationId(organizationId);
        entry.setUserId(userId);
        entry.setActorEmail(actorEmail);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setOutcome(outcome != null ? outcome : AuditOutcome.SUCCESS);
        entry.setIpAddress(ipAddress);
        entry.setUserAgent(userAgent);
        entry.setCorrelationId(MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY));
        if (metadata != null && !metadata.isEmpty()) {
            try {
                entry.setMetadataJson(objectMapper.writeValueAsString(metadata));
            } catch (JsonProcessingException ex) {
                log.warn("Failed to serialize audit metadata for action {}", action);
            }
        }
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogResponse> searchLogs(Long requestedOrgId,
                                                      String action,
                                                      String entityType,
                                                      Pageable pageable) {
        Long effectiveOrgId;
        if (TenantContext.isPlatformAdmin()) {
            effectiveOrgId = requestedOrgId;
        } else {
            effectiveOrgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        }

        String normalizedAction = StringUtils.hasText(action) ? action.trim() : null;
        String normalizedEntity = StringUtils.hasText(entityType) ? entityType.trim() : null;

        Page<AuditLogResponse> page = auditLogRepository
                .search(effectiveOrgId, normalizedAction, normalizedEntity, pageable)
                .map(this::toResponse);
        return PagedResponse.from(page);
    }

    private AuditLogResponse toResponse(AuditLog a) {
        return new AuditLogResponse(
                a.getId(),
                a.getOrganizationId(),
                a.getUserId(),
                a.getActorEmail(),
                a.getAction(),
                a.getEntityType(),
                a.getEntityId(),
                a.getOutcome(),
                a.getMetadataJson(),
                a.getIpAddress(),
                a.getCorrelationId(),
                a.getCreatedAt()
        );
    }
}
