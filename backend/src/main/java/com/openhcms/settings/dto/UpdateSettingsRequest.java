package com.openhcms.settings.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateSettingsRequest(
        @NotEmpty List<@Valid SettingEntry> settings
) {
    public record SettingEntry(
            @NotBlank @Size(max = 120) String settingKey,
            @Size(max = 4000) String settingValue,
            @Size(max = 30) String valueType,
            @Size(max = 255) String description
    ) {
    }
}
