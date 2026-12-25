package com.openhcms.organization.dto;

import com.openhcms.organization.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(
        @NotBlank @Size(max = 200) String name,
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
        @Size(max = 500) String logoUrl,
        @NotBlank @Size(max = 10) String defaultLanguageCode,
        @NotBlank @Size(max = 100) String enabledLanguages,
        @NotBlank @Size(max = 64) String timezone,
        @NotBlank @Size(max = 10) String currency
) {
}
