package com.openhcms.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateUserRequest(
        @NotBlank @Size(max = 180) String fullName,
        @Size(max = 30) String phone,
        @Size(max = 10) String preferredLanguageCode,
        Long defaultBranchId,
        @NotEmpty Set<String> roleCodes
) {
}
