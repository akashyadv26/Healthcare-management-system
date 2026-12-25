package com.openhcms.user.dto;

import com.openhcms.branch.dto.BranchSummaryResponse;
import com.openhcms.organization.dto.OrganizationSummaryResponse;

import java.time.Instant;
import java.util.List;

public record UserProfileResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        String preferredLanguageCode,
        boolean platformAdmin,
        boolean active,
        Instant lastLoginAt,
        OrganizationSummaryResponse organization,
        BranchSummaryResponse defaultBranch,
        List<String> roles,
        List<String> permissions
) {
}
