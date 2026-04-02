package com.ambition.bbo.ingestion;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.buffer.BboBatchBuffer;
import com.ambition.bbo.ingestion.dedup.UpdateIdDeduplicator;
import com.ambition.bbo.ingestion.parser.BookTickerDecoder;
import com.ambition.bbo.ingestion.store.InfluxBatchWriter;
import com.ambition.bbo.ingestion.transform.BboTickMapper;
import com.ambition.bbo.ingestion.validate.EventValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WsToInfluxPipelineIntegrationTest {

    @Test
    void shouldDeduplicateBeforeWrite() {
        BboProperties properties = new BboProperties();
        properties.getIngestion().setBatchSize(1);
        properties.getIngestion().setQueueCapacity(100);

        InfluxBatchWriter writer = mock(InfluxBatchWriter.class);
        when(writer.writeBatch(anyList())).thenReturn(true);

        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        BboBatchBuffer buffer = new BboBatchBuffer(properties, meterRegistry);
        UpdateIdDeduplicator deduplicator = new UpdateIdDeduplicator(properties, meterRegistry);
        deduplicator.start();
        IngestionOrchestrator orchestrator = new IngestionOrchestrator(
                new BookTickerDecoder(new ObjectMapper()),
                new EventValidator(),
                new BboTickMapper(),
                deduplicator,
                buffer,
                writer,
                meterRegistry
        );
        orchestrator.init();

        String msg = """
                {"s":"BTCUSDT","b":"100.1","B":"1.2","a":"100.2","A":"1.3","u":10,"E":1000}
                """;
        orchestrator.onRawMessage(msg);
        orchestrator.onRawMessage(msg);
        orchestrator.flushNow();

        verify(writer, times(1)).writeBatch(anyList());

        buffer.shutdown();
        deduplicator.shutdown();
    }
}
