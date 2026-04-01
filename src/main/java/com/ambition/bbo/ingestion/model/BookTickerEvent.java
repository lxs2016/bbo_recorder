package com.ambition.bbo.ingestion.model;

public record BookTickerEvent(
        String symbol,
        double bidPrice,
        double bidQty,
        double askPrice,
        double askQty,
        long updateId,
        long binanceEventTimeMs
) {
}
