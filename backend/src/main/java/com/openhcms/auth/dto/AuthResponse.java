package com.openhcms.auth.dto;

import com.openhcms.user.dto.UserProfileResponse;

public record AuthResponse(
        String tokenType,
        String accessToken,
        long expiresInSeconds,
        String refreshToken,
        UserProfileResponse user
) {
    public static AuthResponse bearer(String accessToken, long expiresInMs, String refreshToken, UserProfileResponse user) {
        return new AuthResponse("Bearer", accessToken, expiresInMs / 1000L, refreshToken, user);
    }
}
