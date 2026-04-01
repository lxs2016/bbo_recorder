package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.IngestionOrchestrator;
import com.ambition.bbo.subscription.SubscriptionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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
    private final ObjectMapper objectMapper;
    private final IngestionOrchestrator ingestionOrchestrator;
    private final Map<Integer, BinanceWsConnection> connections = new ConcurrentHashMap<>();
    private final Map<Integer, Set<String>> shardSymbols = new ConcurrentHashMap<>();
    private final Map<String, Integer> symbolShards = new ConcurrentHashMap<>();

    private volatile ReconnectCoordinator reconnectCoordinator;

    public WsConnectionManager(
            BboProperties properties,
            SubscriptionRegistry registry,
            WsShardPlanner shardPlanner,
            ObjectMapper objectMapper,
            IngestionOrchestrator ingestionOrchestrator
    ) {
        this.properties = properties;
        this.registry = registry;
        this.shardPlanner = shardPlanner;
        this.objectMapper = objectMapper;
        this.ingestionOrchestrator = ingestionOrchestrator;
    }

    public void setReconnectCoordinator(ReconnectCoordinator reconnectCoordinator) {
        this.reconnectCoordinator = reconnectCoordinator;
    }

    public synchronized List<String> subscribeSymbols(List<String> symbols) {
        List<String> accepted = new ArrayList<>();
        for (String symbol : symbols) {
            int shardId = symbolShards.computeIfAbsent(symbol, key ->
                    shardPlanner.selectShard(shardSymbols, properties.getSubscription().getMaxStreamsPerConnection()));
            shardSymbols.computeIfAbsent(shardId, ignored -> ConcurrentHashMap.newKeySet());
            BinanceWsConnection connection = connections.computeIfAbsent(shardId, this::newConnection);
            boolean ok = connection.subscribeSymbols(List.of(symbol));
            if (ok) {
                shardSymbols.get(shardId).add(symbol);
                registry.markConnected(symbol, shardId);
                accepted.add(symbol);
                continue;
            }
            registry.markFailed(symbol, "subscribe command failed");
            triggerReconnect(shardId, "subscribe command failed");
        }
        return accepted;
    }

    public synchronized List<String> unsubscribeSymbols(List<String> symbols) {
        List<String> accepted = new ArrayList<>();
        for (String symbol : symbols) {
            Integer shardId = symbolShards.get(symbol);
            if (shardId == null) {
                registry.markUnsubscribed(symbol);
                accepted.add(symbol);
                continue;
            }

            BinanceWsConnection connection = connections.get(shardId);
            boolean ok = connection == null || connection.unsubscribeSymbols(List.of(symbol));
            if (ok) {
                Set<String> symbolsInShard = shardSymbols.get(shardId);
                if (symbolsInShard != null) {
                    symbolsInShard.remove(symbol);
                }
                symbolShards.remove(symbol);
                registry.markUnsubscribed(symbol);
                accepted.add(symbol);
                continue;
            }

            registry.markFailed(symbol, "unsubscribe command failed");
            triggerReconnect(shardId, "unsubscribe command failed");
        }
        return accepted;
    }

    public synchronized void reconnectShard(int shardId) {
        Set<String> symbols = shardSymbols.getOrDefault(shardId, Set.of());
        BinanceWsConnection old = connections.remove(shardId);
        if (old != null) {
            old.close();
        }

        BinanceWsConnection fresh = newConnection(shardId);
        connections.put(shardId, fresh);
        if (symbols.isEmpty()) {
            return;
        }

        boolean ok = fresh.subscribeSymbols(List.copyOf(symbols));
        if (!ok) {
            for (String symbol : symbols) {
                registry.markFailed(symbol, "reconnect replay failed");
            }
            triggerReconnect(shardId, "reconnect replay failed");
            return;
        }

        for (String symbol : symbols) {
            registry.markConnected(symbol, shardId);
        }
    }

    public synchronized boolean listRemoteSubscriptions(int shardId) {
        BinanceWsConnection connection = connections.get(shardId);
        return connection != null && connection.listSubscriptions();
    }

    public Map<Integer, Set<String>> shardSymbolsSnapshot() {
        return Map.copyOf(shardSymbols);
    }

    private BinanceWsConnection newConnection(int shardId) {
        BinanceWsConnection connection = new BinanceWsConnection(
                properties.getBinance().getWsBaseUrl(),
                properties.getSubscription().getWsConnectTimeoutMs(),
                objectMapper,
                ingestionOrchestrator::onRawMessage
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
            coordinator.onShardFailure(shardId, reason);
        }
    }
}
