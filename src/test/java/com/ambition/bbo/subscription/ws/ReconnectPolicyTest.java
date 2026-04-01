package com.ambition.bbo.subscription.ws;

import com.ambition.bbo.config.BboProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconnectPolicyTest {

    @Test
    void shouldGrowDelayWithAttemptsAndCapAtMax() {
        BboProperties properties = new BboProperties();
        properties.getSubscription().setWsReconnectBaseDelayMs(100);
        properties.getSubscription().setWsReconnectMaxDelayMs(1000);

        ReconnectPolicy policy = new ReconnectPolicy(properties);
        long d1 = policy.nextDelayMs(1);
        long d5 = policy.nextDelayMs(5);

        assertTrue(d1 >= 100);
        assertTrue(d5 >= d1);
        assertTrue(d5 <= 1200);
    }
}
