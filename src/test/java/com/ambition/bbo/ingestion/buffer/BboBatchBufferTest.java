package com.ambition.bbo.ingestion.buffer;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BboBatchBufferTest {

    @Test
    void shouldFlushWhenBatchSizeReached() {
        BboProperties properties = new BboProperties();
        properties.getIngestion().setBatchSize(2);
        properties.getIngestion().setQueueCapacity(10);
        properties.getIngestion().setFlushIntervalMs(10000);

        BboBatchBuffer buffer = new BboBatchBuffer(properties, new SimpleMeterRegistry());
        List<List<BboTick>> flushed = new ArrayList<>();
        buffer.setFlushConsumer(batch -> flushed.add(List.copyOf(batch)));

        buffer.add(new BboTick("BTCUSDT", 1, 1, 2, 1, 1, 1));
        buffer.add(new BboTick("ETHUSDT", 1, 1, 2, 1, 2, 1));

        buffer.flushBlocking("test");

        assertEquals(1, flushed.size());
        assertEquals(2, flushed.getFirst().size());

        buffer.shutdown();
    }
}
