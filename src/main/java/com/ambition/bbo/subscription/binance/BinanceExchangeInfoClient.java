package com.ambition.bbo.subscription.binance;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.subscription.binance.dto.ExchangeInfoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class BinanceExchangeInfoClient {

    private static final Logger log = LoggerFactory.getLogger(BinanceExchangeInfoClient.class);

    private final RestClient restClient;
    private final AtomicReference<Set<String>> lastSuccessSnapshot = new AtomicReference<>(Set.of());

    public BinanceExchangeInfoClient(BboProperties properties) {
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBinance().getRestBaseUrl())
                .build();
    }

    public Set<String> fetchTradingSpotSymbols() {
        try {
            ExchangeInfoResponse response = restClient.get()
                    .uri("/api/v3/exchangeInfo")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(ExchangeInfoResponse.class);

            if (response == null || response.symbols() == null) {
                return lastSuccessSnapshot.get();
            }

            Set<String> symbols = new LinkedHashSet<>();
            for (ExchangeInfoResponse.ExchangeSymbol symbol : response.symbols()) {
                if (symbol == null) {
                    continue;
                }

                if (!"TRADING".equalsIgnoreCase(symbol.status())) {
                    continue;
                }

                if (symbol.isSpotTradingAllowed() == null || !symbol.isSpotTradingAllowed()) {
                    continue;
                }

                if (symbol.symbol() == null || symbol.symbol().isBlank()) {
                    continue;
                }

                symbols.add(symbol.symbol().trim().toUpperCase(Locale.ROOT));
            }

            Set<String> immutable = Collections.unmodifiableSet(symbols);
            lastSuccessSnapshot.set(immutable);
            return immutable;
        } catch (Exception ex) {
            Set<String> fallback = lastSuccessSnapshot.get();
            log.warn("fetch exchangeInfo failed, fallbackSize={}, reason={}", fallback.size(), ex.getMessage());
            return fallback;
        }
    }
}
