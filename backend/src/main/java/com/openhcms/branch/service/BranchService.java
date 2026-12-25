package com.openhcms.branch.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.branch.dto.BranchRequest;
import com.openhcms.branch.dto.BranchResponse;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final OrganizationService organizationService;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public BranchService(BranchRepository branchRepository,
                         OrganizationService organizationService,
                         TenantAccessValidator tenantAccessValidator,
                         AuditLogService auditLogService) {
        this.branchRepository = branchRepository;
        this.organizationService = organizationService;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return branchRepository.findAllByOrganizationIdAndDeletedAtIsNull(orgId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BranchResponse getById(Long branchId) {
        Branch branch = requireAccessibleBranch(branchId);
        return toResponse(branch);
    }

    @Transactional
    public BranchResponse create(Long requestedOrgId, BranchRequest request, String actorEmail, String ip, String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        String code = request.code().trim().toUpperCase();

        boolean duplicate = branchRepository.findAllByOrganizationIdAndDeletedAtIsNull(orgId).stream()
                .anyMatch(b -> b.getCode().equalsIgnoreCase(code));
        if (duplicate) {
            throw new ConflictException("Branch code already exists in this organization: " + code);
        }

        Branch branch = new Branch();
        branch.setOrganization(org);
        applyFields(branch, request, code);
        branch.setActive(request.active() == null || request.active());
        branch = branchRepository.save(branch);

        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                "BRANCH_CREATED", "BRANCH", String.valueOf(branch.getId()),
                AuditOutcome.SUCCESS, Map.of("code", code), ip, ua);
        return toResponse(branch);
    }

    @Transactional
    public BranchResponse update(Long branchId, BranchRequest request, String actorEmail, String ip, String ua) {
        Branch branch = requireAccessibleBranch(branchId);
        Long orgId = branch.getOrganization().getId();
        String code = request.code().trim().toUpperCase();

        boolean duplicate = branchRepository.findAllByOrganizationIdAndDeletedAtIsNull(orgId).stream()
                .anyMatch(b -> !b.getId().equals(branchId) && b.getCode().equalsIgnoreCase(code));
        if (duplicate) {
            throw new ConflictException("Branch code already exists in this organization: " + code);
        }

        applyFields(branch, request, code);
        if (request.active() != null) {
            if (!request.active() && branch.isMainBranch()) {
                throw new BadRequestException("Main branch cannot be deactivated directly");
            }
            branch.setActive(request.active());
        }
        branch = branchRepository.save(branch);

        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail,
                "BRANCH_UPDATED", "BRANCH", String.valueOf(branch.getId()),
                AuditOutcome.SUCCESS, Map.of("code", code), ip, ua);
        return toResponse(branch);
    }

    @Transactional
    public void deactivate(Long branchId, String actorEmail, String ip, String ua) {
        Branch branch = requireAccessibleBranch(branchId);
        if (branch.isMainBranch()) {
            throw new BadRequestException("Cannot delete the main branch");
        }
        branch.setActive(false);
        branch.setDeletedAt(Instant.now());
        branchRepository.save(branch);

        auditLogService.record(branch.getOrganization().getId(), TenantContext.getUserId(), actorEmail,
                "BRANCH_DELETED", "BRANCH", String.valueOf(branch.getId()),
                AuditOutcome.SUCCESS, Map.of("code", branch.getCode()), ip, ua);
    }

    public Branch requireAccessibleBranch(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .filter(b -> b.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        tenantAccessValidator.assertCanAccessRecord(branch.getOrganization().getId());
        return branch;
    }

    private void applyFields(Branch b, BranchRequest r, String code) {
        b.setName(r.name().trim());
        b.setCode(code);
        b.setPhone(trimOrNull(r.phone()));
        b.setEmail(trimOrNull(r.email()));
        b.setAddressLine1(trimOrNull(r.addressLine1()));
        b.setAddressLine2(trimOrNull(r.addressLine2()));
        b.setCity(trimOrNull(r.city()));
        b.setDistrict(trimOrNull(r.district()));
        b.setState(StringUtils.hasText(r.state()) ? r.state().trim() : "Maharashtra");
        b.setCountry(StringUtils.hasText(r.country()) ? r.country().trim() : "India");
        b.setPostalCode(trimOrNull(r.postalCode()));
        b.setMainBranch(r.mainBranch());
    }

    private BranchResponse toResponse(Branch b) {
        return new BranchResponse(
                b.getId(),
                b.getOrganization().getId(),
                b.getName(),
                b.getCode(),
                b.getPhone(),
                b.getEmail(),
                b.getAddressLine1(),
                b.getAddressLine2(),
                b.getCity(),
                b.getDistrict(),
                b.getState(),
                b.getCountry(),
                b.getPostalCode(),
                b.isMainBranch(),
                b.isActive(),
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }

    private String trimOrNull(String v) {
        return StringUtils.hasText(v) ? v.trim() : null;
    }
}
