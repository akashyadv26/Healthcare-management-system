package com.openhcms.billing;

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
class Phase5OperationsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void labPharmacyToggleBillingPartialPaymentsAndNotifications() throws Exception {
        MvcResult setup = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Solapur Diagnostics"),
                                Map.entry("organizationSlug", "solapur-diag"),
                                Map.entry("organizationType", "DIAGNOSTIC_CENTRE"),
                                Map.entry("defaultLanguageCode", "en"),
                                Map.entry("mainBranchName", "Main Lab"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("adminFullName", "Admin"),
                                Map.entry("adminEmail", "admin@solapur.test"),
                                Map.entry("adminPassword", "SolapurPass#2026")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode s = objectMapper.readTree(setup.getResponse().getContentAsString());
        String adminToken = s.path("data").path("accessToken").asText();
        long branchId = s.path("data").path("user").path("defaultBranch").path("id").asLong();

        // Create lab, pharmacist, accountant, and receptionist users
        createUser(adminToken, "lab@solapur.test", "Lab Tech", "LabPass#2026", "LAB_STAFF");
        createUser(adminToken, "pharm@solapur.test", "Pharmacist", "PharmPass#2026", "PHARMACIST");
        createUser(adminToken, "acct@solapur.test", "Accountant", "AcctPass#2026", "ACCOUNTANT");
        createUser(adminToken, "rec@solapur.test", "Reception", "RecPass#2026", "RECEPTIONIST");

        String labToken = login("lab@solapur.test", "LabPass#2026");
        String pharmToken = login("pharm@solapur.test", "PharmPass#2026");
        String acctToken = login("acct@solapur.test", "AcctPass#2026");
        String recToken = login("rec@solapur.test", "RecPass#2026");

        // Patient
        long patientId = objectMapper.readTree(mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fullName", "Asha Deshmukh"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 1. Lab test -> request -> result
        long testId = objectMapper.readTree(mockMvc.perform(post("/api/v1/lab/tests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + labToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "CBC", "name", "Complete Blood Count", "price", 350))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        long reqId = objectMapper.readTree(mockMvc.perform(post("/api/v1/lab/requests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + labToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("patientId", patientId, "testId", testId, "sampleReference", "SMP-001"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/lab/requests/" + reqId + "/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + labToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("resultValue", "Hb 13.4 g/dL", "remarks", "Normal"))))
                .andExpect(status().isCreated());

        // 2. Pharmacy is disabled by default -> MUST return 400
        mockMvc.perform(get("/api/v1/pharmacy/medicines")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pharmToken))
                .andExpect(status().isBadRequest());

        // Enable pharmacy in settings -> add medicine -> batch -> dispense
        mockMvc.perform(put("/api/v1/settings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("settings", List.of(
                                Map.of("settingKey", "module.pharmacy.enabled", "settingValue", "true", "valueType", "BOOLEAN"))))))
                .andExpect(status().isOk());

        long medId = objectMapper.readTree(mockMvc.perform(post("/api/v1/pharmacy/medicines")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pharmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "PCM500", "name", "Paracetamol 500mg"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        long batchId = objectMapper.readTree(mockMvc.perform(post("/api/v1/pharmacy/medicines/" + medId + "/batches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pharmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("batchNumber", "B-101", "expiryDate", "2027-12-31", "purchasePrice", 1.5, "sellingPrice", 3.0, "quantity", 20))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/pharmacy/dispense")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pharmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("batchId", batchId, "quantity", 5, "patientId", patientId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.remainingStock").value(15))
                .andExpect(jsonPath("$.data.totalAmount").value(15.0));

        // 3. Invoice + partial UPI payment + remaining CASH payment + overpayment rejected
        long invoiceId = objectMapper.readTree(mockMvc.perform(post("/api/v1/invoices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + acctToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchId, "patientId", patientId, "discountAmount", 50,
                                "items", List.of(Map.of("itemType", "LAB", "description", "CBC Test", "quantity", 1, "unitPrice", 350))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmount").value(300.0))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/invoices/" + invoiceId + "/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + acctToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("amount", 100, "paymentMethod", "UPI"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.data.balanceAmount").value(200.0));

        mockMvc.perform(post("/api/v1/invoices/" + invoiceId + "/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + acctToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("amount", 500, "paymentMethod", "CASH"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/invoices/" + invoiceId + "/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + acctToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("amount", 200, "paymentMethod", "CASH"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.balanceAmount").value(0.0));

        // 4. Notifications
        mockMvc.perform(post("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Lab Report Ready", "message", "CBC report uploaded"))))
                .andExpect(status().isCreated());
    }

    private void createUser(String token, String email, String name, String pwd, String role) throws Exception {
        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "fullName", name, "password", pwd, "roleCodes", List.of(role)))))
                .andExpect(status().isCreated());
    }

    private String login(String email, String password) throws Exception {
        return objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}
