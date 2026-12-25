package com.openhcms.document.repository;

import com.openhcms.document.entity.DocumentMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentRepository extends JpaRepository<DocumentMetadata, Long> {
    List<DocumentMetadata> findAllByOrganizationIdAndOwnerTypeAndOwnerId(Long orgId, String ownerType, Long ownerId);
}
