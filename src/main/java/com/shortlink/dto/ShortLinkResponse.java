package com.shortlink.dto;

import java.time.LocalDateTime;

public class ShortLinkResponse {
    private String shortCode;
    private String shortUrl;
    private String originalUrl;
    private LocalDateTime expiresAt;
    private Long clickCount;

    public ShortLinkResponse() {}

    private ShortLinkResponse(Builder builder) {
        this.shortCode = builder.shortCode;
        this.shortUrl = builder.shortUrl;
        this.originalUrl = builder.originalUrl;
        this.expiresAt = builder.expiresAt;
        this.clickCount = builder.clickCount;
    }

    public static Builder builder() { return new Builder(); }

    public String getShortCode() { return shortCode; }
    public String getShortUrl() { return shortUrl; }
    public String getOriginalUrl() { return originalUrl; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public Long getClickCount() { return clickCount; }

    public static class Builder {
        private String shortCode, shortUrl, originalUrl;
        private LocalDateTime expiresAt;
        private Long clickCount;
        public Builder shortCode(String v) { shortCode = v; return this; }
        public Builder shortUrl(String v) { shortUrl = v; return this; }
        public Builder originalUrl(String v) { originalUrl = v; return this; }
        public Builder expiresAt(LocalDateTime v) { expiresAt = v; return this; }
        public Builder clickCount(Long v) { clickCount = v; return this; }
        public ShortLinkResponse build() { return new ShortLinkResponse(this); }
    }
}
