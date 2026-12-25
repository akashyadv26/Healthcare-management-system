package com.openhcms.branch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BranchRequest(
        @NotBlank @Size(max = 180) String name,
        @NotBlank @Pattern(regexp = "^[A-Z0-9_-]{2,40}$", message = "Branch code must be uppercase letters, digits, hyphen, or underscore") String code,
        @Size(max = 30) String phone,
        @Email @Size(max = 160) String email,
        @Size(max = 255) String addressLine1,
        @Size(max = 255) String addressLine2,
        @Size(max = 100) String city,
        @Size(max = 100) String district,
        @Size(max = 100) String state,
        @Size(max = 100) String country,
        @Size(max = 20) String postalCode,
        boolean mainBranch,
        Boolean active
) {
}
