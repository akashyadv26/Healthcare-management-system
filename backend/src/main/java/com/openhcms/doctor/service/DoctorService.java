package com.openhcms.doctor.service;

import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.doctor.entity.Doctor;
import com.openhcms.doctor.repository.DoctorRepository;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final OrganizationService organizationService;
    private final BranchRepository branchRepository;
    private final TenantAccessValidator tenantAccessValidator;

    public DoctorService(DoctorRepository doctorRepository,
                         OrganizationService organizationService,
                         BranchRepository branchRepository,
                         TenantAccessValidator tenantAccessValidator) {
        this.doctorRepository = doctorRepository;
        this.organizationService = organizationService;
        this.branchRepository = branchRepository;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return doctorRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByFullNameAsc(orgId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public DoctorResponse create(Long requestedOrgId, DoctorRequest req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        Doctor d = new Doctor();
        d.setOrganization(org);
        apply(d, req, orgId);
        return toResponse(doctorRepository.save(d));
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorRequest req) {
        Doctor d = requireAccessible(id);
        apply(d, req, d.getOrganization().getId());
        return toResponse(doctorRepository.save(d));
    }

    public Doctor requireAccessible(Long id) {
        Doctor d = doctorRepository.findById(id)
                .filter(x -> x.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        tenantAccessValidator.assertCanAccessRecord(d.getOrganization().getId());
        return d;
    }

    private void apply(Doctor d, DoctorRequest r, Long orgId) {
        d.setFullName(r.fullName().trim());
        d.setQualification(r.qualification());
        d.setSpecialization(r.specialization().trim());
        d.setRegistrationNumber(r.registrationNumber());
        d.setExperienceYears(r.experienceYears() != null ? r.experienceYears() : 0);
        d.setConsultationFee(r.consultationFee() != null ? r.consultationFee() : BigDecimal.ZERO);
        d.setWorkingHours(r.workingHours());
        d.setSlotDurationMinutes(r.slotDurationMinutes() != null ? r.slotDurationMinutes() : 15);
        d.setActive(r.active() == null || r.active());
        if (r.defaultBranchId() != null) {
            Branch branch = branchRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(r.defaultBranchId(), orgId)
                    .orElseThrow(() -> new BadRequestException("Branch does not belong to this organization"));
            d.setDefaultBranch(branch);
        }
    }

    private DoctorResponse toResponse(Doctor d) {
        return new DoctorResponse(d.getId(), d.getOrganization().getId(),
                d.getDefaultBranch() != null ? d.getDefaultBranch().getId() : null,
                d.getDefaultBranch() != null ? d.getDefaultBranch().getName() : null,
                d.getFullName(), d.getQualification(), d.getSpecialization(), d.getRegistrationNumber(),
                d.getExperienceYears(), d.getConsultationFee(), d.getWorkingHours(),
                d.getSlotDurationMinutes(), d.isActive());
    }

    public record DoctorRequest(
            Long defaultBranchId,
            @NotBlank @Size(max = 180) String fullName,
            @Size(max = 200) String qualification,
            @NotBlank @Size(max = 150) String specialization,
            @Size(max = 100) String registrationNumber,
            @Min(0) Integer experienceYears,
            @DecimalMin("0.00") BigDecimal consultationFee,
            @Size(max = 255) String workingHours,
            @Min(5) Integer slotDurationMinutes,
            Boolean active
    ) {}

    public record DoctorResponse(Long id, Long organizationId, Long defaultBranchId, String defaultBranchName,
                                 String fullName, String qualification, String specialization, String registrationNumber,
                                 int experienceYears, BigDecimal consultationFee, String workingHours,
                                 int slotDurationMinutes, boolean active) {}
}
