package com.openhcms.patient.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.repository.PatientRepository;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public PatientService(PatientRepository patientRepository,
                          OrganizationService organizationService,
                          TenantAccessValidator tenantAccessValidator,
                          AuditLogService auditLogService) {
        this.patientRepository = patientRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> search(Long requestedOrgId, String query) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        String q = StringUtils.hasText(query) ? query.trim() : null;
        return patientRepository.search(orgId, q).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse getById(Long id, String actorEmail, String ip, String ua) {
        Patient p = requireAccessible(id);
        auditLogService.record(p.getOrganization().getId(), TenantContext.getUserId(), actorEmail,
                "PATIENT_ACCESSED", "PATIENT", String.valueOf(p.getId()), AuditOutcome.SUCCESS, null, ip, ua);
        return toResponse(p);
    }

    @Transactional
    public PatientResponse create(Long requestedOrgId, PatientRequest req, String actorEmail, String ip, String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        Patient p = new Patient();
        p.setOrganization(org);
        p.setPatientUid("PT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        apply(p, req);
        p = patientRepository.save(p);
        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail, "PATIENT_CREATED", "PATIENT",
                String.valueOf(p.getId()), AuditOutcome.SUCCESS, Map.of("patientUid", p.getPatientUid()), ip, ua);
        return toResponse(p);
    }

    @Transactional
    public PatientResponse update(Long id, PatientRequest req, String actorEmail, String ip, String ua) {
        Patient p = requireAccessible(id);
        apply(p, req);
        p = patientRepository.save(p);
        auditLogService.record(p.getOrganization().getId(), TenantContext.getUserId(), actorEmail, "PATIENT_UPDATED", "PATIENT",
                String.valueOf(p.getId()), AuditOutcome.SUCCESS, Map.of("patientUid", p.getPatientUid()), ip, ua);
        return toResponse(p);
    }

    public Patient requireAccessible(Long id) {
        Patient p = patientRepository.findById(id)
                .filter(x -> x.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        tenantAccessValidator.assertCanAccessRecord(p.getOrganization().getId());
        return p;
    }

    private void apply(Patient p, PatientRequest r) {
        p.setFullName(r.fullName().trim());
        p.setMobileNumber(r.mobileNumber());
        p.setEmail(r.email());
        p.setDateOfBirth(r.dateOfBirth());
        p.setGender(r.gender());
        p.setAddress(r.address());
        p.setEmergencyContactName(r.emergencyContactName());
        p.setEmergencyContactPhone(r.emergencyContactPhone());
        p.setAllergies(r.allergies());
        p.setExistingConditions(r.existingConditions());
    }

    private PatientResponse toResponse(Patient p) {
        return new PatientResponse(p.getId(), p.getOrganization().getId(), p.getPatientUid(), p.getFullName(),
                p.getMobileNumber(), p.getEmail(), p.getDateOfBirth(), p.getGender(), p.getAddress(),
                p.getEmergencyContactName(), p.getEmergencyContactPhone(), p.getAllergies(),
                p.getExistingConditions(), p.getCreatedAt(), p.getUpdatedAt());
    }

    public record PatientRequest(
            @NotBlank @Size(max = 180) String fullName,
            @Size(max = 30) String mobileNumber,
            @Email @Size(max = 160) String email,
            LocalDate dateOfBirth,
            @Size(max = 20) String gender,
            String address,
            @Size(max = 160) String emergencyContactName,
            @Size(max = 30) String emergencyContactPhone,
            String allergies,
            String existingConditions
    ) {}

    public record PatientResponse(Long id, Long organizationId, String patientUid, String fullName,
                                  String mobileNumber, String email, LocalDate dateOfBirth, String gender,
                                  String address, String emergencyContactName, String emergencyContactPhone,
                                  String allergies, String existingConditions, Instant createdAt, Instant updatedAt) {}
}
