package com.openhcms.organization.dto;

import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.entity.OrganizationType;

public record OrganizationSummaryResponse(
        Long id,
        String name,
        String slug,
        OrganizationType organizationType,
        String defaultLanguageCode,
        String enabledLanguages,
        String timezone,
        String currency,
        OrganizationStatus status
) {
}
