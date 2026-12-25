package com.openhcms.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 180) String fullName,
        @Size(max = 30) String phone,
        @Size(max = 10) String preferredLanguageCode,
        Long defaultBranchId,
        @NotBlank
        @Size(min = 10, max = 128)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^a-zA-Z0-9]).+$",
                message = "Password must include uppercase, lowercase, digit, and special character")
        String password,
        @NotEmpty Set<String> roleCodes
) {
}
