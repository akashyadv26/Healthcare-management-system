package com.openhcms.pricing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Phase3WebsitePricingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void multilingualTranslationFallbackPricingHistoryAndPublicSite() throws Exception {
        MvcResult setup = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Kolhapur Heart Centre"),
                                Map.entry("organizationSlug", "kolhapur-heart"),
                                Map.entry("organizationType", "HOSPITAL"),
                                Map.entry("defaultLanguageCode", "en"),
                                Map.entry("mainBranchName", "Main Campus"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("city", "Kolhapur"),
                                Map.entry("adminFullName", "Dr. Admin"),
                                Map.entry("adminEmail", "admin@kolhapur-heart.test"),
                                Map.entry("adminPassword", "HeartPass#2026")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(setup.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        // 1. Create service & English PUBLISHED + Marathi DRAFT translation
        MvcResult svcRes = mockMvc.perform(post("/api/v1/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "OPD_CARDIO",
                                "category", "Consultation",
                                "defaultName", "Cardiology Consultation",
                                "published", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long serviceId = objectMapper.readTree(svcRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/services/" + serviceId + "/translations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "languageCode", "en",
                                "serviceName", "Cardiology OPD Consultation",
                                "description", "Specialist consultation",
                                "status", "PUBLISHED"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/services/" + serviceId + "/translations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "languageCode", "mr",
                                "serviceName", "हृदयरोग बाह्यरुग्ण तपासणी",
                                "description", "तज्ज्ञ डॉक्टरांचा सल्ला",
                                "status", "DRAFT"
                        ))))
                .andExpect(status().isOk());

        // 2. Create pricing and update it -> verify immutable history!
        MvcResult priceRes = mockMvc.perform(post("/api/v1/pricing")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "serviceId", serviceId,
                                "amount", 600.00,
                                "published", true,
                                "changeReason", "Initial tariff"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long pricingId = objectMapper.readTree(priceRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/pricing/" + pricingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "serviceId", serviceId,
                                "amount", 750.00,
                                "published", true,
                                "changeReason", "Annual tariff revision"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/pricing/" + pricingId + "/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].previousAmount").value(600.00))
                .andExpect(jsonPath("$.data[0].newAmount").value(750.00));

        // 3. Public price list falls back to English when Marathi is still DRAFT!
        mockMvc.perform(get("/api/v1/public/kolhapur-heart/prices").param("lang", "mr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].serviceName").value("Cardiology OPD Consultation"))
                .andExpect(jsonPath("$.data[0].translationFallback").value(true));

        // 4. After Marathi translation is PUBLISHED, public site serves Marathi without fallback
        mockMvc.perform(put("/api/v1/services/" + serviceId + "/translations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "languageCode", "mr",
                                "serviceName", "हृदयरोग बाह्यरुग्ण तपासणी",
                                "description", "तज्ज्ञ डॉक्टरांचा सल्ला",
                                "status", "PUBLISHED"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/kolhapur-heart/prices").param("lang", "mr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].serviceName").value("हृदयरोग बाह्यरुग्ण तपासणी"))
                .andExpect(jsonPath("$.data[0].translationFallback").value(false));

        // 5. Public website page + sitemap.xml
        MvcResult pageRes = mockMvc.perform(post("/api/v1/pages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "slug", "patient-rights",
                                "pageType", "PATIENT_RIGHTS",
                                "published", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long pageId = objectMapper.readTree(pageRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/pages/" + pageId + "/translations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "languageCode", "en",
                                "title", "Patient Rights",
                                "body", "Every patient has the right to transparent treatment pricing.",
                                "status", "PUBLISHED"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/kolhapur-heart/pages").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].slug").value("patient-rights"));

        mockMvc.perform(get("/api/v1/public/kolhapur-heart/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/org/kolhapur-heart/pages/patient-rights")));

        // 6. Compliance checklist entry
        mockMvc.perform(post("/api/v1/compliance")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Display Consultation & Procedure Tariff",
                                "category", "MANDATORY_REGULATORY",
                                "sourceCitation", "Maharashtra Clinical Establishments Notification",
                                "effectiveDate", "2026-01-01",
                                "reviewDate", "2027-01-01",
                                "status", "COMPLIANT"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.category").value("MANDATORY_REGULATORY"));
    }
}
