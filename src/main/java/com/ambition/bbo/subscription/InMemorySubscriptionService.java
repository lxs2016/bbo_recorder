package com.ambition.bbo.subscription;

import com.ambition.bbo.subscription.model.SubscriptionState;
import com.ambition.bbo.subscription.ws.WsConnectionManager;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class InMemorySubscriptionService implements SubscriptionService {

    private static final Pattern SYMBOL_PATTERN = Pattern.compile("^[A-Z0-9]{5,20}$");
    private static final int BULK_LIMIT = 1000;

    private final SubscriptionRegistry registry;
    private final WsConnectionManager wsConnectionManager;
    private final Timer commandTimer;

    public InMemorySubscriptionService(
            SubscriptionRegistry registry,
            WsConnectionManager wsConnectionManager,
            MeterRegistry meterRegistry
    ) {
        this.registry = registry;
        this.wsConnectionManager = wsConnectionManager;
        this.commandTimer = meterRegistry.timer("bbo.subscription.command.latency");

        meterRegistry.gauge("bbo.subscription.total", registry, SubscriptionRegistry::totalCount);
        meterRegistry.gauge("bbo.subscription.connected", registry, value -> value.countByState(SubscriptionState.CONNECTED));
        meterRegistry.gauge("bbo.subscription.pending", registry, value ->
                value.countByState(SubscriptionState.PENDING_SUBSCRIBE) + value.countByState(SubscriptionState.PENDING_UNSUBSCRIBE));
    }

    @Override
    public List<SubscriptionView> listSubscriptions() {
        return registry.listViews();
    }

    @Override
    public List<SubscriptionView> listSubscribed() {
        return registry.listViews().stream()
                .filter(SubscriptionView::desired)
                .toList();
    }

    @Override
    public SubscriptionChangeResult subscribeSymbols(List<String> symbols) {
        List<String> acceptedCandidates = new ArrayList<>();
        List<String> alreadySubscribed = new ArrayList<>();
        List<String> invalidSymbols = new ArrayList<>();

        normalizeAndClassify(symbols, invalidSymbols, acceptedCandidates, alreadySubscribed, true);
        List<String> accepted = withTiming(() -> wsConnectionManager.subscribeSymbols(acceptedCandidates));
        return new SubscriptionChangeResult(accepted, alreadySubscribed, invalidSymbols, List.of());
    }

    @Override
    public SubscriptionChangeResult unsubscribeSymbols(List<String> symbols) {
        List<String> acceptedCandidates = new ArrayList<>();
        List<String> alreadyUnsubscribed = new ArrayList<>();
        List<String> invalidSymbols = new ArrayList<>();
        List<String> notFound = new ArrayList<>();

        if (symbols == null || symbols.isEmpty()) {
            return new SubscriptionChangeResult(List.of(), List.of(), List.of(), List.of());
        }
        if (symbols.size() > BULK_LIMIT) {
            throw new IllegalArgumentException("symbols size exceeds limit: " + BULK_LIMIT);
        }

        for (String raw : symbols) {
            String normalized = normalizeSymbol(raw);
            if (!isValidSymbol(normalized)) {
                invalidSymbols.add(raw);
                continue;
            }
            if (!registry.contains(normalized)) {
                notFound.add(normalized);
                continue;
            }
            boolean changed = registry.markDesiredUnsubscribe(normalized);
            if (!changed) {
                alreadyUnsubscribed.add(normalized);
                continue;
            }
            acceptedCandidates.add(normalized);
        }

        List<String> accepted = withTiming(() -> wsConnectionManager.unsubscribeSymbols(acceptedCandidates));
        return new SubscriptionChangeResult(accepted, alreadyUnsubscribed, invalidSymbols, notFound);
    }

    @Override
    public void syncDesiredSymbols(Set<String> desiredSymbols) {
        List<String> toSubscribe = new ArrayList<>();
        for (String symbol : desiredSymbols) {
            if (registry.markDesiredSubscribe(symbol)) {
                toSubscribe.add(symbol);
            }
        }

        List<String> toUnsubscribe = registry.syncDesiredSymbols(desiredSymbols);
        if (!toSubscribe.isEmpty()) {
            withTiming(() -> wsConnectionManager.subscribeSymbols(toSubscribe));
        }
        if (!toUnsubscribe.isEmpty()) {
            withTiming(() -> wsConnectionManager.unsubscribeSymbols(toUnsubscribe));
        }
    }

    private void normalizeAndClassify(
            List<String> symbols,
            List<String> invalidSymbols,
            List<String> acceptedCandidates,
            List<String> alreadyProcessed,
            boolean desiredSubscribe
    ) {
        if (symbols == null || symbols.isEmpty()) {
            return;
        }
        if (symbols.size() > BULK_LIMIT) {
            throw new IllegalArgumentException("symbols size exceeds limit: " + BULK_LIMIT);
        }
        for (String raw : symbols) {
            String normalized = normalizeSymbol(raw);
            if (!isValidSymbol(normalized)) {
                invalidSymbols.add(raw);
                continue;
            }

            boolean changed = desiredSubscribe
                    ? registry.markDesiredSubscribe(normalized)
                    : registry.markDesiredUnsubscribe(normalized);

            if (!changed) {
                alreadyProcessed.add(normalized);
            } else {
                acceptedCandidates.add(normalized);
            }
        }
    }

    private List<String> withTiming(Work work) {
        long start = System.nanoTime();
        try {
            return work.run();
        } finally {
            commandTimer.record(Duration.ofNanos(System.nanoTime() - start));
        }
    }

    private String normalizeSymbol(String symbol) {
        return symbol == null ? "" : symbol.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isValidSymbol(String symbol) {
        return symbol != null && SYMBOL_PATTERN.matcher(symbol).matches();
    }

    @FunctionalInterface
    private interface Work {
        List<String> run();
    }
}
