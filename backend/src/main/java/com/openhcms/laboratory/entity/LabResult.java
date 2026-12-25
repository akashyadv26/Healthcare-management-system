package com.openhcms.laboratory.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "laboratory_results")
public class LabResult {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "request_id", nullable = false) private LabRequest request;
    @Column(name = "result_value", columnDefinition = "TEXT", nullable = false) private String resultValue;
    @Column(name = "remarks", columnDefinition = "TEXT") private String remarks;
    @Column(name = "entered_by_user_id", nullable = false) private Long enteredByUserId;
    @Column(name = "recorded_at", nullable = false) private Instant recordedAt = Instant.now();

    public Long getId() { return id; }
    public LabRequest getRequest() { return request; }
    public void setRequest(LabRequest r) { this.request = r; }
    public String getResultValue() { return resultValue; }
    public void setResultValue(String v) { this.resultValue = v; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String r) { this.remarks = r; }
    public Long getEnteredByUserId() { return enteredByUserId; }
    public void setEnteredByUserId(Long u) { this.enteredByUserId = u; }
    public Instant getRecordedAt() { return recordedAt; }
}
