package com.openhcms.common;

import java.util.Map;

/**
 * Structured error payload returned inside {@link ApiResponse} on failure.
 */
public record ApiError(
        String code,
        Map<String, String> details
) {
    public static ApiError of(String code) {
        return new ApiError(code, null);
    }

    public static ApiError of(String code, Map<String, String> details) {
        return new ApiError(code, details);
    }
}
