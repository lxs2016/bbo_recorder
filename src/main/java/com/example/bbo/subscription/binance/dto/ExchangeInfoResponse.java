package com.example.bbo.subscription.binance.dto;

import java.util.List;

public record ExchangeInfoResponse(
        List<ExchangeSymbol> symbols
) {
    public record ExchangeSymbol(
            String symbol,
            String status,
            Boolean isSpotTradingAllowed
    ) {
    }
}
