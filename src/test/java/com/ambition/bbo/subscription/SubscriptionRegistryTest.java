package com.ambition.bbo.subscription;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubscriptionRegistryTest {

    @Test
    void shouldHandleSubscribeAndUnsubscribeIdempotently() {
        SubscriptionRegistry registry = new SubscriptionRegistry();
        assertTrue(registry.markDesiredSubscribe("BTCUSDT"));
        assertFalse(registry.markDesiredSubscribe("BTCUSDT"));

        registry.markConnected("BTCUSDT", 1);
        assertTrue(registry.markDesiredUnsubscribe("BTCUSDT"));
        assertFalse(registry.markDesiredUnsubscribe("BTCUSDT"));
        registry.markUnsubscribed("BTCUSDT");
        assertFalse(registry.isDesired("BTCUSDT"));
    }

    @Test
    void shouldSyncDesiredSymbols() {
        SubscriptionRegistry registry = new SubscriptionRegistry();
        registry.markDesiredSubscribe("BTCUSDT");
        registry.markDesiredSubscribe("ETHUSDT");

        var toUnsub = registry.syncDesiredSymbols(Set.of("BTCUSDT"));
        assertEquals(1, toUnsub.size());
        assertTrue(toUnsub.contains("ETHUSDT"));
    }
}
