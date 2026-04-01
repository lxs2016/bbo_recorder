package com.example.bbo.ingestion.model;

public record BboTick(
        String symbol,
        double bidPrice,
        double bidQty,
        double askPrice,
        double askQty,
        long updateId,
        long binanceTimeMs,
        long receivedTimeNs
) {
}
