package com.openhcms.appointment.service;

import com.openhcms.appointment.entity.Appointment;
import com.openhcms.appointment.repository.AppointmentRepository;
import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.doctor.entity.Doctor;
import com.openhcms.doctor.repository.DoctorRepository;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.patient.entity.Patient;
import com.openhcms.patient.service.PatientService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientService patientService;
    private final BranchRepository branchRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorRepository doctorRepository,
                              PatientService patientService,
                              BranchRepository branchRepository,
                              OrganizationService organizationService,
                              TenantAccessValidator tenantAccessValidator,
                              AuditLogService auditLogService) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientService = patientService;
        this.branchRepository = branchRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return appointmentRepository.findAllDetailedByOrgId(orgId).stream().map(this::toResponse).toList();
    }

    /**
     * Acquires a pessimistic write lock on the doctor record to prevent concurrent double-booking.
     */
    @Transactional
    public AppointmentResponse book(Long requestedOrgId, BookRequest req, String actorEmail, String ip, String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        if (!req.scheduledEnd().isAfter(req.scheduledStart())) {
            throw new BadRequestException("Appointment end time must be after start time");
        }

        Organization org = organizationService.requireActiveEntity(orgId);
        Patient patient = patientService.requireAccessible(req.patientId());
        if (!patient.getOrganization().getId().equals(orgId)) {
            throw new BadRequestException("Patient does not belong to this organization");
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(req.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        tenantAccessValidator.assertCanAccessRecord(doctor.getOrganization().getId());
        if (!doctor.getOrganization().getId().equals(orgId)) {
            throw new BadRequestException("Doctor does not belong to this organization");
        }

        Branch branch = branchRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(req.branchId(), orgId)
                .orElseThrow(() -> new BadRequestException("Branch does not belong to this organization"));

        if (appointmentRepository.hasOverlap(doctor.getId(), req.scheduledStart(), req.scheduledEnd(), null)) {
            throw new ConflictException("Selected slot overlaps with an existing appointment for this doctor");
        }

        Appointment appt = new Appointment();
        appt.setOrganization(org);
        appt.setBranch(branch);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setAppointmentType(req.appointmentType() != null ? req.appointmentType().toUpperCase() : "IN_PERSON");
        appt.setStatus("SCHEDULED");
        appt.setScheduledStart(req.scheduledStart());
        appt.setScheduledEnd(req.scheduledEnd());
        appt.setReason(req.reason());
        appt.setNotes(req.notes());
        appt.setCreatedByUserId(TenantContext.getUserId());
        appt = appointmentRepository.save(appt);

        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail, "APPOINTMENT_BOOKED", "APPOINTMENT",
                String.valueOf(appt.getId()), AuditOutcome.SUCCESS,
                Map.of("doctorId", doctor.getId(), "patientId", patient.getId()), ip, ua);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentResponse updateStatus(Long id, String newStatus, String actorEmail, String ip, String ua) {
        Appointment appt = requireAccessible(id);
        String status = newStatus.trim().toUpperCase();
        if (!List.of("SCHEDULED", "CONFIRMED", "CHECKED_IN", "COMPLETED", "CANCELLED", "MISSED").contains(status)) {
            throw new BadRequestException("Invalid appointment status: " + status);
        }
        appt.setStatus(status);
        appt = appointmentRepository.save(appt);
        auditLogService.record(appt.getOrganization().getId(), TenantContext.getUserId(), actorEmail,
                "APPOINTMENT_STATUS_CHANGED", "APPOINTMENT", String.valueOf(appt.getId()),
                AuditOutcome.SUCCESS, Map.of("status", status), ip, ua);
        return toResponse(appt);
    }

    public Appointment requireAccessible(Long id) {
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        tenantAccessValidator.assertCanAccessRecord(a.getOrganization().getId());
        return a;
    }

    private AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getOrganization().getId(),
                a.getBranch().getId(), a.getBranch().getName(),
                a.getPatient().getId(), a.getPatient().getPatientUid(), a.getPatient().getFullName(),
                a.getDoctor().getId(), a.getDoctor().getFullName(),
                a.getAppointmentType(), a.getStatus(), a.getScheduledStart(), a.getScheduledEnd(),
                a.getReason(), a.getNotes());
    }

    public record BookRequest(
            @NotNull Long branchId,
            @NotNull Long patientId,
            @NotNull Long doctorId,
            String appointmentType,
            @NotNull Instant scheduledStart,
            @NotNull Instant scheduledEnd,
            @Size(max = 500) String reason,
            String notes
    ) {}

    public record AppointmentResponse(Long id, Long organizationId, Long branchId, String branchName,
                                      Long patientId, String patientUid, String patientName,
                                      Long doctorId, String doctorName, String appointmentType,
                                      String status, Instant scheduledStart, Instant scheduledEnd,
                                      String reason, String notes) {}
}
