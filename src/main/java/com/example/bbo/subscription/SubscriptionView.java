package com.example.bbo.subscription;

public record SubscriptionView(
        String symbol,
        String state,
        Integer shardId,
        boolean desired,
        String lastError,
        long updatedAtEpochMs
) {
}
