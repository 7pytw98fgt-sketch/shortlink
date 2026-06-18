package com.shortlink.service;

import com.shortlink.config.ShortLinkProperties;
import com.shortlink.dto.ShortLinkResponse;
import com.shortlink.entity.ClickRecord;
import com.shortlink.entity.ShortLink;
import com.shortlink.repository.ClickRecordRepository;
import com.shortlink.repository.ShortLinkRepository;
import com.shortlink.util.Base62;
import com.shortlink.util.SnowflakeIdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.LocalDateTime;

@Service
public class ShortLinkService {
    private static final Logger log = LoggerFactory.getLogger(ShortLinkService.class);

    private final ShortLinkRepository shortLinkRepository;
    private final ClickRecordRepository clickRecordRepository;
    private final ShortLinkCache cache;
    private final ShortLinkProperties properties;
    private final SnowflakeIdGenerator idGenerator = SnowflakeIdGenerator.getInstance();

    public ShortLinkService(ShortLinkRepository shortLinkRepository,
                            ClickRecordRepository clickRecordRepository,
                            ShortLinkCache cache,
                            ShortLinkProperties properties) {
        this.shortLinkRepository = shortLinkRepository;
        this.clickRecordRepository = clickRecordRepository;
        this.cache = cache;
        this.properties = properties;
    }

    @Transactional
    public ShortLinkResponse create(String originalUrl, Integer expireDays) {
        String normalizedUrl = normalizeUrl(originalUrl);
        var existing = shortLinkRepository.findByOriginalUrl(normalizedUrl);
        if (existing.isPresent()) {
            log.info("URL exists, returning existing short code: {}", existing.get().getShortCode());
            return toResponse(existing.get());
        }
        long id = idGenerator.nextId();
        String shortCode = Base62.encode(id);
        if (shortCode.length() < properties.getShortCodeLength()) {
            shortCode = "0".repeat(properties.getShortCodeLength() - shortCode.length()) + shortCode;
        }
        ShortLink shortLink = ShortLink.builder()
                .id(id).shortCode(shortCode).originalUrl(normalizedUrl)
                .expiresAt(expireDays != null ? LocalDateTime.now().plusDays(expireDays) : null)
                .build();
        shortLink = shortLinkRepository.save(shortLink);
        cache.put(shortCode, normalizedUrl, shortLink.getExpiresAt());
        log.info("Short link created: {} -> {}", shortCode, normalizedUrl);
        return toResponse(shortLink);
    }

    public ShortLink resolve(String shortCode) {
        String originalUrl = cache.getWithBloom(shortCode)
                .orElseThrow(() -> new IllegalArgumentException("short link not found or expired: " + shortCode));

        // Need full ShortLink for the response/redirect
        return shortLinkRepository.findActiveByShortCode(shortCode, LocalDateTime.now())
                .orElseThrow(() -> new IllegalArgumentException("short link not found or expired: " + shortCode));
    }

    public void recordClick(String shortCode, String ip, String userAgent, String referer) {
        clickRecordRepository.save(ClickRecord.builder()
                .shortCode(shortCode).ip(ip).userAgent(userAgent).referer(referer).build());
    }

    public long getClickCount(String shortCode) {
        return clickRecordRepository.countByShortCode(shortCode);
    }

    public ShortLinkResponse toResponse(ShortLink entity) {
        return ShortLinkResponse.builder()
                .shortCode(entity.getShortCode())
                .shortUrl(properties.getDomain() + "/" + entity.getShortCode())
                .originalUrl(entity.getOriginalUrl())
                .expiresAt(entity.getExpiresAt())
                .clickCount(clickRecordRepository.countByShortCode(entity.getShortCode()))
                .build();
    }

    private String normalizeUrl(String url) {
        try {
            URL parsed = new URL(url.trim());
            String protocol = parsed.getProtocol().toLowerCase();
            String host = parsed.getHost().toLowerCase();
            int port = parsed.getPort();
            String path = parsed.getFile();
            StringBuilder sb = new StringBuilder();
            sb.append(protocol).append("://").append(host);
            if (port > 0 && port != 80 && port != 443) sb.append(":").append(port);
            if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
            sb.append(path);
            return sb.toString();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("invalid URL: " + url, e);
        }
    }
}
