package com.shortlink.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "click_records")
public class ClickRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "short_code", nullable = false, length = 16)
    private String shortCode;

    @Column(name = "clicked_at", nullable = false, updatable = false)
    private LocalDateTime clickedAt;

    @Column(name = "ip", length = 45)
    private String ip;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "referer", length = 2048)
    private String referer;

    public ClickRecord() {}

    private ClickRecord(Builder b) {
        this.shortCode = b.shortCode; this.ip = b.ip;
        this.userAgent = b.userAgent; this.referer = b.referer;
    }

    public static Builder builder() { return new Builder(); }

    @PrePersist
    public void prePersist() {
        if (clickedAt == null) clickedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String v) { this.shortCode = v; }
    public LocalDateTime getClickedAt() { return clickedAt; }
    public void setClickedAt(LocalDateTime v) { this.clickedAt = v; }
    public String getIp() { return ip; }
    public void setIp(String v) { this.ip = v; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String v) { this.userAgent = v; }
    public String getReferer() { return referer; }
    public void setReferer(String v) { this.referer = v; }

    public static class Builder {
        private String shortCode, ip, userAgent, referer;
        public Builder shortCode(String v) { shortCode = v; return this; }
        public Builder ip(String v) { ip = v; return this; }
        public Builder userAgent(String v) { userAgent = v; return this; }
        public Builder referer(String v) { referer = v; return this; }
        public ClickRecord build() { return new ClickRecord(this); }
    }
}
