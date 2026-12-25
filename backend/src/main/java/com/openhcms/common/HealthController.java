package com.openhcms.common;

import com.openhcms.config.AppProperties;
import com.openhcms.localization.service.LanguageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Public application health and deployment metadata")
public class HealthController {

    private final AppProperties appProperties;
    private final LanguageService languageService;

    public HealthController(AppProperties appProperties, LanguageService languageService) {
        this.appProperties = appProperties;
        this.languageService = languageService;
    }

    @GetMapping
    @Operation(summary = "Check OpenHCMS API health")
    public ResponseEntity<ApiResponse<HealthStatusResponse>> health() {
        List<String> languages = languageService.getActiveLanguageCodes();
        HealthStatusResponse status = new HealthStatusResponse(
                "UP",
                "OpenHCMS",
                appProperties.getVersion(),
                appProperties.getDeploymentMode(),
                languages
        );
        return ResponseEntity.ok(ApiResponse.ok("OpenHCMS API is running", status));
    }

    public record HealthStatusResponse(
            String status,
            String service,
            String version,
            String deploymentMode,
            List<String> supportedLanguages
    ) {
    }
}
