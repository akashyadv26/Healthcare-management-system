package com.openhcms.patient.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.patient.entity.ConsentRecord;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.repository.ConsentRecordRepository;
import com.openhcms.patient.service.PatientService;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/consents")
@Tag(name = "Privacy & Consent", description = "DPDP Act readiness patient consent tracking")
public class ConsentController {

    private final ConsentRecordRepository repo;
    private final PatientService patientService;
    private final LanguageService languageService;
    private final TenantAccessValidator tenantAccessValidator;

    public ConsentController(ConsentRecordRepository repo, PatientService patientService,
                             LanguageService languageService, TenantAccessValidator tenantAccessValidator) {
        this.repo = repo;
        this.patientService = patientService;
        this.languageService = languageService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAuthority('patient:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<ConsentDto>>> list(@PathVariable Long patientId) {
        Patient p = patientService.requireAccessible(patientId);
        return ResponseEntity.ok(ApiResponse.ok(
                repo.findAllByOrganizationIdAndPatientIdOrderByGrantedAtDesc(p.getOrganization().getId(), patientId)
                        .stream().map(this::toDto).toList()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('patient:write')")
    @Transactional
    public ResponseEntity<ApiResponse<ConsentDto>> grant(@Valid @RequestBody GrantReq req,
                                                         @AuthenticationPrincipal OpenHcmsUserDetails principal) {
        Patient p = patientService.requireAccessible(req.patientId());
        String lang = req.languageCode() != null ? req.languageCode().trim().toLowerCase() : "en";
        languageService.requireActiveLanguage(lang);
        ConsentRecord c = new ConsentRecord();
        c.setOrganization(p.getOrganization());
        c.setPatient(p);
        c.setPurpose(req.purpose().trim());
        c.setNoticeVersion(req.noticeVersion().trim());
        c.setLanguageCode(lang);
        c.setRecordedByUserId(principal.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Consent recorded", toDto(repo.save(c))));
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAuthority('patient:write')")
    @Transactional
    public ResponseEntity<ApiResponse<ConsentDto>> withdraw(@PathVariable Long id) {
        ConsentRecord c = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Consent record not found"));
        tenantAccessValidator.assertCanAccessRecord(c.getOrganization().getId());
        c.setWithdrawnAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("Consent withdrawn", toDto(repo.save(c))));
    }

    private ConsentDto toDto(ConsentRecord c) {
        return new ConsentDto(c.getId(), c.getPatient().getId(), c.getPurpose(), c.getNoticeVersion(),
                c.getLanguageCode(), c.getGrantedAt(), c.getWithdrawnAt());
    }

    public record GrantReq(@NotNull Long patientId, @NotBlank String purpose, @NotBlank String noticeVersion, String languageCode) {}
    public record ConsentDto(Long id, Long patientId, String purpose, String noticeVersion, String languageCode, Instant grantedAt, Instant withdrawnAt) {}
}
