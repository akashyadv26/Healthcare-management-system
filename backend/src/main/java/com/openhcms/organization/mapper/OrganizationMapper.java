package com.openhcms.organization.mapper;

import com.openhcms.organization.dto.OrganizationResponse;
import com.openhcms.organization.entity.Organization;
import org.springframework.stereotype.Component;

@Component
public class OrganizationMapper {

    public OrganizationResponse toResponse(Organization o) {
        return new OrganizationResponse(
                o.getId(),
                o.getName(),
                o.getSlug(),
                o.getOrganizationType(),
                o.getRegistrationNumber(),
                o.getLicenseNumber(),
                o.getEmail(),
                o.getPhone(),
                o.getAddressLine1(),
                o.getAddressLine2(),
                o.getCity(),
                o.getDistrict(),
                o.getState(),
                o.getCountry(),
                o.getPostalCode(),
                o.getLogoUrl(),
                o.getDefaultLanguageCode(),
                o.getEnabledLanguages(),
                o.getTimezone(),
                o.getCurrency(),
                o.getStatus(),
                o.getCreatedAt(),
                o.getUpdatedAt()
        );
    }
}
