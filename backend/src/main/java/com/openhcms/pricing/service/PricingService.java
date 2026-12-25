package com.openhcms.pricing.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.pricing.entity.Pricing;
import com.openhcms.pricing.entity.PricingHistory;
import com.openhcms.pricing.repository.PricingHistoryRepository;
import com.openhcms.pricing.repository.PricingRepository;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import com.openhcms.services.entity.ServiceEntity;
import com.openhcms.services.service.ServiceCatalogService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class PricingService {

    private final PricingRepository pricingRepository;
    private final PricingHistoryRepository historyRepository;
    private final ServiceCatalogService serviceCatalogService;
    private final OrganizationService organizationService;
    private final BranchRepository branchRepository;
    private final TenantAccessValidator tenantAccessValidator;
    private final AuditLogService auditLogService;

    public PricingService(PricingRepository pricingRepository,
                          PricingHistoryRepository historyRepository,
                          ServiceCatalogService serviceCatalogService,
                          OrganizationService organizationService,
                          BranchRepository branchRepository,
                          TenantAccessValidator tenantAccessValidator,
                          AuditLogService auditLogService) {
        this.pricingRepository = pricingRepository;
        this.historyRepository = historyRepository;
        this.serviceCatalogService = serviceCatalogService;
        this.organizationService = organizationService;
        this.branchRepository = branchRepository;
        this.tenantAccessValidator = tenantAccessValidator;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PricingResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return pricingRepository.findAllDetailedByOrgId(orgId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PricingHistoryResponse> getHistory(Long pricingId) {
        Pricing pricing = requireAccessiblePricing(pricingId);
        return historyRepository.findAllByPricingIdOrderByChangedAtDescIdDesc(pricing.getId()).stream()
                .map(h -> new PricingHistoryResponse(h.getId(), h.getPricingId(), h.getPreviousAmount(),
                        h.getNewAmount(), h.getCurrency(), h.getEffectiveFrom(), h.getChangeReason(),
                        h.getChangedByEmail(), h.getChangedAt()))
                .toList();
    }

    @Transactional
    public PricingResponse create(Long requestedOrgId, PricingRequest req, String actorEmail, String ip, String ua) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        ServiceEntity service = serviceCatalogService.requireAccessibleService(req.serviceId());
        if (!service.getOrganization().getId().equals(orgId)) {
            throw new BadRequestException("Service does not belong to this organization");
        }

        Branch branch = resolveBranch(req.branchId(), orgId);

        Pricing p = new Pricing();
        p.setOrganization(org);
        p.setService(service);
        p.setBranch(branch);
        p.setDoctorId(req.doctorId());
        p.setAmount(req.amount());
        p.setCurrency(req.currency() != null ? req.currency().trim().toUpperCase() : org.getCurrency());
        p.setEffectiveFrom(req.effectiveFrom() != null ? req.effectiveFrom() : LocalDate.now());
        p.setEffectiveUntil(req.effectiveUntil());
        p.setActive(req.active() == null || req.active());
        p.setPublished(Boolean.TRUE.equals(req.published()));
        p.setNotes(req.notes());
        p.setUpdatedByUserId(TenantContext.getUserId());
        p = pricingRepository.save(p);

        recordHistory(p, null, req.changeReason() != null ? req.changeReason() : "Initial price", actorEmail);
        auditLogService.record(orgId, TenantContext.getUserId(), actorEmail, "PRICE_CREATED", "PRICING",
                String.valueOf(p.getId()), AuditOutcome.SUCCESS, Map.of("amount", p.getAmount(), "service", service.getCode()), ip, ua);
        return toResponse(p);
    }

    @Transactional
    public PricingResponse update(Long id, PricingRequest req, String actorEmail, String ip, String ua) {
        Pricing p = requireAccessiblePricing(id);
        BigDecimal previousAmount = p.getAmount();

        p.setAmount(req.amount());
        p.setEffectiveFrom(req.effectiveFrom() != null ? req.effectiveFrom() : p.getEffectiveFrom());
        p.setEffectiveUntil(req.effectiveUntil());
        if (req.active() != null) p.setActive(req.active());
        if (req.published() != null) p.setPublished(req.published());
        if (req.notes() != null) p.setNotes(req.notes());
        p.setUpdatedByUserId(TenantContext.getUserId());
        p = pricingRepository.save(p);

        // Preserve immutable price history whenever amount or effective date changes
        recordHistory(p, previousAmount, req.changeReason() != null ? req.changeReason() : "Price updated", actorEmail);
        auditLogService.record(p.getOrganization().getId(), TenantContext.getUserId(), actorEmail, "PRICE_UPDATED", "PRICING",
                String.valueOf(p.getId()), AuditOutcome.SUCCESS,
                Map.of("previousAmount", previousAmount, "newAmount", p.getAmount()), ip, ua);
        return toResponse(p);
    }

    @Transactional
    public PricingResponse setPublished(Long id, boolean published, String actorEmail, String ip, String ua) {
        Pricing p = requireAccessiblePricing(id);
        p.setPublished(published);
        p = pricingRepository.save(p);
        auditLogService.record(p.getOrganization().getId(), TenantContext.getUserId(), actorEmail,
                published ? "PRICE_PUBLISHED" : "PRICE_UNPUBLISHED", "PRICING", String.valueOf(p.getId()),
                AuditOutcome.SUCCESS, Map.of("published", published), ip, ua);
        return toResponse(p);
    }

    private Pricing requireAccessiblePricing(Long id) {
        Pricing p = pricingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pricing record not found"));
        tenantAccessValidator.assertCanAccessRecord(p.getOrganization().getId());
        return p;
    }

    private Branch resolveBranch(Long branchId, Long orgId) {
        if (branchId == null) return null;
        return branchRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(branchId, orgId)
                .orElseThrow(() -> new BadRequestException("Branch does not belong to this organization"));
    }

    private void recordHistory(Pricing p, BigDecimal prev, String reason, String actorEmail) {
        PricingHistory h = new PricingHistory();
        h.setPricingId(p.getId());
        h.setOrganizationId(p.getOrganization().getId());
        h.setServiceId(p.getService().getId());
        h.setPreviousAmount(prev);
        h.setNewAmount(p.getAmount());
        h.setCurrency(p.getCurrency());
        h.setEffectiveFrom(p.getEffectiveFrom());
        h.setChangeReason(reason);
        h.setChangedByUserId(TenantContext.getUserId());
        h.setChangedByEmail(actorEmail);
        historyRepository.save(h);
    }

    private PricingResponse toResponse(Pricing p) {
        return new PricingResponse(
                p.getId(), p.getOrganization().getId(), p.getService().getId(), p.getService().getCode(),
                p.getService().getCategory(), p.getService().getDefaultName(),
                p.getBranch() != null ? p.getBranch().getId() : null,
                p.getBranch() != null ? p.getBranch().getName() : null,
                p.getDoctorId(), p.getAmount(), p.getCurrency(),
                p.getEffectiveFrom(), p.getEffectiveUntil(), p.isActive(), p.isPublished(),
                p.getNotes(), p.getUpdatedAt()
        );
    }

    public record PricingRequest(
            @NotNull Long serviceId,
            Long branchId,
            Long doctorId,
            @NotNull @DecimalMin("0.00") BigDecimal amount,
            @Size(max = 10) String currency,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil,
            Boolean active,
            Boolean published,
            @Size(max = 500) String notes,
            @Size(max = 500) String changeReason
    ) {}

    public record PricingResponse(Long id, Long organizationId, Long serviceId, String serviceCode, String category,
                                  String serviceName, Long branchId, String branchName, Long doctorId,
                                  BigDecimal amount, String currency, LocalDate effectiveFrom, LocalDate effectiveUntil,
                                  boolean active, boolean published, String notes, Instant updatedAt) {}

    public record PricingHistoryResponse(Long id, Long pricingId, BigDecimal previousAmount, BigDecimal newAmount,
                                         String currency, LocalDate effectiveFrom, String changeReason,
                                         String changedByEmail, Instant changedAt) {}
}
