package com.ambition.bbo.query;

import com.ambition.bbo.api.dto.BboQueryResponse;
import com.ambition.bbo.config.BboProperties;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class QueryCache {

    private final boolean enabled;
    private final long ttlMs;
    private final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();

    public QueryCache(BboProperties properties) {
        this.enabled = properties.getQuery().isEnableCache();
        this.ttlMs = properties.getQuery().getCacheTtlMs();
    }

    public BboQueryResponse get(String key) {
        if (!enabled) {
            return null;
        }
        Entry entry = cache.get(key);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() - entry.cachedAtMs > ttlMs) {
            cache.remove(key);
            return null;
        }
        return entry.value;
    }

    public void put(String key, BboQueryResponse value) {
        if (!enabled) {
            return;
        }
        cleanup();
        cache.put(key, new Entry(value, System.currentTimeMillis()));
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Entry> entry : cache.entrySet()) {
            if (now - entry.getValue().cachedAtMs > ttlMs) {
                cache.remove(entry.getKey(), entry.getValue());
            }
        }
    }

    private record Entry(BboQueryResponse value, long cachedAtMs) {
    }
}
