package com.ambition.bbo.subscription;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.subscription.binance.BinanceExchangeInfoClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ExchangeInfoSyncJob {

    private static final Logger log = LoggerFactory.getLogger(ExchangeInfoSyncJob.class);

    private final BboProperties properties;
    private final BinanceExchangeInfoClient exchangeInfoClient;
    private final SubscriptionService subscriptionService;

    public ExchangeInfoSyncJob(
            BboProperties properties,
            BinanceExchangeInfoClient exchangeInfoClient,
            SubscriptionService subscriptionService
    ) {
        this.properties = properties;
        this.exchangeInfoClient = exchangeInfoClient;
        this.subscriptionService = subscriptionService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartupSync() {
        syncIfEnabled();
    }

    @Scheduled(fixedDelayString = "${bbo.subscription.discover-interval-minutes:30}", timeUnit = java.util.concurrent.TimeUnit.MINUTES)
    public void periodicSync() {
        syncIfEnabled();
    }

    private void syncIfEnabled() {
        if (!properties.getSubscription().isAutoDiscoverEnabled()) {
            return;
        }
        Set<String> tradingSymbols = exchangeInfoClient.fetchTradingSpotSymbols();
        subscriptionService.syncDesiredSymbols(tradingSymbols);
        log.info("exchangeInfo sync done, symbolCount={}", tradingSymbols.size());
    }
}
