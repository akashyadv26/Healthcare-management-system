package com.openhcms.services.repository;

import com.openhcms.services.entity.ServiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<ServiceEntity, Long> {
    @Query("SELECT DISTINCT s FROM ServiceEntity s LEFT JOIN FETCH s.translations WHERE s.organization.id = :orgId ORDER BY s.displayOrder ASC, s.category ASC, s.defaultName ASC")
    List<ServiceEntity> findAllWithTranslationsByOrgId(@Param("orgId") Long organizationId);

    @Query("SELECT DISTINCT s FROM ServiceEntity s LEFT JOIN FETCH s.translations WHERE s.organization.id = :orgId AND s.active = true AND s.published = true ORDER BY s.displayOrder ASC, s.category ASC, s.defaultName ASC")
    List<ServiceEntity> findPublishedByOrgId(@Param("orgId") Long organizationId);

    Optional<ServiceEntity> findByOrganizationIdAndCode(Long organizationId, String code);
}
