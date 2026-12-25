package com.openhcms.notification.entity;

import com.openhcms.organization.entity.Organization;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false) private Organization organization;
    @Column(name = "user_id") private Long userId;
    @Column(name = "channel", length = 20, nullable = false) private String channel = "IN_APP";
    @Column(name = "category", length = 40, nullable = false) private String category = "SYSTEM";
    @Column(name = "title", length = 200, nullable = false) private String title;
    @Column(name = "message", columnDefinition = "TEXT", nullable = false) private String message;
    @Column(name = "is_read", nullable = false) private boolean read;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public Long getUserId() { return userId; }
    public void setUserId(Long u) { this.userId = u; }
    public String getChannel() { return channel; }
    public void setChannel(String c) { this.channel = c; }
    public String getCategory() { return category; }
    public void setCategory(String c) { this.category = c; }
    public String getTitle() { return title; }
    public void setTitle(String t) { this.title = t; }
    public String getMessage() { return message; }
    public void setMessage(String m) { this.message = m; }
    public boolean isRead() { return read; }
    public void setRead(boolean r) { this.read = r; }
    public Instant getCreatedAt() { return createdAt; }
}
