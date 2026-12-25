package com.openhcms.pricing.repository;

import com.openhcms.pricing.entity.ComplianceRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplianceRequirementRepository extends JpaRepository<ComplianceRequirement, Long> {
    List<ComplianceRequirement> findAllByOrganizationIdOrderByCategoryAscTitleAsc(Long organizationId);
}
