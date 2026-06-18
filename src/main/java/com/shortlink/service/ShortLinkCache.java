package com.shortlink.service;

import com.shortlink.repository.ShortLinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Component
public class ShortLinkCache {
    private static final Logger log = LoggerFactory.getLogger(ShortLinkCache.class);
    private static final String KEY_PREFIX = "sl:";
    private static final Duration NULL_TTL = Duration.ofMinutes(5);
    private static final Duration DEFAULT_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;
    private final ShortLinkRepository shortLinkRepository;
    private final BloomFilterService bloomFilterService;

    public ShortLinkCache(StringRedisTemplate redisTemplate,
                          ShortLinkRepository shortLinkRepository,
                          BloomFilterService bloomFilterService) {
        this.redisTemplate = redisTemplate;
        this.shortLinkRepository = shortLinkRepository;
        this.bloomFilterService = bloomFilterService;
    }

    public Optional<String> getOriginalUrl(String shortCode) {
        String key = cacheKey(shortCode);
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            if ("NULL".equals(cached)) {
                log.debug("null sentinel hit: {}", shortCode);
                return Optional.empty();
            }
            log.debug("Redis hit: {}", shortCode);
            return Optional.of(cached);
        }
        log.debug("Redis miss, query MySQL: {}", shortCode);
        var dbResult = shortLinkRepository.findActiveByShortCode(shortCode, LocalDateTime.now());
        if (dbResult.isPresent()) {
            var link = dbResult.get();
            put(shortCode, link.getOriginalUrl(), link.getExpiresAt());
            return Optional.of(link.getOriginalUrl());
        } else {
            redisTemplate.opsForValue().set(key, "NULL", NULL_TTL);
            return Optional.empty();
        }
    }

    public Optional<String> getWithBloom(String shortCode) {
        if (!bloomFilterService.mightContain(shortCode)) {
            log.debug("Bloom blocked: {}", shortCode);
            return Optional.empty();
        }
        return getOriginalUrl(shortCode);
    }

    public void put(String shortCode, String originalUrl, LocalDateTime expiresAt) {
        String key = cacheKey(shortCode);
        Duration ttl = computeTtl(expiresAt);
        redisTemplate.opsForValue().set(key, originalUrl, ttl);
        bloomFilterService.put(shortCode);
        log.debug("Cache write + bloom add: {}", shortCode);
    }

    public void evict(String shortCode) {
        redisTemplate.delete(cacheKey(shortCode));
    }

    private String cacheKey(String shortCode) { return KEY_PREFIX + shortCode; }

    private Duration computeTtl(LocalDateTime expiresAt) {
        if (expiresAt == null) return DEFAULT_TTL;
        long remaining = ChronoUnit.SECONDS.between(LocalDateTime.now(), expiresAt);
        if (remaining <= 0) return NULL_TTL;
        return Duration.ofSeconds(remaining + 86400);
    }
}
