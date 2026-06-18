package com.shortlink.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.NetworkInterface;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * 雪花算法 ID 生成器（单机版）。
 *
 * <h3>64 位结构：</h3>
 * <pre>
 * | 1 bit 保留 | 41 bit 时间戳（ms） | 10 bit 机器 ID | 12 bit 序列号 |
 * </pre>
 *
 * <p>理论 QPS：409.6 万/秒/每台机器（2^12 × 1000ms）
 * <p>可用 69 年（从 2025 年算起）
 *
 * <h3>为什么不用数据库自增 ID：</h3>
 * <ul>
 *   <li>自增 ID 在分库分表时会产生冲突</li>
 *   <li>数据库成为单点瓶颈——高并发下 ID 生成本身可能阻塞</li>
 *   <li>雪花算法可以在应用层直接生成，无网络开销</li>
 * </ul>
 */
public class SnowflakeIdGenerator {

    private static final Logger log = LoggerFactory.getLogger(SnowflakeIdGenerator.class);

    // -- 时间起点：2025-01-01 00:00:00 UTC（可调）
    private static final long EPOCH = Instant.parse("2025-01-01T00:00:00Z").toEpochMilli();

    // 各段位数
    private static final long WORKER_ID_BITS = 5L;
    private static final long DATACENTER_ID_BITS = 5L;
    private static final long SEQUENCE_BITS = 12L;

    // 最大值
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);       // 31
    private static final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_ID_BITS); // 31
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);         // 4095

    // 偏移量
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATACENTER_ID_BITS;
    private static final long DATACENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;

    private final long workerId;
    private final long datacenterId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    /**
     * 创建生成器实例。
     *
     * @param workerId     工作机器 ID（0-31）
     * @param datacenterId 数据中心 ID（0-31）
     */
    public SnowflakeIdGenerator(long workerId, long datacenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException("workerId must be in [0, " + MAX_WORKER_ID + "]");
        }
        if (datacenterId > MAX_DATACENTER_ID || datacenterId < 0) {
            throw new IllegalArgumentException("datacenterId must be in [0, " + MAX_DATACENTER_ID + "]");
        }
        this.workerId = workerId;
        this.datacenterId = datacenterId;
        log.info("SnowflakeIdGenerator initialized: datacenter={}, worker={}", datacenterId, workerId);
    }

    /**
     * 生成下一个 ID（线程安全）。
     */
    public synchronized long nextId() {
        long timestamp = currentTimeMillis();

        // 时钟回拨检测
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            log.error("Clock moved backwards by {}ms. Refusing to generate ID.", offset);
            throw new IllegalStateException(
                    String.format("Clock moved backwards. Refusing to generate id for %d milliseconds", offset));
        }

        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                // 当前毫秒序列号用完，等待下一毫秒
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - EPOCH) << TIMESTAMP_LEFT_SHIFT)
                | (datacenterId << DATACENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    private long waitNextMillis(long lastTimestamp) {
        long timestamp = currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = currentTimeMillis();
        }
        return timestamp;
    }

    private long currentTimeMillis() {
        return System.currentTimeMillis();
    }

    // ---------- 静态工厂（单机部署用） ----------

    private static final SnowflakeIdGenerator INSTANCE = new SnowflakeIdGenerator(
            generateWorkerId(), 1);

    public static SnowflakeIdGenerator getInstance() {
        return INSTANCE;
    }

    /**
     * 基于 MAC 地址和 JVM PID 自动生成 workerId（单机场景）。
     */
    private static long generateWorkerId() {
        try {
            StringBuilder sb = new StringBuilder();
            NetworkInterface.networkInterfaces().forEach(ni -> {
                try {
                    byte[] mac = ni.getHardwareAddress();
                    if (mac != null) {
                        sb.append(String.format("%02x", mac[mac.length - 1]));
                    }
                } catch (Exception ignored) {
                }
            });
            String pid = String.valueOf(ProcessHandle.current().pid());
            long hash = Math.abs(sb.append(pid).toString().hashCode());
            return hash % (MAX_WORKER_ID + 1);
        } catch (Exception e) {
            return new SecureRandom().nextInt((int) MAX_WORKER_ID + 1);
        }
    }
}
