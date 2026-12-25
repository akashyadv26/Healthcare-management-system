package com.openhcms.organization.dto;

import com.openhcms.organization.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOrganizationRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must be lowercase letters, digits, and hyphens") @Size(min = 2, max = 120) String slug,
        @NotNull OrganizationType organizationType,
        @Size(max = 100) String registrationNumber,
        @Size(max = 100) String licenseNumber,
        @Email @Size(max = 160) String email,
        @Size(max = 30) String phone,
        @Size(max = 255) String addressLine1,
        @Size(max = 255) String addressLine2,
        @Size(max = 100) String city,
        @Size(max = 100) String district,
        @Size(max = 100) String state,
        @Size(max = 100) String country,
        @Size(max = 20) String postalCode,
        @Size(max = 10) String defaultLanguageCode,
        @Size(max = 100) String enabledLanguages,
        @Size(max = 64) String timezone,
        @Size(max = 10) String currency,
        @NotBlank @Size(max = 180) String mainBranchName,
        @NotBlank @Pattern(regexp = "^[A-Z0-9_-]{2,40}$") String mainBranchCode
) {
}
