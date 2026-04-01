package com.ambition.bbo.subscription.model;

import com.ambition.bbo.subscription.SubscriptionView;

import java.time.Instant;

public record SubscriptionRecord(
        String symbol,
        SubscriptionState state,
        Integer shardId,
        boolean desired,
        String lastError,
        Instant updatedAt
) {
    public SubscriptionView toView() {
        return new SubscriptionView(
                symbol,
                state.name(),
                shardId,
                desired,
                lastError,
                updatedAt.toEpochMilli()
        );
    }
}
