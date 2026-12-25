package com.openhcms.pricing.repository;

import com.openhcms.pricing.entity.Pricing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PricingRepository extends JpaRepository<Pricing, Long> {
    @Query("""
            SELECT p FROM Pricing p
            JOIN FETCH p.service s
            LEFT JOIN FETCH s.translations
            LEFT JOIN FETCH p.branch
            WHERE p.organization.id = :orgId
            ORDER BY s.category ASC, s.defaultName ASC
            """)
    List<Pricing> findAllDetailedByOrgId(@Param("orgId") Long organizationId);

    @Query("""
            SELECT p FROM Pricing p
            JOIN FETCH p.service s
            LEFT JOIN FETCH s.translations
            LEFT JOIN FETCH p.branch
            WHERE p.organization.id = :orgId AND p.active = true AND p.published = true AND s.active = true AND s.published = true
            ORDER BY s.category ASC, s.defaultName ASC
            """)
    List<Pricing> findPublishedByOrgId(@Param("orgId") Long organizationId);
}
