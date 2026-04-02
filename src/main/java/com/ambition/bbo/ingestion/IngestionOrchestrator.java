package com.ambition.bbo.ingestion;

import com.ambition.bbo.ingestion.buffer.BboBatchBuffer;
import com.ambition.bbo.ingestion.dedup.UpdateIdDeduplicator;
import com.ambition.bbo.ingestion.model.BboTick;
import com.ambition.bbo.ingestion.model.BookTickerEvent;
import com.ambition.bbo.ingestion.parser.BookTickerDecoder;
import com.ambition.bbo.ingestion.store.InfluxBatchWriter;
import com.ambition.bbo.ingestion.transform.BboTickMapper;
import com.ambition.bbo.ingestion.validate.EventValidator;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Optional;

@Component
public class IngestionOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(IngestionOrchestrator.class);

    private final BookTickerDecoder decoder;
    private final EventValidator validator;
    private final BboTickMapper tickMapper;
    private final UpdateIdDeduplicator deduplicator;
    private final BboBatchBuffer buffer;
    private final InfluxBatchWriter writer;
    private final Counter receivedCount;
    private final Counter validCount;
    private final Counter invalidCount;
    private final Counter duplicateCount;

    public IngestionOrchestrator(
            BookTickerDecoder decoder,
            EventValidator validator,
            BboTickMapper tickMapper,
            UpdateIdDeduplicator deduplicator,
            BboBatchBuffer buffer,
            InfluxBatchWriter writer,
            MeterRegistry meterRegistry
    ) {
        this.decoder = decoder;
        this.validator = validator;
        this.tickMapper = tickMapper;
        this.deduplicator = deduplicator;
        this.buffer = buffer;
        this.writer = writer;
        this.receivedCount = meterRegistry.counter("bbo.ingestion.received.count");
        this.validCount = meterRegistry.counter("bbo.ingestion.valid.count");
        this.invalidCount = meterRegistry.counter("bbo.ingestion.invalid.count");
        this.duplicateCount = meterRegistry.counter("bbo.ingestion.duplicate.count");
    }

    @PostConstruct
    void init() {
        buffer.setFlushConsumer(this::flushBatch);
    }

    public void onRawMessage(String message) {
        if (isCommandResponse(message)) {
            log.debug("ingestion command response ignored");
            return;
        }
        receivedCount.increment();
        Optional<BookTickerEvent> decoded = decoder.decode(message);
        if (decoded.isEmpty()) {
            invalidCount.increment();
            log.warn("ingestion decode failed: messageLength={}", message == null ? 0 : message.length());
            return;
        }
        BookTickerEvent event = decoded.get();
        if (!validator.isValid(event)) {
            invalidCount.increment();
            log.warn("ingestion validation failed: symbol={}, updateId={}", event.symbol(), event.updateId());
            return;
        }
        validCount.increment();

        BboTick tick = tickMapper.toTick(event);
        if (deduplicator.isDuplicate(tick)) {
            duplicateCount.increment();
            log.debug("ingestion duplicate dropped: symbol={}, updateId={}", tick.symbol(), tick.updateId());
            return;
        }
        boolean queued = buffer.add(tick);
        if (!queued) {
            log.warn("ingestion queue add failed: symbol={}, updateId={}", tick.symbol(), tick.updateId());
        }
    }

    public void flushNow() {
        buffer.flushBlocking("manual");
    }

    private void flushBatch(List<BboTick> batch) {
        writer.writeBatch(batch);
    }

    private boolean isCommandResponse(String message) {
        return message != null && message.contains("\"result\"") && message.contains("\"id\"");
    }
}
