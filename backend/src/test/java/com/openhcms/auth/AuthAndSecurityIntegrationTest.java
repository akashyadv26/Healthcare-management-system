package com.openhcms.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openhcms.branch.entity.Branch;
import com.openhcms.branch.repository.BranchRepository;
import com.openhcms.organization.entity.Organization;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.organization.entity.OrganizationType;
import com.openhcms.organization.repository.OrganizationRepository;
import com.openhcms.role.entity.Role;
import com.openhcms.role.repository.RoleRepository;
import com.openhcms.user.entity.User;
import com.openhcms.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void fullPhase1SecurityAndTenantIsolationFlow() throws Exception {
        // 1. Public health and languages work with Flyway seeded data
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.supportedLanguages.length()").value(3));

        mockMvc.perform(get("/api/v1/meta/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("en"))
                .andExpect(jsonPath("$.data[1].code").value("mr"))
                .andExpect(jsonPath("$.data[2].code").value("hi"));

        // 2. Protected endpoints reject unauthenticated callers
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/rbac/roles")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/audit-logs")).andExpect(status().isUnauthorized());

        // 3. Setup starts uninitialized
        mockMvc.perform(get("/api/v1/setup/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.initialized").value(false));

        // 4. Setup rejects invalid request body
        mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "organizationName", "Bad",
                                "organizationSlug", "INVALID SLUG",
                                "organizationType", "HOSPITAL",
                                "defaultLanguageCode", "en",
                                "mainBranchName", "Main",
                                "mainBranchCode", "MAIN",
                                "adminFullName", "Admin",
                                "adminEmail", "not-an-email",
                                "adminPassword", "weak"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // 5. Setup initializes org + main branch + platform admin
        MvcResult setupResult = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Sahyadri District Hospital"),
                                Map.entry("organizationSlug", "sahyadri-hospital"),
                                Map.entry("organizationType", "HOSPITAL"),
                                Map.entry("defaultLanguageCode", "mr"),
                                Map.entry("mainBranchName", "Main Campus"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("city", "Pune"),
                                Map.entry("state", "Maharashtra"),
                                Map.entry("adminFullName", "Dr. Admin User"),
                                Map.entry("adminEmail", "admin@sahyadri.example.org"),
                                Map.entry("adminPassword", "StrongPass#2026")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.organization.slug").value("sahyadri-hospital"))
                .andReturn();

        JsonNode setupJson = objectMapper.readTree(setupResult.getResponse().getContentAsString());
        String adminAccessToken = setupJson.path("data").path("accessToken").asText();
        String adminRefreshToken = setupJson.path("data").path("refreshToken").asText();
        long orgAId = setupJson.path("data").path("user").path("organization").path("id").asLong();

        // 6. Second setup attempt is blocked with 409 Conflict
        mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Second Org"),
                                Map.entry("organizationSlug", "second-org"),
                                Map.entry("organizationType", "PRIVATE_CLINIC"),
                                Map.entry("defaultLanguageCode", "en"),
                                Map.entry("mainBranchName", "Main"),
                                Map.entry("mainBranchCode", "M1"),
                                Map.entry("adminFullName", "Other"),
                                Map.entry("adminEmail", "other@example.org"),
                                Map.entry("adminPassword", "StrongPass#2026")
                        ))))
                .andExpect(status().isConflict());

        // 7. Authenticated /me, /rbac/roles, /rbac/permissions, and /audit-logs succeed
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("admin@sahyadri.example.org"))
                .andExpect(jsonPath("$.data.platformAdmin").value(true));

        mockMvc.perform(get("/api/v1/rbac/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(9));

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].action").value("SETUP_INITIALIZED"));

        // 8. Refresh token rotation works and replaying the old token revokes the family
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", adminRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();
        String rotatedRefreshToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();
        assertThat(rotatedRefreshToken).isNotEqualTo(adminRefreshToken);

        // Replay old token -> 401 and family revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", adminRefreshToken))))
                .andExpect(status().isUnauthorized());

        // New token in same family is now also revoked!
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefreshToken))))
                .andExpect(status().isUnauthorized());

        // 9. Password change increments token_version and invalidates existing access token
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "StrongPass#2026",
                                "newPassword", "NewStrongPass#2027"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken))
                .andExpect(status().isUnauthorized());

        // 10. Create Org B admin & Org B patient to verify RBAC + cross-org isolation
        Organization orgB = createOrganization("Deccan Clinic", "deccan-clinic");
        Branch branchB = createBranch(orgB, "Nashik Branch", "NSK1");
        createUser(orgB, branchB, "orgb.admin@deccan.example.org", "OrgBPass#2026", "ORG_ADMIN");
        createUser(orgB, branchB, "patient@deccan.example.org", "PatientPass#2026", "PATIENT");

        String orgBToken = login("orgb.admin@deccan.example.org", "OrgBPass#2026");
        String patientToken = login("patient@deccan.example.org", "PatientPass#2026");

        // Org B admin MUST NOT view Org A audit logs
        mockMvc.perform(get("/api/v1/audit-logs")
                        .param("organizationId", String.valueOf(orgAId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isForbidden());

        // Org B admin CAN view own org logs (and does not see PLATFORM_ADMIN role)
        mockMvc.perform(get("/api/v1/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/rbac/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + orgBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(8));

        // Patient lacks role:read and audit:read
        mockMvc.perform(get("/api/v1/rbac/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + patientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        // 11. Account lockout after 3 failed login attempts (configured in test profile)
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", "patient@deccan.example.org",
                                    "password", "WrongPassword!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "patient@deccan.example.org",
                                "password", "PatientPass#2026"
                        ))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));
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

    private Organization createOrganization(String name, String slug) {
        Organization org = new Organization();
        org.setName(name);
        org.setSlug(slug);
        org.setOrganizationType(OrganizationType.PRIVATE_CLINIC);
        org.setDefaultLanguageCode("en");
        org.setEnabledLanguages("en,mr,hi");
        org.setStatus(OrganizationStatus.ACTIVE);
        return organizationRepository.save(org);
    }

    private Branch createBranch(Organization org, String name, String code) {
        Branch branch = new Branch();
        branch.setOrganization(org);
        branch.setName(name);
        branch.setCode(code);
        branch.setMainBranch(true);
        return branchRepository.save(branch);
    }

    private void createUser(Organization org, Branch branch, String email, String rawPassword, String roleCode) {
        Role role = roleRepository.findByRoleScopeAndCode(Role.SYSTEM_SCOPE, roleCode).orElseThrow();
        User user = new User();
        user.setOrganization(org);
        user.setDefaultBranch(branch);
        user.setEmail(email);
        user.setFullName(roleCode + " Test User");
        user.setPreferredLanguageCode("en");
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setActive(true);
        user.setRoles(Set.of(role));
        userRepository.save(user);
    }
}
