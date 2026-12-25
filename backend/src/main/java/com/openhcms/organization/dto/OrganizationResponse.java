package com.openhcms.organization.dto;

import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.entity.OrganizationType;

import java.time.Instant;

public record OrganizationResponse(
        Long id,
        String name,
        String slug,
        OrganizationType organizationType,
        String registrationNumber,
        String licenseNumber,
        String email,
        String phone,
        String addressLine1,
        String addressLine2,
        String city,
        String district,
        String state,
        String country,
        String postalCode,
        String logoUrl,
        String defaultLanguageCode,
        String enabledLanguages,
        String timezone,
        String currency,
        OrganizationStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
