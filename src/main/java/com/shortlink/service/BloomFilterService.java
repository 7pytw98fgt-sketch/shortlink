package com.shortlink.service;

import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;
import com.shortlink.entity.ShortLink;
import com.shortlink.repository.ShortLinkRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class BloomFilterService {
    private static final Logger log = LoggerFactory.getLogger(BloomFilterService.class);
    private static final int EXPECTED_INSERTIONS = 1_000_000;
    private static final double FPP = 0.0001;

    private final ShortLinkRepository shortLinkRepository;
    private volatile BloomFilter<String> filter;

    public BloomFilterService(ShortLinkRepository shortLinkRepository) {
        this.shortLinkRepository = shortLinkRepository;
    }

    @PostConstruct
    public void init() {
        filter = BloomFilter.create(Funnels.stringFunnel(StandardCharsets.UTF_8), EXPECTED_INSERTIONS, FPP);
        log.info("Bloom filter init: loading short codes from DB...");
        long count = 0;
        List<ShortLink> all = shortLinkRepository.findAll();
        for (ShortLink link : all) { filter.put(link.getShortCode()); count++; }
        log.info("Bloom filter init done: {} short codes loaded, ~{} MB memory", count, count * 0.0017);
    }

    public boolean mightContain(String shortCode) { return filter.mightContain(shortCode); }
    public void put(String shortCode) { filter.put(shortCode); }
    public long approximateElementCount() { return filter.approximateElementCount(); }
}
