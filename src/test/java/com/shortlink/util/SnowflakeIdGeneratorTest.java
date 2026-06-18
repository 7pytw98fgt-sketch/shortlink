package com.shortlink.util;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

class SnowflakeIdGeneratorTest {
    private final SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1, 1);

    @Test
    void generatesUniqueIds() {
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 100_000; i++) { assertTrue(ids.add(generator.nextId())); }
    }

    @Test
    void monoIncreasing() {
        long prev = generator.nextId();
        for (int i = 0; i < 10_000; i++) {
            long curr = generator.nextId();
            assertTrue(curr > prev);
            prev = curr;
        }
    }

    @Test
    void concurrentUniqueness() throws InterruptedException {
        int threads = 8, idsPerThread = 5000;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        Set<Long> ids = ConcurrentHashMap.newKeySet(threads * idsPerThread);
        CountDownLatch latch = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < idsPerThread; i++) {
                        if (!ids.add(generator.nextId())) fail("duplicate ID");
                    }
                } finally { latch.countDown(); }
            });
        }
        latch.await(); executor.shutdown();
        assertEquals(threads * idsPerThread, ids.size());
    }

    @Test
    void invalidWorkerId_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(32, 1));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(-1, 1));
    }

    @Test
    void approximateQPS() {
        int iterations = 100_000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) generator.nextId();
        double qps = iterations / ((System.nanoTime() - start) / 1_000_000_000.0);
        System.out.printf("Snowflake ID QPS: %.0f%n", qps);
        assertTrue(qps > 1_000_000);
    }
}
