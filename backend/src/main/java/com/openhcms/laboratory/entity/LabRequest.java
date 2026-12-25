package com.openhcms.laboratory.entity;

import com.openhcms.organization.entity.Organization;
import com.openhcms.patient.entity.Patient;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "laboratory_requests")
public class LabRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "patient_id", nullable = false) private Patient patient;
    @Column(name = "consultation_id") private Long consultationId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "test_id", nullable = false) private LabTest test;
    @Column(name = "sample_reference", length = 80) private String sampleReference;
    @Column(name = "status", length = 30, nullable = false) private String status = "REQUESTED";
    @Column(name = "requested_at", nullable = false) private Instant requestedAt = Instant.now();
    @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();

    @PreUpdate protected void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient p) { this.patient = p; }
    public Long getConsultationId() { return consultationId; }
    public void setConsultationId(Long c) { this.consultationId = c; }
    public LabTest getTest() { return test; }
    public void setTest(LabTest t) { this.test = t; }
    public String getSampleReference() { return sampleReference; }
    public void setSampleReference(String s) { this.sampleReference = s; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
