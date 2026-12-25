package com.openhcms.localization.dto;

public record LanguageResponse(
        String code,
        String name,
        String nativeName,
        boolean rtl,
        int displayOrder
) {
}
