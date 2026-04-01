package com.ambition.bbo.ingestion.dedup;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UpdateIdDeduplicator {

    private final long ttlMs;
    private final ConcurrentHashMap<String, Long> seen = new ConcurrentHashMap<>();

    public UpdateIdDeduplicator(BboProperties properties) {
        this.ttlMs = properties.getIngestion().getDedupTtlMs();
    }

    public boolean isDuplicate(BboTick tick) {
        cleanup();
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
}
