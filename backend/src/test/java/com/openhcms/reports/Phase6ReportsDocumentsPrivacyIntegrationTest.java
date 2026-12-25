package com.openhcms.reports;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Phase6ReportsDocumentsPrivacyIntegrationTest {

    @TempDir
    static Path tempStorageDir;

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("openhcms.storage.local-dir", () -> tempStorageDir.toString());
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void dashboardCsvExportSecureDocumentsAndDpdpConsent() throws Exception {
        MvcResult setup = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Aurangabad Care"),
                                Map.entry("organizationSlug", "aurangabad-care"),
                                Map.entry("organizationType", "HOSPITAL"),
                                Map.entry("defaultLanguageCode", "mr"),
                                Map.entry("mainBranchName", "Main"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("adminFullName", "Admin"),
                                Map.entry("adminEmail", "admin@aurangabad.test"),
                                Map.entry("adminPassword", "AurangPass#2026")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode s = objectMapper.readTree(setup.getResponse().getContentAsString());
        String adminToken = s.path("data").path("accessToken").asText();
        long branchId = s.path("data").path("user").path("defaultBranch").path("id").asLong();

        // Create Org Admin (has report:read, report:export, patient:write, document:read/write)
        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "orgadmin@aurangabad.test", "fullName", "Org Admin",
                                "password", "OrgAdmPass#2026", "roleCodes", List.of("ORG_ADMIN")))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "rec@aurangabad.test", "fullName", "Rec",
                                "password", "RecPass#2026", "roleCodes", List.of("RECEPTIONIST")))))
                .andExpect(status().isCreated());
        String orgAdminToken = login("orgadmin@aurangabad.test", "OrgAdmPass#2026");
        String recToken = login("rec@aurangabad.test", "RecPass#2026");

        // Patient & Invoice
        long patientId = objectMapper.readTree(mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fullName", "Vikas Jadhav"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/invoices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchId, "patientId", patientId,
                                "items", List.of(Map.of("itemType", "CONSULTATION", "description", "OPD Visit", "quantity", 1, "unitPrice", 500))))))
                .andExpect(status().isCreated());

        // 1. Dashboard summary reflects real totals
        mockMvc.perform(get("/api/v1/reports/dashboard").header(HttpHeaders.AUTHORIZATION, "Bearer " + orgAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPatients").value(1))
                .andExpect(jsonPath("$.data.totalRevenue").value(500.0))
                .andExpect(jsonPath("$.data.pendingPayments").value(500.0));

        // 2. CSV export succeeds for Org Admin, denied for Receptionist
        mockMvc.perform(get("/api/v1/reports/financial/export.csv").header(HttpHeaders.AUTHORIZATION, "Bearer " + orgAdminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vikas Jadhav")));
        mockMvc.perform(get("/api/v1/reports/financial/export.csv").header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken))
                .andExpect(status().isForbidden());

        // 3. Document upload rejects dangerous extensions & serves valid file with auth
        MockMultipartFile badFile = new MockMultipartFile("file", "payload.sh", "text/plain", "echo hi".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/documents").file(badFile)
                        .param("ownerType", "PATIENT").param("ownerId", String.valueOf(patientId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgAdminToken))
                .andExpect(status().isBadRequest());

        byte[] content = "Lab PDF stub bytes".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile goodFile = new MockMultipartFile("file", "report.pdf", "application/pdf", content);
        long docId = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/documents").file(goodFile)
                        .param("ownerType", "PATIENT").param("ownerId", String.valueOf(patientId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgAdminToken))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/documents/" + docId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgAdminToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(content));

        // Cross-org download MUST be denied!
        long orgBId = objectMapper.readTree(mockMvc.perform(post("/api/v1/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Org B", "slug", "org-b", "organizationType", "PRIVATE_CLINIC",
                                "mainBranchName", "Main", "mainBranchCode", "MAIN"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();
        mockMvc.perform(post("/api/v1/users").param("organizationId", String.valueOf(orgBId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@orgb.test", "fullName", "Org B Admin",
                                "password", "OrgBPass#2026", "roleCodes", List.of("ORG_ADMIN")))))
                .andExpect(status().isCreated());
        String orgBToken = login("admin@orgb.test", "OrgBPass#2026");

        mockMvc.perform(get("/api/v1/documents/" + docId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isForbidden());

        // 4. DPDP Consent record & withdrawal
        long consentId = objectMapper.readTree(mockMvc.perform(post("/api/v1/consents")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "patientId", patientId, "purpose", "Treatment & Billing",
                                "noticeVersion", "1.0", "languageCode", "mr"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.languageCode").value("mr"))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/consents/" + consentId + "/withdraw")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.withdrawnAt").isNotEmpty());
    }

    private String login(String email, String password) throws Exception {
        return objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}
