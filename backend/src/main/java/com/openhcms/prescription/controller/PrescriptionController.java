package com.openhcms.prescription.controller;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.common.ApiResponse;
import com.openhcms.common.RequestUtils;
import com.openhcms.consultation.entity.Consultation;
import com.openhcms.consultation.service.ConsultationService;
import com.openhcms.prescription.entity.Prescription;
import com.openhcms.prescription.entity.PrescriptionItem;
import com.openhcms.prescription.repository.PrescriptionRepository;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/prescriptions")
@Tag(name = "Prescriptions", description = "Doctor prescriptions (never auto-translated)")
public class PrescriptionController {

    private final PrescriptionRepository repository;
    private final ConsultationService consultationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public PrescriptionController(PrescriptionRepository repository,
                                  ConsultationService consultationService,
                                  TenantAccessValidator tenantAccessValidator,
                                  AuditLogService auditLogService) {
        this.repository = repository;
        this.consultationService = consultationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('prescription:read')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<PrescriptionResponse>>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Long patientId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(organizationId);
        List<PrescriptionResponse> list = repository.findAllDetailed(orgId, patientId).stream().map(this::toDto).toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('prescription:write')")
    @Transactional
    public ResponseEntity<ApiResponse<PrescriptionResponse>> create(
            @Valid @RequestBody PrescriptionRequest req,
            @AuthenticationPrincipal OpenHcmsUserDetails principal,
            HttpServletRequest httpReq) {
        Consultation c = consultationService.requireAccessible(req.consultationId());
        Prescription rx = new Prescription();
        rx.setOrganization(c.getOrganization());
        rx.setConsultation(c);
        rx.setPatient(c.getPatient());
        rx.setDoctor(c.getDoctor());
        rx.setPrescriptionNumber("RX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rx.setGeneralInstructions(req.generalInstructions());
        rx.setIssuedAt(Instant.now());

        for (ItemDto i : req.items()) {
            PrescriptionItem item = new PrescriptionItem();
            item.setPrescription(rx);
            item.setMedicineName(i.medicineName().trim());
            item.setDosage(i.dosage().trim());
            item.setFrequency(i.frequency().trim());
            item.setDuration(i.duration().trim());
            item.setInstructions(i.instructions());
            rx.getItems().add(item);
        }
        rx = repository.save(rx);

        auditLogService.record(c.getOrganization().getId(), TenantContext.getUserId(), principal.getEmail(),
                "PRESCRIPTION_CREATED", "PRESCRIPTION", String.valueOf(rx.getId()),
                AuditOutcome.SUCCESS, Map.of("prescriptionNumber", rx.getPrescriptionNumber()),
                RequestUtils.extractClientIp(httpReq), RequestUtils.extractUserAgent(httpReq));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Prescription created", toDto(rx)));
    }

    private PrescriptionResponse toDto(Prescription rx) {
        List<ItemDto> items = rx.getItems().stream()
                .map(i -> new ItemDto(i.getMedicineName(), i.getDosage(), i.getFrequency(), i.getDuration(), i.getInstructions()))
                .toList();
        return new PrescriptionResponse(rx.getId(), rx.getPrescriptionNumber(), rx.getConsultation().getId(),
                rx.getPatient().getId(), rx.getPatient().getFullName(),
                rx.getDoctor().getId(), rx.getDoctor().getFullName(),
                rx.getGeneralInstructions(), rx.getIssuedAt(), items);
    }

    public record ItemDto(@NotBlank String medicineName, @NotBlank String dosage,
                          @NotBlank String frequency, @NotBlank String duration, String instructions) {}
    public record PrescriptionRequest(@NotNull Long consultationId, String generalInstructions,
                                      @NotEmpty List<@Valid ItemDto> items) {}
    public record PrescriptionResponse(Long id, String prescriptionNumber, Long consultationId,
                                       Long patientId, String patientName, Long doctorId, String doctorName,
                                       String generalInstructions, Instant issuedAt, List<ItemDto> items) {}
}
