package com.openhcms.localization.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.localization.dto.LanguageResponse;
import com.openhcms.localization.service.LanguageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/meta/languages")
@Tag(name = "Metadata", description = "Public reference metadata")
public class LanguageController {

    private final LanguageService languageService;

    public LanguageController(LanguageService languageService) {
        this.languageService = languageService;
    }

    @GetMapping
    @Operation(summary = "List active supported languages")
    public ResponseEntity<ApiResponse<List<LanguageResponse>>> listActiveLanguages() {
        return ResponseEntity.ok(ApiResponse.ok(languageService.getActiveLanguages()));
    }
}
