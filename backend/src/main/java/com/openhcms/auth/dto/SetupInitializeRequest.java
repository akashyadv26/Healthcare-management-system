package com.openhcms.auth.dto;

import com.openhcms.organization.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SetupInitializeRequest(
        @NotBlank(message = "Organization name is required")
        @Size(max = 200)
        String organizationName,

        @NotBlank(message = "Organization slug is required")
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must contain lowercase letters, digits, and hyphens only")
        @Size(min = 2, max = 120)
        String organizationSlug,

        @NotNull(message = "Organization type is required")
        OrganizationType organizationType,

        @NotBlank(message = "Default language code is required")
        @Size(max = 10)
        String defaultLanguageCode,

        @NotBlank(message = "Main branch name is required")
        @Size(max = 180)
        String mainBranchName,

        @NotBlank(message = "Main branch code is required")
        @Pattern(regexp = "^[A-Z0-9_-]{2,40}$", message = "Branch code must be uppercase letters, digits, hyphen, or underscore")
        String mainBranchCode,

        @Size(max = 100)
        String city,

        @Size(max = 100)
        String state,

        @NotBlank(message = "Administrator full name is required")
        @Size(max = 180)
        String adminFullName,

        @NotBlank(message = "Administrator email is required")
        @Email(message = "Please enter a valid administrator email")
        @Size(max = 180)
        String adminEmail,

        @NotBlank(message = "Administrator password is required")
        @Size(min = 10, max = 128, message = "Password must be between 10 and 128 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^a-zA-Z0-9]).+$",
                message = "Password must include uppercase, lowercase, digit, and special character"
        )
        String adminPassword,

        @Size(max = 30)
        String adminPhone,

        @Size(max = 256)
        String setupToken
) {
}
