package com.openhcms.role.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateRoleRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9_]{3,64}$", message = "Role code must be uppercase letters, digits, or underscores") String code,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 255) String description,
        @NotEmpty Set<String> permissionCodes
) {
}
