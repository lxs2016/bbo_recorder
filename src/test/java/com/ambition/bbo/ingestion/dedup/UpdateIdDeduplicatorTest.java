package com.ambition.bbo.ingestion.dedup;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateIdDeduplicatorTest {

    @Test
    void shouldDetectDuplicateWithinTtl() {
        BboProperties properties = new BboProperties();
        properties.getIngestion().setDedupTtlMs(60_000);
        UpdateIdDeduplicator deduplicator = new UpdateIdDeduplicator(properties, new SimpleMeterRegistry());
        deduplicator.start();

        try {
            BboTick tick = new BboTick("BTCUSDT", 1, 1, 1.1, 1, 100, 1_000);
            assertFalse(deduplicator.isDuplicate(tick));
            assertTrue(deduplicator.isDuplicate(tick));
        } finally {
            deduplicator.shutdown();
        }
    }

    @Test
    void shouldNotTreatAsDuplicateAfterTtlWhenCleanupRuns() throws Exception {
        BboProperties properties = new BboProperties();
        properties.getIngestion().setDedupTtlMs(300);
        UpdateIdDeduplicator deduplicator = new UpdateIdDeduplicator(properties, new SimpleMeterRegistry());
        deduplicator.start();

        try {
            BboTick tick = new BboTick("ETHUSDT", 1, 1, 1.1, 1, 200, 1_000);
            assertFalse(deduplicator.isDuplicate(tick));
            assertTrue(deduplicator.isDuplicate(tick));
            Thread.sleep(600L);
            assertFalse(deduplicator.isDuplicate(tick));
        } finally {
            deduplicator.shutdown();
        }
    }
}
