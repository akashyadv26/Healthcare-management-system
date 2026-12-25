package com.openhcms.audit.repository;

import com.openhcms.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:orgId IS NULL OR a.organizationId = :orgId)
              AND (:action IS NULL OR LOWER(a.action) = LOWER(:action))
              AND (:entityType IS NULL OR LOWER(a.entityType) = LOWER(:entityType))
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    Page<AuditLog> search(@Param("orgId") Long organizationId,
                          @Param("action") String action,
                          @Param("entityType") String entityType,
                          Pageable pageable);
}
