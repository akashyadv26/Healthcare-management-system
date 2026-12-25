package com.openhcms.pricing.service;

import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.pricing.entity.ComplianceRequirement;
import com.openhcms.pricing.repository.ComplianceRequirementRepository;
import com.openhcms.security.TenantAccessValidator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class ComplianceService {

    private final ComplianceRequirementRepository repository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;

    public ComplianceService(ComplianceRequirementRepository repository,
                             OrganizationService organizationService,
                             TenantAccessValidator tenantAccessValidator) {
        this.repository = repository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @Transactional(readOnly = true)
    public List<ComplianceDto> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return repository.findAllByOrganizationIdOrderByCategoryAscTitleAsc(orgId).stream().map(this::toDto).toList();
    }

    @Transactional
    public ComplianceDto create(Long requestedOrgId, ComplianceRequest req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        ComplianceRequirement c = new ComplianceRequirement();
        c.setOrganization(org);
        apply(c, req);
        return toDto(repository.save(c));
    }

    @Transactional
    public ComplianceDto update(Long id, ComplianceRequest req) {
        ComplianceRequirement c = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compliance item not found"));
        tenantAccessValidator.assertCanAccessRecord(c.getOrganization().getId());
        apply(c, req);
        return toDto(repository.save(c));
    }

    private void apply(ComplianceRequirement c, ComplianceRequest req) {
        c.setTitle(req.title().trim());
        c.setCategory(req.category().trim().toUpperCase());
        c.setDescription(req.description());
        c.setSourceCitation(req.sourceCitation());
        c.setEffectiveDate(req.effectiveDate());
        c.setReviewDate(req.reviewDate());
        c.setStatus(req.status() != null ? req.status().trim().toUpperCase() : "PENDING");
        c.setEvidenceNotes(req.evidenceNotes());
    }

    private ComplianceDto toDto(ComplianceRequirement c) {
        return new ComplianceDto(c.getId(), c.getOrganization().getId(), c.getTitle(), c.getCategory(),
                c.getDescription(), c.getSourceCitation(), c.getEffectiveDate(), c.getReviewDate(),
                c.getStatus(), c.getEvidenceNotes(), c.getUpdatedAt());
    }

    public record ComplianceRequest(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 40) String category,
            String description,
            @Size(max = 255) String sourceCitation,
            LocalDate effectiveDate,
            LocalDate reviewDate,
            @Size(max = 30) String status,
            String evidenceNotes
    ) {}

    public record ComplianceDto(Long id, Long organizationId, String title, String category, String description,
                                String sourceCitation, LocalDate effectiveDate, LocalDate reviewDate,
                                String status, String evidenceNotes, Instant updatedAt) {}
}
