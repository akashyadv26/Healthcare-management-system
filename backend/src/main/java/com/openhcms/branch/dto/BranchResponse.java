package com.openhcms.branch.dto;

import java.time.Instant;

public record BranchResponse(
        Long id,
        Long organizationId,
        String name,
        String code,
        String phone,
        String email,
        String addressLine1,
        String addressLine2,
        String city,
        String district,
        String state,
        String country,
        String postalCode,
        boolean mainBranch,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
