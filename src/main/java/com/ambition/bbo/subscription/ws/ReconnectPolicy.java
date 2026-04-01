package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class ReconnectPolicy {

    private final BboProperties properties;

    public ReconnectPolicy(BboProperties properties) {
        this.properties = properties;
    }

    public long nextDelayMs(int attempt) {
        int base = properties.getSubscription().getWsReconnectBaseDelayMs();
        int max = properties.getSubscription().getWsReconnectMaxDelayMs();
        long exp = (long) base * (1L << Math.min(attempt, 20));
        long capped = Math.min(exp, max);
        long jitter = ThreadLocalRandom.current().nextLong(0, Math.max(1, capped / 5));
        return capped + jitter;
    }

    public int maxRetriesPerMinute() {
        return properties.getSubscription().getWsMaxRetriesPerMinute();
    }
}
