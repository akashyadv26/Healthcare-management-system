package com.openhcms.organization.repository;

import com.openhcms.organization.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findBySlugAndDeletedAtIsNull(String slug);
    boolean existsBySlug(String slug);
    long countByDeletedAtIsNull();
}
