package com.openhcms.auth.dto;

public record LogoutRequest(
        String refreshToken,
        boolean revokeAll
) {
}
