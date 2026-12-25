package com.openhcms.content.repository;

import com.openhcms.content.entity.WebsitePage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WebsitePageRepository extends JpaRepository<WebsitePage, Long> {
    @Query("SELECT DISTINCT p FROM WebsitePage p LEFT JOIN FETCH p.translations WHERE p.organization.id = :orgId ORDER BY p.displayOrder ASC, p.slug ASC")
    List<WebsitePage> findAllWithTranslationsByOrgId(@Param("orgId") Long organizationId);

    @Query("SELECT DISTINCT p FROM WebsitePage p LEFT JOIN FETCH p.translations WHERE p.organization.id = :orgId AND p.published = true ORDER BY p.displayOrder ASC, p.slug ASC")
    List<WebsitePage> findPublishedByOrgId(@Param("orgId") Long organizationId);

    Optional<WebsitePage> findByOrganizationIdAndSlug(Long organizationId, String slug);
}
