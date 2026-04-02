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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Component
public class BboBatchBuffer {

    private static final Logger log = LoggerFactory.getLogger(BboBatchBuffer.class);
    private static final long FLUSH_BLOCK_TIMEOUT_SEC = 60L;

    private final int batchSize;
    private final int flushIntervalMs;
    private final boolean dropOnOverload;
    private final BlockingQueue<BboTick> queue;
    private final DistributionSummary batchSizeSummary;
    private final Counter droppedCount;
    private final ScheduledExecutorService flushScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "bbo-flush-scheduler");
        t.setDaemon(true);
        return t;
    });
    private final ExecutorService writerExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "bbo-batch-writer");
        t.setDaemon(false);
        return t;
    });
    private final AtomicBoolean batchDrainRunning = new AtomicBoolean(false);
    private volatile boolean acceptWrites = true;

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

        if (acceptWrites && queue.size() >= batchSize) {
            scheduleBatchDrainIfNeeded();
        }
        return true;
    }

    private void scheduleBatchDrainIfNeeded() {
        if (!acceptWrites || queue.size() < batchSize) {
            return;
        }
        if (!batchDrainRunning.compareAndSet(false, true)) {
            return;
        }
        writerExecutor.execute(() -> {
            try {
                while (acceptWrites && queue.size() >= batchSize) {
                    drainOneBatch("batch_size");
                }
            } finally {
                batchDrainRunning.set(false);
                if (acceptWrites && queue.size() >= batchSize) {
                    scheduleBatchDrainIfNeeded();
                }
            }
        });
    }

    private void drainOneBatch(String reason) {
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

    private void flushByInterval() {
        if (!acceptWrites) {
            return;
        }
        writerExecutor.execute(() -> drainOneBatch("interval"));
    }

    /**
     * Blocks until the writer thread has drained the queue (used for manual flush and shutdown).
     */
    public void flushBlocking(String reason) {
        try {
            Future<?> future = writerExecutor.submit(() -> {
                while (!queue.isEmpty()) {
                    drainOneBatch(reason);
                }
            });
            future.get(FLUSH_BLOCK_TIMEOUT_SEC, TimeUnit.SECONDS);
        } catch (Exception ex) {
            log.warn("flushBlocking failed: reason={}, message={}", reason, ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        acceptWrites = false;
        flushScheduler.shutdownNow();
        try {
            flushScheduler.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        flushBlocking("shutdown");
        writerExecutor.shutdown();
        try {
            if (!writerExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warn("bbo-batch-writer did not terminate in time");
                writerExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            writerExecutor.shutdownNow();
        }
    }
}
