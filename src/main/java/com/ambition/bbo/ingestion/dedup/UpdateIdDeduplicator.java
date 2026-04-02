package com.ambition.bbo.ingestion.dedup;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class UpdateIdDeduplicator {

    private final long ttlMs;
    private final long cleanupIntervalMs;
    private final ConcurrentHashMap<String, Long> seen = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "bbo-dedup-cleanup");
        t.setDaemon(true);
        return t;
    });

    public UpdateIdDeduplicator(BboProperties properties, MeterRegistry meterRegistry) {
        this.ttlMs = properties.getIngestion().getDedupTtlMs();
        this.cleanupIntervalMs = Math.min(1000L, Math.max(100L, ttlMs / 4L));
        Gauge.builder("bbo.ingestion.dedup.seen.size", seen::size).register(meterRegistry);
    }

    @PostConstruct
    public void start() {
        cleanupScheduler.scheduleAtFixedRate(this::cleanup, cleanupIntervalMs, cleanupIntervalMs, TimeUnit.MILLISECONDS);
    }

    public boolean isDuplicate(BboTick tick) {
        String key = tick.symbol() + ":" + tick.updateId();
        Long previous = seen.putIfAbsent(key, System.currentTimeMillis());
        return previous != null;
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> it = seen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> entry = it.next();
            if (now - entry.getValue() > ttlMs) {
                seen.remove(entry.getKey(), entry.getValue());
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        cleanupScheduler.shutdownNow();
        try {
            cleanupScheduler.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        cleanup();
    }
}
