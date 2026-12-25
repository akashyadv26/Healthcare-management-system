package com.openhcms.organization;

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

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Phase2OrganizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void multiOrgManagementIsolationAndAntiEscalation() throws Exception {
        // Bootstrap Org A + Platform Admin
        MvcResult setup = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Pune Central Hospital"),
                                Map.entry("organizationSlug", "pune-central"),
                                Map.entry("organizationType", "HOSPITAL"),
                                Map.entry("defaultLanguageCode", "mr"),
                                Map.entry("mainBranchName", "Main Campus"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("adminFullName", "Platform Admin"),
                                Map.entry("adminEmail", "platform@openhcms.test"),
                                Map.entry("adminPassword", "PlatformPass#2026")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode setupJson = objectMapper.readTree(setup.getResponse().getContentAsString());
        String platformToken = setupJson.path("data").path("accessToken").asText();
        long orgAId = setupJson.path("data").path("user").path("organization").path("id").asLong();

        // Platform admin creates Org B
        MvcResult orgBRes = mockMvc.perform(post("/api/v1/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + platformToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Nagpur Dental Care",
                                "slug", "nagpur-dental",
                                "organizationType", "DENTAL_CLINIC",
                                "defaultLanguageCode", "en",
                                "mainBranchName", "Sitabuldi Clinic",
                                "mainBranchCode", "STB1"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("nagpur-dental"))
                .andReturn();
        long orgBId = objectMapper.readTree(orgBRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Create Org B Admin user
        MvcResult userBRes = mockMvc.perform(post("/api/v1/users")
                        .param("organizationId", String.valueOf(orgBId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + platformToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@nagpur-dental.test",
                                "fullName", "Dr. Nagpur Admin",
                                "password", "DentalPass#2026",
                                "roleCodes", List.of("ORG_ADMIN")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        assertThatNotNull(userBRes.getResponse().getContentAsString());

        String orgBToken = login("admin@nagpur-dental.test", "DentalPass#2026");

        // Org B admin CANNOT create a new organization (requires platform:manage)
        mockMvc.perform(post("/api/v1/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Unauthorized Org",
                                "slug", "unauth-org",
                                "organizationType", "PRIVATE_CLINIC",
                                "mainBranchName", "Main",
                                "mainBranchCode", "MAIN"
                        ))))
                .andExpect(status().isForbidden());

        // Org B admin CANNOT read or modify Org A
        mockMvc.perform(get("/api/v1/organizations/" + orgAId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/branches")
                        .param("organizationId", String.valueOf(orgAId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/settings")
                        .param("organizationId", String.valueOf(orgAId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isForbidden());

        // Org B admin CAN manage own branches & settings
        MvcResult branchRes = mockMvc.perform(post("/api/v1/branches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Dharampeth Branch",
                                "code", "DRP1",
                                "city", "Nagpur",
                                "mainBranch", false
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("DRP1"))
                .andReturn();
        long branch2Id = objectMapper.readTree(branchRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/settings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "settings", List.of(Map.of(
                                        "settingKey", "module.pharmacy.enabled",
                                        "settingValue", "true",
                                        "valueType", "BOOLEAN"
                                ))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.settingKey=='module.pharmacy.enabled')].settingValue").value("true"));

        // Org B admin CANNOT assign PLATFORM_ADMIN or escalate custom role to platform:manage
        mockMvc.perform(post("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "hacker@nagpur-dental.test",
                                "fullName", "Bad Actor",
                                "password", "StrongPass#2026",
                                "roleCodes", List.of("PLATFORM_ADMIN")
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/rbac/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "SUPER_FAKE",
                                "name", "Fake Super",
                                "permissionCodes", List.of("platform:manage")
                        ))))
                .andExpect(status().isForbidden());

        // Org B admin CAN create custom role with subset of own permissions
        mockMvc.perform(post("/api/v1/rbac/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "FRONT_DESK_LEAD",
                                "name", "Front Desk Lead",
                                "description", "Coordinates appointments and services",
                                "permissionCodes", List.of("appointment:read", "appointment:write", "service:read")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("FRONT_DESK_LEAD"));

        // Create receptionist in Org B, verify deactivation revokes token immediately
        MvcResult recRes = mockMvc.perform(post("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "desk@nagpur-dental.test",
                                "fullName", "Desk User",
                                "defaultBranchId", branch2Id,
                                "password", "DeskPass#2026",
                                "roleCodes", List.of("FRONT_DESK_LEAD")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long recId = objectMapper.readTree(recRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        String recToken = login("desk@nagpur-dental.test", "DeskPass#2026");

        mockMvc.perform(patch("/api/v1/users/" + recId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("active", false))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken))
                .andExpect(status().isUnauthorized());
    }

    private void assertThatNotNull(String s) {
        org.assertj.core.api.Assertions.assertThat(s).isNotBlank();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
