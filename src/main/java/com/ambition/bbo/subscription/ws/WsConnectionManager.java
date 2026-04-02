package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.IngestionOrchestrator;
import com.ambition.bbo.subscription.SubscriptionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WsConnectionManager {

    private static final Logger log = LoggerFactory.getLogger(WsConnectionManager.class);

    private final BboProperties properties;
    private final SubscriptionRegistry registry;
    private final WsShardPlanner shardPlanner;
    private final WsLocalBindAddresses wsLocalBindAddresses;
    private final ObjectMapper objectMapper;
    private final IngestionOrchestrator ingestionOrchestrator;
    private final Map<Integer, BinanceWsConnection> connections = new ConcurrentHashMap<>();
    private final Map<Integer, Set<String>> shardSymbols = new ConcurrentHashMap<>();
    private final Map<String, Integer> symbolShards = new ConcurrentHashMap<>();
    private final Object stateLock = new Object();

    private volatile ReconnectCoordinator reconnectCoordinator;

    public WsConnectionManager(
            BboProperties properties,
            SubscriptionRegistry registry,
            WsShardPlanner shardPlanner,
            WsLocalBindAddresses wsLocalBindAddresses,
            ObjectMapper objectMapper,
            IngestionOrchestrator ingestionOrchestrator
    ) {
        this.properties = properties;
        this.registry = registry;
        this.shardPlanner = shardPlanner;
        this.wsLocalBindAddresses = wsLocalBindAddresses;
        this.objectMapper = objectMapper;
        this.ingestionOrchestrator = ingestionOrchestrator;
    }

    public void setReconnectCoordinator(ReconnectCoordinator reconnectCoordinator) {
        this.reconnectCoordinator = reconnectCoordinator;
    }

    public List<String> subscribeSymbols(List<String> symbols) {
        log.info("ws subscribe requested: symbolsCount={}", symbols == null ? 0 : symbols.size());
        List<String> accepted = new ArrayList<>();
        Map<Integer, List<String>> byShard = new HashMap<>();
        synchronized (stateLock) {
            for (String symbol : symbols) {
                Integer existingShard = symbolShards.get(symbol);
                if (existingShard != null) {
                    byShard.computeIfAbsent(existingShard, ignored -> new ArrayList<>()).add(symbol);
                    continue;
                }
                int shardId = shardPlanner.selectShard(shardSymbols, properties.getSubscription().getMaxStreamsPerConnection());
                shardSymbols.computeIfAbsent(shardId, ignored -> ConcurrentHashMap.newKeySet()).add(symbol);
                symbolShards.put(symbol, shardId);
                byShard.computeIfAbsent(shardId, ignored -> new ArrayList<>()).add(symbol);
            }
        }
        for (Map.Entry<Integer, List<String>> entry : byShard.entrySet()) {
            int shardId = entry.getKey();
            List<String> shardList = entry.getValue();
            BinanceWsConnection connection;
            synchronized (stateLock) {
                connection = connections.computeIfAbsent(shardId, this::newConnection);
            }
            List<List<String>> batches = partition(shardList, properties.getSubscription().getWsCommandBatchSize());
            for (int i = 0; i < batches.size(); i++) {
                List<String> batch = batches.get(i);
                boolean ok = connection.subscribeSymbols(batch);
                if (ok) {
                    synchronized (stateLock) {
                        for (String symbol : batch) {
                            shardSymbols.get(shardId).add(symbol);
                            registry.markConnected(symbol, shardId);
                        }
                    }
                    accepted.addAll(batch);
                } else {
                    synchronized (stateLock) {
                        for (String symbol : batch) {
                            registry.markFailed(symbol, "subscribe command failed");
                            Set<String> symbolsInShard = shardSymbols.get(shardId);
                            if (symbolsInShard != null) {
                                symbolsInShard.remove(symbol);
                            }
                            symbolShards.remove(symbol);
                        }
                    }
                    log.warn("ws subscribe batch failed: shardId={}, batchSize={}", shardId, batch.size());
                    triggerReconnect(shardId, "subscribe command failed");
                    break;
                }
                throttleBetweenBatches(i, batches.size());
            }
        }
        log.info("ws subscribe completed: requested={}, accepted={}", symbols.size(), accepted.size());
        return accepted;
    }

    public List<String> unsubscribeSymbols(List<String> symbols) {
        log.info("ws unsubscribe requested: symbolsCount={}", symbols == null ? 0 : symbols.size());
        List<String> accepted = new ArrayList<>();
        Map<Integer, List<String>> byShard = new HashMap<>();
        synchronized (stateLock) {
            for (String symbol : symbols) {
                Integer shardId = symbolShards.get(symbol);
                if (shardId == null) {
                    registry.markUnsubscribed(symbol);
                    accepted.add(symbol);
                    continue;
                }
                byShard.computeIfAbsent(shardId, ignored -> new ArrayList<>()).add(symbol);
            }
        }

        for (Map.Entry<Integer, List<String>> entry : byShard.entrySet()) {
            int shardId = entry.getKey();
            List<String> shardList = entry.getValue();
            BinanceWsConnection connection;
            synchronized (stateLock) {
                connection = connections.get(shardId);
            }
            List<List<String>> batches = partition(shardList, properties.getSubscription().getWsCommandBatchSize());
            for (int i = 0; i < batches.size(); i++) {
                List<String> batch = batches.get(i);
                boolean ok = connection == null || connection.unsubscribeSymbols(batch);
                if (ok) {
                    synchronized (stateLock) {
                        Set<String> symbolsInShard = shardSymbols.get(shardId);
                        for (String symbol : batch) {
                            if (symbolsInShard != null) {
                                symbolsInShard.remove(symbol);
                            }
                            symbolShards.remove(symbol);
                            registry.markUnsubscribed(symbol);
                        }
                    }
                    accepted.addAll(batch);
                } else {
                    synchronized (stateLock) {
                        for (String symbol : batch) {
                            registry.markFailed(symbol, "unsubscribe command failed");
                        }
                    }
                    log.warn("ws unsubscribe batch failed: shardId={}, batchSize={}", shardId, batch.size());
                    triggerReconnect(shardId, "unsubscribe command failed");
                    break;
                }
                throttleBetweenBatches(i, batches.size());
            }
        }
        log.info("ws unsubscribe completed: requested={}, accepted={}", symbols.size(), accepted.size());
        return accepted;
    }

    public void reconnectShard(int shardId) {
        Set<String> symbols;
        synchronized (stateLock) {
            symbols = Set.copyOf(shardSymbols.getOrDefault(shardId, Set.of()));
        }
        log.info("ws reconnect start: shardId={}, symbolsCount={}", shardId, symbols.size());
        BinanceWsConnection old;
        synchronized (stateLock) {
            old = connections.remove(shardId);
        }
        if (old != null) {
            old.close();
        }

        BinanceWsConnection fresh = newConnection(shardId);
        synchronized (stateLock) {
            connections.put(shardId, fresh);
        }
        if (symbols.isEmpty()) {
            return;
        }

        List<List<String>> batches = partition(List.copyOf(symbols), properties.getSubscription().getWsCommandBatchSize());
        for (int i = 0; i < batches.size(); i++) {
            List<String> batch = batches.get(i);
            boolean ok = fresh.subscribeSymbols(batch);
            if (!ok) {
                synchronized (stateLock) {
                    for (String symbol : symbols) {
                        registry.markFailed(symbol, "reconnect replay failed");
                    }
                }
                log.warn("ws reconnect replay failed: shardId={}, symbolsCount={}", shardId, symbols.size());
                triggerReconnect(shardId, "reconnect replay failed");
                return;
            }
            throttleBetweenBatches(i, batches.size());
        }

        synchronized (stateLock) {
            for (String symbol : symbols) {
                registry.markConnected(symbol, shardId);
            }
        }
        log.info("ws reconnect finished: shardId={}, symbolsCount={}", shardId, symbols.size());
    }

    public boolean listRemoteSubscriptions(int shardId) {
        BinanceWsConnection connection;
        synchronized (stateLock) {
            connection = connections.get(shardId);
        }
        return connection != null && connection.listSubscriptions();
    }

    public Map<Integer, Set<String>> shardSymbolsSnapshot() {
        return Map.copyOf(shardSymbols);
    }

    private BinanceWsConnection newConnection(int shardId) {
        InetAddress localBind = wsLocalBindAddresses.forShard(shardId).orElse(null);
        log.info("ws connection creating: shardId={}, localBind={}",
                shardId, localBind != null ? localBind.getHostAddress() : "default");
        BinanceWsConnection connection = new BinanceWsConnection(
                properties.getBinance().getWsBaseUrl(),
                properties.getSubscription().getWsConnectTimeoutMs(),
                shardId,
                objectMapper,
                ingestionOrchestrator::onRawMessage,
                reason -> triggerReconnect(shardId, reason),
                localBind
        );
        if (!connection.connect()) {
            log.warn("ws shard connect failed: shardId={}", shardId);
            triggerReconnect(shardId, "initial connect failed");
        }
        return connection;
    }

    private void triggerReconnect(int shardId, String reason) {
        ReconnectCoordinator coordinator = reconnectCoordinator;
        if (coordinator != null) {
            log.warn("ws reconnect trigger: shardId={}, reason={}", shardId, reason);
            coordinator.onShardFailure(shardId, reason);
        }
    }

    private List<List<String>> partition(List<String> symbols, int batchSize) {
        List<List<String>> partitions = new ArrayList<>();
        for (int i = 0; i < symbols.size(); i += batchSize) {
            partitions.add(symbols.subList(i, Math.min(i + batchSize, symbols.size())));
        }
        return partitions;
    }

    private void throttleBetweenBatches(int index, int total) {
        int intervalMs = properties.getSubscription().getWsCommandIntervalMs();
        if (intervalMs <= 0 || index >= total - 1) {
            return;
        }
        try {
            Thread.sleep(intervalMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

}
