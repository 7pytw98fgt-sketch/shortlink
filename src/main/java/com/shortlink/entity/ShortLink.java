package com.shortlink.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;

@Entity
@Table(name = "short_links")
@SQLRestriction("is_deleted = 0")
public class ShortLink {

    @Id
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "short_code", nullable = false, length = 16, unique = true)
    private String shortCode;

    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted;

    public ShortLink() {}

    private ShortLink(Builder b) {
        this.id = b.id; this.shortCode = b.shortCode; this.originalUrl = b.originalUrl;
        this.expiresAt = b.expiresAt; this.isDeleted = false;
    }

    public static Builder builder() { return new Builder(); }

    @Transient
    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (isDeleted == null) isDeleted = false;
    }

    // getters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String v) { this.shortCode = v; }
    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String v) { this.originalUrl = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime v) { this.expiresAt = v; }
    public Boolean getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Boolean v) { this.isDeleted = v; }

    public static class Builder {
        private Long id; private String shortCode, originalUrl; private LocalDateTime expiresAt;
        public Builder id(Long v) { id = v; return this; }
        public Builder shortCode(String v) { shortCode = v; return this; }
        public Builder originalUrl(String v) { originalUrl = v; return this; }
        public Builder expiresAt(LocalDateTime v) { expiresAt = v; return this; }
        public ShortLink build() { return new ShortLink(this); }
    }
}
