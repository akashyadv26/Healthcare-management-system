package com.openhcms.medicalrecord.controller;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.medicalrecord.entity.MedicalRecord;
import com.openhcms.medicalrecord.repository.MedicalRecordRepository;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.service.PatientService;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantContext;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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
import java.util.Map;

@RestController
@RequestMapping("/api/v1/medical-records")
@Tag(name = "Medical Records", description = "Protected patient clinical and nursing notes with strict audit logging")
public class MedicalRecordController {

    private final MedicalRecordRepository repository;
    private final PatientService patientService;
    private final AuditLogService auditLogService;

    public MedicalRecordController(MedicalRecordRepository repository,
                                   PatientService patientService,
                                   AuditLogService auditLogService) {
        this.repository = repository;
        this.patientService = patientService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAuthority('medical_record:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<MedicalRecordDto>>> listForPatient(
            @PathVariable Long patientId,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpReq) {
        Patient patient = patientService.requireAccessible(patientId);
        auditLogService.record(patient.getOrganization().getId(), TenantContext.getUserId(), principal.getEmail(),
                "MEDICAL_RECORD_ACCESSED", "PATIENT", String.valueOf(patient.getId()),
                AuditOutcome.SUCCESS, null, RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        List<MedicalRecordDto> records = repository
                .findAllByOrganizationIdAndPatientIdOrderByRecordedAtDesc(patient.getOrganization().getId(), patientId)
                .stream().map(this::toDto).toList();
        return ResponseEntity.ok(ApiResponse.ok(records));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('medical_record:write')")
    @Transactional
    public ResponseEntity<ApiResponse<MedicalRecordDto>> create(
            @Valid @RequestBody MedicalRecordRequest req,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpReq) {
        Patient patient = patientService.requireAccessible(req.patientId());
        MedicalRecord r = new MedicalRecord();
        r.setOrganization(patient.getOrganization());
        r.setPatient(patient);
        r.setConsultationId(req.consultationId());
        r.setRecordedByUserId(principal.getUserId());
        r.setRecordType(req.recordType() != null ? req.recordType().trim().toUpperCase() : "CLINICAL_NOTE");
        r.setTitle(req.title().trim());
        r.setContent(req.content());
        r.setRecordedAt(Instant.now());
        r = repository.save(r);

        auditLogService.record(patient.getOrganization().getId(), principal.getUserId(), principal.getEmail(),
                "MEDICAL_RECORD_CREATED", "MEDICAL_RECORD", String.valueOf(r.getId()),
                AuditOutcome.SUCCESS, Map.of("patientId", patient.getId(), "type", r.getRecordType()),
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Medical record added", toDto(r)));
    }

    private MedicalRecordDto toDto(MedicalRecord r) {
        return new MedicalRecordDto(r.getId(), r.getPatient().getId(), r.getConsultationId(),
                r.getRecordedByUserId(), r.getRecordType(), r.getTitle(), r.getContent(), r.getRecordedAt());
    }

    public record MedicalRecordRequest(@NotNull Long patientId, Long consultationId, String recordType,
                                       @NotBlank String title, @NotBlank String content) {}
    public record MedicalRecordDto(Long id, Long patientId, Long consultationId, Long recordedByUserId,
                                   String recordType, String title, String content, Instant recordedAt) {}
}
