package com.openhcms.services.service;

import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.localization.entity.TranslationStatus;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import com.openhcms.services.entity.ServiceEntity;
import com.openhcms.services.entity.ServiceTranslation;
import com.openhcms.services.repository.ServiceRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ServiceCatalogService {

    private final ServiceRepository serviceRepository;
    private final OrganizationService organizationService;
    private final LanguageService languageService;
    private final TenantAccessValidator tenantAccessValidator;

    public ServiceCatalogService(ServiceRepository serviceRepository,
                                 OrganizationService organizationService,
                                 LanguageService languageService,
                                 TenantAccessValidator tenantAccessValidator) {
        this.serviceRepository = serviceRepository;
        this.organizationService = organizationService;
        this.languageService = languageService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return serviceRepository.findAllWithTranslationsByOrgId(orgId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ServiceResponse create(Long requestedOrgId, ServiceRequest req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        String code = req.code().trim().toUpperCase();
        if (serviceRepository.findByOrganizationIdAndCode(orgId, code).isPresent()) {
            throw new ConflictException("Service code already exists: " + code);
        }
        ServiceEntity s = new ServiceEntity();
        s.setOrganization(org);
        s.setCode(code);
        s.setCategory(req.category().trim());
        s.setDefaultName(req.defaultName().trim());
        s.setDefaultDescription(req.defaultDescription());
        s.setActive(req.active() == null || req.active());
        s.setPublished(Boolean.TRUE.equals(req.published()));
        s.setDisplayOrder(req.displayOrder() != null ? req.displayOrder() : 0);
        return toResponse(serviceRepository.save(s));
    }

    @Transactional
    public ServiceResponse update(Long id, ServiceRequest req) {
        ServiceEntity s = requireAccessibleService(id);
        s.setCategory(req.category().trim());
        s.setDefaultName(req.defaultName().trim());
        s.setDefaultDescription(req.defaultDescription());
        if (req.active() != null) s.setActive(req.active());
        if (req.published() != null) s.setPublished(req.published());
        if (req.displayOrder() != null) s.setDisplayOrder(req.displayOrder());
        return toResponse(serviceRepository.save(s));
    }

    @Transactional
    public ServiceResponse upsertTranslation(Long serviceId, TranslationRequest req, boolean canPublish) {
        ServiceEntity s = requireAccessibleService(serviceId);
        String lang = req.languageCode().trim().toLowerCase();
        languageService.requireActiveLanguage(lang);

        TranslationStatus requestedStatus = req.status() != null ? req.status() : TranslationStatus.DRAFT;
        if (requestedStatus == TranslationStatus.PUBLISHED && !canPublish) {
            requestedStatus = TranslationStatus.PENDING_REVIEW;
        }

        ServiceTranslation tr = s.getTranslations().stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(lang))
                .findFirst()
                .orElseGet(() -> {
                    ServiceTranslation created = new ServiceTranslation();
                    created.setService(s);
                    created.setLanguageCode(lang);
                    s.getTranslations().add(created);
                    return created;
                });

        tr.setServiceName(req.serviceName().trim());
        tr.setDescription(req.description());
        tr.setStatus(requestedStatus);
        if (requestedStatus == TranslationStatus.PUBLISHED) {
            tr.setReviewedByUserId(TenantContext.getUserId());
            tr.setReviewedAt(Instant.now());
        }
        return toResponse(serviceRepository.save(s));
    }

    public ServiceEntity requireAccessibleService(Long serviceId) {
        ServiceEntity s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found"));
        tenantAccessValidator.assertCanAccessRecord(s.getOrganization().getId());
        return s;
    }

    public ServiceResponse toResponse(ServiceEntity s) {
        List<TranslationDto> trs = s.getTranslations().stream()
                .map(t -> new TranslationDto(t.getId(), t.getLanguageCode(), t.getServiceName(), t.getDescription(), t.getStatus(), t.getReviewedAt()))
                .toList();
        return new ServiceResponse(s.getId(), s.getOrganization().getId(), s.getCode(), s.getCategory(),
                s.getDefaultName(), s.getDefaultDescription(), s.isActive(), s.isPublished(), s.getDisplayOrder(), trs);
    }

    public record ServiceRequest(
            @NotBlank @Size(max = 60) String code,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 200) String defaultName,
            String defaultDescription,
            Boolean active,
            Boolean published,
            Integer displayOrder
    ) {}

    public record TranslationRequest(
            @NotBlank @Size(max = 10) String languageCode,
            @NotBlank @Size(max = 200) String serviceName,
            String description,
            TranslationStatus status
    ) {}

    public record TranslationDto(Long id, String languageCode, String serviceName, String description, TranslationStatus status, Instant reviewedAt) {}
    public record ServiceResponse(Long id, Long organizationId, String code, String category, String defaultName, String defaultDescription, boolean active, boolean published, int displayOrder, List<TranslationDto> translations) {}
}
