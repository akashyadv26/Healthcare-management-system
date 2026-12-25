package com.openhcms.content.controller;

import com.openhcms.common.ApiResponse;
import com.openhcms.content.entity.PageTranslation;
import com.openhcms.content.entity.WebsitePage;
import com.openhcms.content.repository.WebsitePageRepository;
import com.openhcms.exception.ResourceNotFoundException;
import com.openhcms.localization.entity.TranslationStatus;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.entity.OrganizationType;
import com.openhcms.organization.repository.OrganizationRepository;
import com.openhcms.pricing.entity.Pricing;
import com.openhcms.pricing.repository.PricingRepository;
import com.openhcms.services.entity.ServiceTranslation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Public read-only website endpoints exposing ONLY published non-sensitive organizational content.
 * Strictly enforces TranslationStatus.PUBLISHED and reports fallback when requested language is unavailable.
 */
@RestController
@RequestMapping("/api/v1/public/{orgSlug}")
@Tag(name = "Public Website", description = "Publicly accessible published hospital/clinic information and price list")
public class PublicWebsiteController {

    private final OrganizationRepository organizationRepository;
    private final WebsitePageRepository pageRepository;
    private final PricingRepository pricingRepository;

    public PublicWebsiteController(OrganizationRepository organizationRepository,
                                   WebsitePageRepository pageRepository,
                                   PricingRepository pricingRepository) {
        this.organizationRepository = organizationRepository;
        this.pageRepository = pageRepository;
        this.pricingRepository = pricingRepository;
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PublicOrgProfile>> getProfile(@PathVariable String orgSlug) {
        Organization org = requirePublicOrg(orgSlug);
        return ResponseEntity.ok(ApiResponse.ok(new PublicOrgProfile(
                org.getName(), org.getSlug(), org.getOrganizationType(), org.getRegistrationNumber(),
                org.getPhone(), org.getEmail(), org.getAddressLine1(), org.getCity(), org.getDistrict(),
                org.getState(), org.getCountry(), org.getPostalCode(), org.getLogoUrl(),
                org.getDefaultLanguageCode(), org.getEnabledLanguages(), org.getCurrency()
        )));
    }

    @GetMapping("/pages")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<PublicPageItem>>> getPages(
            @PathVariable String orgSlug,
            @RequestParam(defaultValue = "en") String lang) {
        Organization org = requirePublicOrg(orgSlug);
        String requested = lang.trim().toLowerCase();
        String fallback = org.getDefaultLanguageCode();

        List<PublicPageItem> items = pageRepository.findPublishedByOrgId(org.getId()).stream()
                .map(p -> resolvePage(p, requested, fallback))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    @GetMapping("/prices")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<PublicPriceItem>>> getPublishedPrices(
            @PathVariable String orgSlug,
            @RequestParam(defaultValue = "en") String lang) {
        Organization org = requirePublicOrg(orgSlug);
        String requested = lang.trim().toLowerCase();
        String fallback = org.getDefaultLanguageCode();

        List<PublicPriceItem> items = pricingRepository.findPublishedByOrgId(org.getId()).stream()
                .map(p -> resolvePrice(p, requested, fallback))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<String> sitemap(@PathVariable String orgSlug) {
        Organization org = requirePublicOrg(orgSlug);
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        xml.append("  <url><loc>/org/").append(org.getSlug()).append("</loc></url>\n");
        xml.append("  <url><loc>/org/").append(org.getSlug()).append("/prices</loc></url>\n");
        for (WebsitePage p : pageRepository.findPublishedByOrgId(org.getId())) {
            xml.append("  <url><loc>/org/").append(org.getSlug()).append("/pages/").append(p.getSlug()).append("</loc></url>\n");
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok(xml.toString());
    }

    private Organization requirePublicOrg(String slug) {
        return organizationRepository.findBySlugAndDeletedAtIsNull(slug.trim().toLowerCase())
                .filter(o -> o.getStatus() == OrganizationStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Public organization site not found"));
    }

    private Optional<PublicPageItem> resolvePage(WebsitePage page, String requestedLang, String defaultLang) {
        List<PageTranslation> published = page.getTranslations().stream()
                .filter(t -> t.getStatus() == TranslationStatus.PUBLISHED)
                .toList();
        if (published.isEmpty()) {
            return Optional.empty();
        }
        Optional<PageTranslation> exact = published.stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(requestedLang)).findFirst();
        if (exact.isPresent()) {
            PageTranslation tr = exact.get();
            return Optional.of(new PublicPageItem(page.getSlug(), page.getPageType(), tr.getTitle(), tr.getBody(), tr.getLanguageCode(), false));
        }
        PageTranslation fb = published.stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(defaultLang))
                .findFirst()
                .orElse(published.getFirst());
        return Optional.of(new PublicPageItem(page.getSlug(), page.getPageType(), fb.getTitle(), fb.getBody(), fb.getLanguageCode(), true));
    }

    private PublicPriceItem resolvePrice(Pricing pricing, String requestedLang, String defaultLang) {
        List<ServiceTranslation> published = pricing.getService().getTranslations().stream()
                .filter(t -> t.getStatus() == TranslationStatus.PUBLISHED)
                .toList();
        Optional<ServiceTranslation> exact = published.stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(requestedLang)).findFirst();
        if (exact.isPresent()) {
            ServiceTranslation tr = exact.get();
            return new PublicPriceItem(pricing.getId(), pricing.getService().getCode(), pricing.getService().getCategory(),
                    tr.getServiceName(), tr.getDescription(), pricing.getAmount(), pricing.getCurrency(),
                    pricing.getBranch() != null ? pricing.getBranch().getName() : null,
                    pricing.getEffectiveFrom(), pricing.getUpdatedAt(), tr.getLanguageCode(), false);
        }
        Optional<ServiceTranslation> fallback = published.stream()
                .filter(t -> t.getLanguageCode().equalsIgnoreCase(defaultLang))
                .findFirst()
                .or(() -> published.stream().findFirst());
        if (fallback.isPresent()) {
            ServiceTranslation tr = fallback.get();
            return new PublicPriceItem(pricing.getId(), pricing.getService().getCode(), pricing.getService().getCategory(),
                    tr.getServiceName(), tr.getDescription(), pricing.getAmount(), pricing.getCurrency(),
                    pricing.getBranch() != null ? pricing.getBranch().getName() : null,
                    pricing.getEffectiveFrom(), pricing.getUpdatedAt(), tr.getLanguageCode(), true);
        }
        return new PublicPriceItem(pricing.getId(), pricing.getService().getCode(), pricing.getService().getCategory(),
                pricing.getService().getDefaultName(), pricing.getService().getDefaultDescription(),
                pricing.getAmount(), pricing.getCurrency(),
                pricing.getBranch() != null ? pricing.getBranch().getName() : null,
                pricing.getEffectiveFrom(), pricing.getUpdatedAt(), defaultLang, true);
    }

    public record PublicOrgProfile(String name, String slug, OrganizationType organizationType, String registrationNumber,
                                   String phone, String email, String addressLine1, String city, String district,
                                   String state, String country, String postalCode, String logoUrl,
                                   String defaultLanguageCode, String enabledLanguages, String currency) {}

    public record PublicPageItem(String slug, String pageType, String title, String body, String languageCode, boolean translationFallback) {}

    public record PublicPriceItem(Long id, String serviceCode, String category, String serviceName, String description,
                                  BigDecimal amount, String currency, String branchName, LocalDate effectiveFrom,
                                  Instant lastUpdatedAt, String languageCode, boolean translationFallback) {}
}
