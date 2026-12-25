package com.openhcms.security;

import com.openhcms.exception.TenantAccessDeniedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantAccessValidatorTest {

    private final TenantAccessValidator validator = new TenantAccessValidator();

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void regularUserCanAccessOwnOrganizationOnly() {
        TenantContext.set(10L, 100L, false);

        assertThat(validator.requireOrganizationAccess(null)).isEqualTo(100L);
        assertThat(validator.requireOrganizationAccess(100L)).isEqualTo(100L);
        assertThatThrownBy(() -> validator.requireOrganizationAccess(200L))
                .isInstanceOf(TenantAccessDeniedException.class);
        assertThatThrownBy(() -> validator.assertCanAccessRecord(200L))
                .isInstanceOf(TenantAccessDeniedException.class);
    }

    @Test
    void regularUserWithoutOrganizationIsDenied() {
        TenantContext.set(11L, null, false);

        assertThatThrownBy(() -> validator.requireOrganizationAccess(100L))
                .isInstanceOf(TenantAccessDeniedException.class);
        assertThatThrownBy(() -> validator.assertCanAccessRecord(100L))
                .isInstanceOf(TenantAccessDeniedException.class);
    }

    @Test
    void platformAdminCanAccessExplicitTargetOrganization() {
        TenantContext.set(1L, null, true);

        assertThat(validator.requireOrganizationAccess(200L)).isEqualTo(200L);
        validator.assertCanAccessRecord(200L);
        assertThatThrownBy(() -> validator.requireOrganizationAccess(null))
                .isInstanceOf(TenantAccessDeniedException.class);
    }
}
