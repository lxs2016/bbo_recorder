package com.ambition.bbo.query.model;

public record BboQueryRow(
        String symbol,
        double bidPrice,
        double bidQty,
        double askPrice,
        double askQty,
        long updateId,
        long receivedTime
) {
}
