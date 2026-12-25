package com.openhcms.settings.dto;

import java.time.Instant;

public record SettingResponse(
        Long id,
        String settingKey,
        String settingValue,
        String valueType,
        String description,
        Instant updatedAt
) {
}
