package com.openhcms.security;

import com.openhcms.exception.TenantAccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Backend guard preventing cross-organization data access.
 * Never trusts client-supplied organization IDs without verifying caller membership.
 */
@Component
public class TenantAccessValidator {

    /**
     * Resolves and validates the effective organization ID for the current authenticated user.
     * - Platform administrators must pass a target org ID for tenant-specific operations.
     * - Regular users are strictly locked to their own organization ID.
     */
    public Long requireOrganizationAccess(Long requestedOrganizationId) {
        Long callerOrgId = TenantContext.getOrganizationId();
        boolean isPlatformAdmin = TenantContext.isPlatformAdmin();

        if (isPlatformAdmin) {
            if (requestedOrganizationId != null) {
                return requestedOrganizationId;
            }
            if (callerOrgId != null) {
                return callerOrgId;
            }
            throw new TenantAccessDeniedException("Target organization ID must be specified");
        }

        if (callerOrgId == null) {
            throw new TenantAccessDeniedException("User is not associated with an active organization");
        }

        if (requestedOrganizationId != null && !Objects.equals(callerOrgId, requestedOrganizationId)) {
            throw new TenantAccessDeniedException("Cross-organization access is denied");
        }

        return callerOrgId;
    }

    /**
     * Asserts that the current caller may access a record owned by {@code recordOrganizationId}.
     */
    public void assertCanAccessRecord(Long recordOrganizationId) {
        if (TenantContext.isPlatformAdmin()) {
            return;
        }
        Long callerOrgId = TenantContext.getOrganizationId();
        if (callerOrgId == null || !Objects.equals(callerOrgId, recordOrganizationId)) {
            throw new TenantAccessDeniedException("Cross-organization access is denied");
        }
    }
}
