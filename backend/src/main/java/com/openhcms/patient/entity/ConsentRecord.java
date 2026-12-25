package com.openhcms.patient.entity;

import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "consent_records")
public class ConsentRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "patient_id", nullable = false) private Patient patient;
    @Column(name = "purpose", length = 120, nullable = false) private String purpose;
    @Column(name = "notice_version", length = 40, nullable = false) private String noticeVersion;
    @Column(name = "language_code", length = 10, nullable = false) private String languageCode = "en";
    @Column(name = "granted_at", nullable = false) private Instant grantedAt = Instant.now();
    @Column(name = "withdrawn_at") private Instant withdrawnAt;
    @Column(name = "recorded_by_user_id") private Long recordedByUserId;

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient p) { this.patient = p; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String p) { this.purpose = p; }
    public String getNoticeVersion() { return noticeVersion; }
    public void setNoticeVersion(String v) { this.noticeVersion = v; }
    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String l) { this.languageCode = l; }
    public Instant getGrantedAt() { return grantedAt; }
    public Instant getWithdrawnAt() { return withdrawnAt; }
    public void setWithdrawnAt(Instant w) { this.withdrawnAt = w; }
    public Long getRecordedByUserId() { return recordedByUserId; }
    public void setRecordedByUserId(Long u) { this.recordedByUserId = u; }
}
