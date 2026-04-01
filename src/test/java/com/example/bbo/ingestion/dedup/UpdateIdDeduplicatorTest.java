package com.example.bbo.ingestion.dedup;

import com.example.bbo.config.BboProperties;
import com.example.bbo.ingestion.model.BboTick;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateIdDeduplicatorTest {

    @Test
    void shouldDetectDuplicateWithinTtl() {
        BboProperties properties = new BboProperties();
        properties.getIngestion().setDedupTtlMs(60_000);
        UpdateIdDeduplicator deduplicator = new UpdateIdDeduplicator(properties);

        BboTick tick = new BboTick("BTCUSDT", 1, 1, 1.1, 1, 100, 1_000, 1_000_000);
        assertFalse(deduplicator.isDuplicate(tick));
        assertTrue(deduplicator.isDuplicate(tick));
    }
}
