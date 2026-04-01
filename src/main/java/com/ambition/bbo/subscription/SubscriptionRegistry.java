package com.ambition.bbo.subscription;

import com.ambition.bbo.subscription.model.SubscriptionRecord;
import com.ambition.bbo.subscription.model.SubscriptionState;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class SubscriptionRegistry {

    private final ConcurrentHashMap<String, SubscriptionRecord> records = new ConcurrentHashMap<>();

    public synchronized boolean markDesiredSubscribe(String symbol) {
        SubscriptionRecord current = records.get(symbol);
        if (current != null && current.desired()) {
            return false;
        }
        SubscriptionState nextState = current == null
                ? SubscriptionState.PENDING_SUBSCRIBE
                : (current.state() == SubscriptionState.CONNECTED ? SubscriptionState.CONNECTED : SubscriptionState.PENDING_SUBSCRIBE);
        records.put(symbol, new SubscriptionRecord(
                symbol,
                nextState,
                current == null ? null : current.shardId(),
                true,
                null,
                Instant.now()
        ));
        return true;
    }

    public synchronized boolean markDesiredUnsubscribe(String symbol) {
        SubscriptionRecord current = records.get(symbol);
        if (current == null) {
            return false;
        }
        if (!current.desired()) {
            return false;
        }
        records.put(symbol, new SubscriptionRecord(
                symbol,
                SubscriptionState.PENDING_UNSUBSCRIBE,
                current.shardId(),
                false,
                null,
                Instant.now()
        ));
        return true;
    }

    public void markConnected(String symbol, int shardId) {
        update(symbol, SubscriptionState.CONNECTED, shardId, true, null);
    }

    public void markDisconnected(String symbol, String lastError) {
        SubscriptionRecord current = records.get(symbol);
        if (current == null) {
            return;
        }
        update(symbol, SubscriptionState.DISCONNECTED, current.shardId(), current.desired(), lastError);
    }

    public void markFailed(String symbol, String lastError) {
        SubscriptionRecord current = records.get(symbol);
        if (current == null) {
            return;
        }
        update(symbol, SubscriptionState.FAILED, current.shardId(), current.desired(), lastError);
    }

    public void markUnsubscribed(String symbol) {
        SubscriptionRecord current = records.get(symbol);
        if (current == null) {
            return;
        }
        records.put(symbol, new SubscriptionRecord(
                symbol,
                SubscriptionState.DISCONNECTED,
                null,
                false,
                null,
                Instant.now()
        ));
    }

    public List<SubscriptionView> listViews() {
        return records.values().stream()
                .sorted(Comparator.comparing(SubscriptionRecord::symbol))
                .map(SubscriptionRecord::toView)
                .toList();
    }

    public Set<String> desiredSymbols() {
        return records.values().stream()
                .filter(SubscriptionRecord::desired)
                .map(SubscriptionRecord::symbol)
                .collect(Collectors.toSet());
    }

    public List<String> symbolsByShard(int shardId) {
        return records.values().stream()
                .filter(r -> r.shardId() != null && r.shardId() == shardId && r.desired())
                .map(SubscriptionRecord::symbol)
                .toList();
    }

    public int totalCount() {
        return records.size();
    }

    public boolean contains(String symbol) {
        return records.containsKey(symbol);
    }

    public boolean isDesired(String symbol) {
        SubscriptionRecord record = records.get(symbol);
        return record != null && record.desired();
    }

    public long countByState(SubscriptionState state) {
        return records.values().stream().filter(r -> r.state() == state).count();
    }

    public synchronized List<String> syncDesiredSymbols(Set<String> latestDesiredSymbols) {
        List<String> toUnsubscribe = new ArrayList<>();
        for (String existing : desiredSymbols()) {
            if (!latestDesiredSymbols.contains(existing)) {
                markDesiredUnsubscribe(existing);
                toUnsubscribe.add(existing);
            }
        }
        return toUnsubscribe;
    }

    private void update(String symbol, SubscriptionState state, Integer shardId, boolean desired, String lastError) {
        records.computeIfPresent(symbol, (k, existing) -> new SubscriptionRecord(
                symbol,
                state,
                shardId,
                desired,
                lastError,
                Instant.now()
        ));
    }
}
