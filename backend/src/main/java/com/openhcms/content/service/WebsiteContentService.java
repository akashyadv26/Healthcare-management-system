package com.openhcms.content.service;

import com.openhcms.content.entity.PageTranslation;
import com.openhcms.content.entity.WebsitePage;
import com.openhcms.content.repository.WebsitePageRepository;
import com.openhcms.exception.ConflictException;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.localization.entity.TranslationStatus;
import com.openhcms.localization.service.LanguageService;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.service.OrganizationService;
import com.openhcms.security.TenantAccessValidator;
import com.openhcms.security.TenantContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class WebsiteContentService {

    private final WebsitePageRepository pageRepository;
    private final OrganizationService organizationService;
    private final LanguageService languageService;
    private final TenantAccessValidator tenantAccessValidator;

    public WebsiteContentService(WebsitePageRepository pageRepository,
                                 OrganizationService organizationService,
                                 LanguageService languageService,
                                 TenantAccessValidator tenantAccessValidator) {
        this.pageRepository = pageRepository;
        this.organizationService = organizationService;
        this.languageService = languageService;
        this.tenantAccessValidator = tenantAccessValidator;
    }

    @Transactional(readOnly = true)
    public List<PageResponse> list(Long requestedOrgId) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        return pageRepository.findAllWithTranslationsByOrgId(orgId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public PageResponse create(Long requestedOrgId, PageRequest req) {
        Long orgId = tenantAccessValidator.requireOrganizationAccess(requestedOrgId);
        Organization org = organizationService.requireActiveEntity(orgId);
        String slug = req.slug().trim().toLowerCase();
        if (pageRepository.findByOrganizationIdAndSlug(orgId, slug).isPresent()) {
            throw new ConflictException("Page slug already exists: " + slug);
        }
        WebsitePage page = new WebsitePage();
        page.setOrganization(org);
        page.setSlug(slug);
        page.setPageType(req.pageType() != null ? req.pageType().trim().toUpperCase() : "CUSTOM");
        page.setPublished(Boolean.TRUE.equals(req.published()));
        page.setDisplayOrder(req.displayOrder() != null ? req.displayOrder() : 0);
        return toResponse(pageRepository.save(page));
    }

    @Transactional
    public PageResponse upsertTranslation(Long pageId, PageTranslationRequest req, boolean canPublish) {
        WebsitePage page = pageRepository.findById(pageId)
                .orElseThrow(() -> new ResourceNotFoundException("Website page not found"));
        tenantAccessValidator.assertCanAccessRecord(page.getOrganization().getId());
        String lang = req.languageCode().trim().toLowerCase();
        languageService.requireActiveLanguage(lang);

        TranslationStatus status = req.status() != null ? req.status() : TranslationStatus.DRAFT;
        if (status == TranslationStatus.PUBLISHED && !canPublish) {
            status = TranslationStatus.PENDING_REVIEW;
        }

        PageTranslation tr = page.getTranslations().stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(lang))
                .findFirst()
                .orElseGet(() -> {
                    PageTranslation created = new PageTranslation();
                    created.setPage(page);
                    created.setLanguageCode(lang);
                    page.getTranslations().add(created);
                    return created;
                });

        tr.setTitle(req.title().trim());
        tr.setBody(req.body());
        tr.setStatus(status);
        if (status == TranslationStatus.PUBLISHED) {
            tr.setReviewedByUserId(TenantContext.getUserId());
            tr.setReviewedAt(Instant.now());
        }
        return toResponse(pageRepository.save(page));
    }

    @Transactional
    public PageResponse setPublished(Long pageId, boolean published) {
        WebsitePage page = pageRepository.findById(pageId)
                .orElseThrow(() -> new ResourceNotFoundException("Website page not found"));
        tenantAccessValidator.assertCanAccessRecord(page.getOrganization().getId());
        page.setPublished(published);
        return toResponse(pageRepository.save(page));
    }

    private PageResponse toResponse(WebsitePage p) {
        List<PageTranslationDto> trs = p.getTranslations().stream()
                .map(t -> new PageTranslationDto(t.getId(), t.getLanguageCode(), t.getTitle(), t.getBody(), t.getStatus(), t.getReviewedAt()))
                .toList();
        return new PageResponse(p.getId(), p.getOrganization().getId(), p.getSlug(), p.getPageType(), p.isPublished(), p.getDisplayOrder(), trs);
    }

    public record PageRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$") @Size(max = 120) String slug,
            @Size(max = 40) String pageType,
            Boolean published,
            Integer displayOrder
    ) {}

    public record PageTranslationRequest(
            @NotBlank @Size(max = 10) String languageCode,
            @NotBlank @Size(max = 255) String title,
            @NotBlank String body,
            TranslationStatus status
    ) {}

    public record PageTranslationDto(Long id, String languageCode, String title, String body, TranslationStatus status, Instant reviewedAt) {}
    public record PageResponse(Long id, Long organizationId, String slug, String pageType, boolean published, int displayOrder, List<PageTranslationDto> translations) {}
}
