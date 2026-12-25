package com.openhcms.consultation.service;

import com.openhcms.appointment.entity.Appointment;
import com.openhcms.appointment.service.AppointmentService;
import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.consultation.entity.Consultation;
import com.openhcms.consultation.repository.ConsultationRepository;
import com.openhcms.doctor.entity.Doctor;
import com.openhcms.doctor.service.DoctorService;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.service.PatientService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ConsultationService {

    private final ConsultationRepository repository;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public ConsultationService(ConsultationRepository repository,
                               AppointmentService appointmentService,
                               PatientService patientService,
                               DoctorService doctorService,
                               OrganizationService organizationService,
                               TenantAccessValidator tenantAccessValidator,
                               AuditLogService auditLogService) {
        this.repository = repository;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return repository.findAllDetailedByOrgId(orgId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ConsultationResponse create(Long requestedOrgId, ConsultationRequest req, String actorEmail, String ip, String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        Patient patient = patientService.requireAccessible(req.patientId());
        Doctor doctor = doctorService.requireAccessible(req.doctorId());

        Consultation c = new Consultation();
        c.setOrganization(org);
        c.setPatient(patient);
        c.setDoctor(doctor);
        if (req.appointmentId() != null) {
            Appointment appt = appointmentService.requireAccessible(req.appointmentId());
            appt.setStatus("COMPLETED");
            c.setAppointment(appt);
        }
        c.setSymptoms(req.symptoms());
        c.setDiagnosis(req.diagnosis());
        c.setClinicalNotes(req.clinicalNotes());
        c.setObservations(req.observations());
        c.setFollowUpDate(req.followUpDate());
        c.setConsultationDate(Instant.now());
        c = repository.save(c);

        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail, "CONSULTATION_CREATED", "CONSULTATION",
                String.valueOf(c.getId()), AuditOutcome.SUCCESS, Map.of("patientId", patient.getId()), ip, ua);
        return toResponse(c);
    }

    public Consultation requireAccessible(Long id) {
        Consultation c = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        tenantAccessValidator.assertCanAccessRecord(c.getOrganization().getId());
        return c;
    }

    private ConsultationResponse toResponse(Consultation c) {
        return new ConsultationResponse(c.getId(), c.getOrganization().getId(),
                c.getAppointment() != null ? c.getAppointment().getId() : null,
                c.getPatient().getId(), c.getPatient().getFullName(),
                c.getDoctor().getId(), c.getDoctor().getFullName(),
                c.getSymptoms(), c.getDiagnosis(), c.getClinicalNotes(), c.getObservations(),
                c.getFollowUpDate(), c.getConsultationDate());
    }

    public record ConsultationRequest(Long appointmentId, @NotNull Long patientId, @NotNull Long doctorId,
                                      String symptoms, String diagnosis, String clinicalNotes, String observations,
                                      LocalDate followUpDate) {}

    public record ConsultationResponse(Long id, Long organizationId, Long appointmentId, Long patientId, String patientName,
                                       Long doctorId, String doctorName, String symptoms, String diagnosis,
                                       String clinicalNotes, String observations, LocalDate followUpDate,
                                       Instant consultationDate) {}
}
