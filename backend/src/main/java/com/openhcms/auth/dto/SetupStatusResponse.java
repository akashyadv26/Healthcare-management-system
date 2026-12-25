package com.openhcms.auth.dto;

public record SetupStatusResponse(
        boolean initialized,
        boolean setupTokenRequired,
        String deploymentMode
) {
}
