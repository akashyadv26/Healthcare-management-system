package com.openhcms.permission.dto;

public record PermissionResponse(
        Long id,
        String code,
        String name,
        String moduleName,
        String description
) {
}
