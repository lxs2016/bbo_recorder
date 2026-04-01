package com.ambition.bbo.ingestion.buffer;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Component
public class BboBatchBuffer {

    private static final Logger log = LoggerFactory.getLogger(BboBatchBuffer.class);

    private final int batchSize;
    private final int flushIntervalMs;
    private final boolean dropOnOverload;
    private final BlockingQueue<BboTick> queue;
    private final DistributionSummary batchSizeSummary;
    private final Counter droppedCount;
    private final ScheduledExecutorService flushScheduler = Executors.newSingleThreadScheduledExecutor();
    private Consumer<List<BboTick>> flushConsumer = ticks -> {};

    public BboBatchBuffer(BboProperties properties, MeterRegistry meterRegistry) {
        this.batchSize = properties.getIngestion().getBatchSize();
        this.flushIntervalMs = properties.getIngestion().getFlushIntervalMs();
        this.dropOnOverload = properties.getIngestion().isDropOnOverload();
        this.queue = new LinkedBlockingQueue<>(properties.getIngestion().getQueueCapacity());
        Gauge.builder("bbo.ingestion.queue.depth", queue::size).register(meterRegistry);
        this.batchSizeSummary = DistributionSummary.builder("bbo.ingestion.batch.size").register(meterRegistry);
        this.droppedCount = meterRegistry.counter("bbo.ingestion.drop.count");
    }

    @PostConstruct
    void start() {
        flushScheduler.scheduleAtFixedRate(this::flushByInterval, flushIntervalMs, flushIntervalMs, TimeUnit.MILLISECONDS);
    }

    public void setFlushConsumer(Consumer<List<BboTick>> flushConsumer) {
        this.flushConsumer = flushConsumer;
    }

    public boolean add(BboTick tick) {
        if (dropOnOverload) {
            boolean offered = queue.offer(tick);
            if (!offered) {
                droppedCount.increment();
                log.warn("bbo queue full, tick dropped: symbol={}, updateId={}, queueCapacity={}",
                        tick.symbol(), tick.updateId(), queue.size());
                return false;
            }
        } else {
            try {
                queue.put(tick);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        if (queue.size() >= batchSize) {
            flush("batch_size");
        }
        return true;
    }

    public synchronized void flush(String reason) {
        int beforeDepth = queue.size();
        List<BboTick> batch = new ArrayList<>(batchSize);
        queue.drainTo(batch, batchSize);
        if (!batch.isEmpty()) {
            batchSizeSummary.record(batch.size());
            log.info("flush bbo batch: batchSize={}, flushReason={}, queueDepthBefore={}, queueDepthAfter={}",
                    batch.size(), reason, beforeDepth, queue.size());
            flushConsumer.accept(batch);
        }
    }

    @PreDestroy
    void shutdown() {
        flushScheduler.shutdownNow();
        flush("shutdown");
    }

    private void flushByInterval() {
        flush("interval");
    }
}
