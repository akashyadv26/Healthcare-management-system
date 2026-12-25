package com.openhcms.appointment;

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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Phase4ClinicalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullClinicalWorkflowDoubleBookingPreventionAndIsolation() throws Exception {
        MvcResult setup = mockMvc.perform(post("/api/v1/setup/initialize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("organizationName", "Thane Care Hospital"),
                                Map.entry("organizationSlug", "thane-care"),
                                Map.entry("organizationType", "HOSPITAL"),
                                Map.entry("defaultLanguageCode", "en"),
                                Map.entry("mainBranchName", "Main Branch"),
                                Map.entry("mainBranchCode", "MAIN"),
                                Map.entry("adminFullName", "Platform Admin"),
                                Map.entry("adminEmail", "admin@thane-care.test"),
                                Map.entry("adminPassword", "ThanePass#2026")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode setupJson = objectMapper.readTree(setup.getResponse().getContentAsString());
        String adminToken = setupJson.path("data").path("accessToken").asText();
        long branchId = setupJson.path("data").path("user").path("defaultBranch").path("id").asLong();

        // Create a Doctor user and a Receptionist user
        createUser(adminToken, "dr.patil@thane-care.test", "Dr. Patil", "DoctorPass#2026", "DOCTOR");
        createUser(adminToken, "reception@thane-care.test", "Reception", "ReceptPass#2026", "RECEPTIONIST");
        String doctorToken = login("dr.patil@thane-care.test", "DoctorPass#2026");
        String receptionToken = login("reception@thane-care.test", "ReceptPass#2026");

        // Register doctor profile & patient
        MvcResult docRes = mockMvc.perform(post("/api/v1/doctors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "defaultBranchId", branchId,
                                "fullName", "Dr. Snehal Patil",
                                "qualification", "MBBS, MD",
                                "specialization", "General Medicine",
                                "consultationFee", 500
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long doctorId = objectMapper.readTree(docRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult patRes = mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Ramesh Kulkarni",
                                "mobileNumber", "9876543210",
                                "allergies", "Penicillin"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.patientUid").isNotEmpty())
                .andReturn();
        long patientId = objectMapper.readTree(patRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Search patient by mobile
        mockMvc.perform(get("/api/v1/patients").param("q", "9876543210")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // Book appointment
        Instant start = Instant.parse("2026-12-26T04:00:00Z");
        Instant end = Instant.parse("2026-12-26T04:15:00Z");
        MvcResult apptRes = mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchId,
                                "patientId", patientId,
                                "doctorId", doctorId,
                                "scheduledStart", start.toString(),
                                "scheduledEnd", end.toString(),
                                "reason", "Routine checkup"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long apptId = objectMapper.readTree(apptRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Double booking overlapping slot MUST return 409 Conflict!
        mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "branchId", branchId,
                                "patientId", patientId,
                                "doctorId", doctorId,
                                "scheduledStart", Instant.parse("2026-12-26T04:10:00Z").toString(),
                                "scheduledEnd", Instant.parse("2026-12-26T04:25:00Z").toString()
                        ))))
                .andExpect(status().isConflict());

        // Receptionist CANNOT write consultations or medical records (403 Forbidden!)
        mockMvc.perform(post("/api/v1/consultations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "patientId", patientId, "doctorId", doctorId, "diagnosis", "Not allowed"
                        ))))
                .andExpect(status().isForbidden());

        // Doctor creates consultation -> completes appointment -> issues prescription -> logs medical record
        MvcResult consRes = mockMvc.perform(post("/api/v1/consultations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "appointmentId", apptId,
                                "patientId", patientId,
                                "doctorId", doctorId,
                                "symptoms", "Mild fever",
                                "diagnosis", "Viral fever"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long consultId = objectMapper.readTree(consRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "consultationId", consultId,
                                "generalInstructions", "Rest and adequate fluids",
                                "items", List.of(Map.of(
                                        "medicineName", "Paracetamol 500mg",
                                        "dosage", "1 tablet",
                                        "frequency", "TID",
                                        "duration", "3 days"
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.prescriptionNumber").isNotEmpty());

        mockMvc.perform(post("/api/v1/medical-records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "patientId", patientId,
                                "consultationId", consultId,
                                "title", "Vitals Observation",
                                "content", "BP 120/80, Temp 99.8F"
                        ))))
                .andExpect(status().isCreated());

        // Cross-org isolation: Org B admin CANNOT read Org A patient or medical records!
        MvcResult orgBRes = mockMvc.perform(post("/api/v1/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Other Clinic", "slug", "other-clinic",
                                "organizationType", "PRIVATE_CLINIC",
                                "mainBranchName", "Main", "mainBranchCode", "MAIN"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long orgBId = objectMapper.readTree(orgBRes.getResponse().getContentAsString()).path("data").path("id").asLong();
        mockMvc.perform(post("/api/v1/users").param("organizationId", String.valueOf(orgBId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "other.doc@other.test", "fullName", "Other Doc",
                                "password", "OtherPass#2026", "roleCodes", List.of("DOCTOR")
                        ))))
                .andExpect(status().isCreated());
        String otherDocToken = login("other.doc@other.test", "OtherPass#2026");

        mockMvc.perform(get("/api/v1/patients/" + patientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDocToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/medical-records/patient/" + patientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherDocToken))
                .andExpect(status().isForbidden());
    }

    private void createUser(String token, String email, String name, String pwd, String role) throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "fullName", name, "password", pwd, "roleCodes", List.of(role)
                        ))))
                .andExpect(status().isCreated());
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
