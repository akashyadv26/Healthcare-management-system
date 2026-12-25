package com.openhcms.branch.dto;

public record BranchSummaryResponse(
        Long id,
        String name,
        String code,
        boolean mainBranch,
        boolean active
) {
}
