package com.openhcms.role.dto;

import java.util.List;

public record RoleResponse(
        Long id,
        String code,
        String name,
        String description,
        boolean system,
        Long organizationId,
        List<String> permissions
) {
}
