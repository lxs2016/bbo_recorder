package com.ambition.bbo.subscription.ws;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class ReconnectCoordinator {

    private static final Logger log = LoggerFactory.getLogger(ReconnectCoordinator.class);

    private final WsConnectionManager wsConnectionManager;
    private final ReconnectPolicy reconnectPolicy;
    private final Counter reconnectCounter;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Map<Integer, Integer> attempts = new ConcurrentHashMap<>();
    private final Map<Integer, Deque<Long>> retryWindows = new ConcurrentHashMap<>();

    public ReconnectCoordinator(
            WsConnectionManager wsConnectionManager,
            ReconnectPolicy reconnectPolicy,
            MeterRegistry meterRegistry
    ) {
        this.wsConnectionManager = wsConnectionManager;
        this.reconnectPolicy = reconnectPolicy;
        this.reconnectCounter = meterRegistry.counter("bbo.subscription.reconnect.count");
    }

    @PostConstruct
    void init() {
        wsConnectionManager.setReconnectCoordinator(this);
    }

    public void onShardFailure(int shardId, String reason) {
        if (!allowRetry(shardId)) {
            log.warn("reconnect skipped by retry limit: shardId={}, reason={}", shardId, reason);
            return;
        }
        int attempt = attempts.merge(shardId, 1, Integer::sum);
        long delayMs = reconnectPolicy.nextDelayMs(attempt);
        log.warn("schedule reconnect: shardId={}, attempt={}, delayMs={}, reason={}", shardId, attempt, delayMs, reason);
        reconnectCounter.increment();
        scheduler.schedule(() -> tryReconnect(shardId), delayMs, TimeUnit.MILLISECONDS);
    }

    private void tryReconnect(int shardId) {
        try {
            int currentAttempt = attempts.getOrDefault(shardId, 0);
            wsConnectionManager.reconnectShard(shardId);
            attempts.put(shardId, 0);
            log.info("reconnect succeeded: shardId={}, attempt={}", shardId, currentAttempt);
        } catch (Exception ex) {
            log.warn("reconnect failed: shardId={}, reason={}", shardId, ex.getMessage());
            onShardFailure(shardId, "reconnect exception: " + ex.getMessage());
        }
    }

    private boolean allowRetry(int shardId) {
        Deque<Long> timestamps = retryWindows.computeIfAbsent(shardId, ignored -> new ConcurrentLinkedDeque<>());
        long now = Instant.now().toEpochMilli();
        while (!timestamps.isEmpty() && now - timestamps.peekFirst() > 60_000) {
            timestamps.pollFirst();
        }
        if (timestamps.size() >= reconnectPolicy.maxRetriesPerMinute()) {
            return false;
        }
        timestamps.offerLast(now);
        return true;
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
    }
}
