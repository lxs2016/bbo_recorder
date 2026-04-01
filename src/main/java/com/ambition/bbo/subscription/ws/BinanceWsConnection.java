package com.ambition.bbo.subscription.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public class BinanceWsConnection {

    private static final Logger log = LoggerFactory.getLogger(BinanceWsConnection.class);

    private final String wsBaseUrl;
    private final int connectTimeoutMs;
    private final ObjectMapper objectMapper;
    private final Consumer<String> messageConsumer;
    private final AtomicLong commandId = new AtomicLong(1);

    private volatile WebSocket webSocket;

    public BinanceWsConnection(String wsBaseUrl, int connectTimeoutMs, ObjectMapper objectMapper, Consumer<String> messageConsumer) {
        this.wsBaseUrl = wsBaseUrl;
        this.connectTimeoutMs = connectTimeoutMs;
        this.objectMapper = objectMapper;
        this.messageConsumer = messageConsumer;
    }

    public synchronized boolean connect() {
        if (isOpen()) {
            return true;
        }
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                    .build();
            CompletableFuture<WebSocket> future = client.newWebSocketBuilder()
                    .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                    .buildAsync(URI.create(normalizeWsUrl(wsBaseUrl)), new SimpleListener(messageConsumer));
            this.webSocket = future.get(connectTimeoutMs, TimeUnit.MILLISECONDS);
            return true;
        } catch (Exception ex) {
            log.warn("ws connect failed: {}", ex.getMessage());
            return false;
        }
    }

    public synchronized boolean subscribeSymbols(List<String> symbols) {
        return sendCommand("SUBSCRIBE", symbols.stream().map(this::toBookTickerStream).toList());
    }

    public synchronized boolean unsubscribeSymbols(List<String> symbols) {
        return sendCommand("UNSUBSCRIBE", symbols.stream().map(this::toBookTickerStream).toList());
    }

    public synchronized boolean listSubscriptions() {
        return sendCommand("LIST_SUBSCRIPTIONS", List.of());
    }

    public synchronized void close() {
        if (webSocket != null) {
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "shutdown");
            webSocket = null;
        }
    }

    public boolean isOpen() {
        return webSocket != null && !webSocket.isInputClosed() && !webSocket.isOutputClosed();
    }

    private boolean sendCommand(String method, List<String> params) {
        if (!isOpen() && !connect()) {
            return false;
        }
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "method", method,
                    "params", params,
                    "id", commandId.getAndIncrement()
            ));
            webSocket.sendText(payload, true).join();
            return true;
        } catch (Exception ex) {
            log.warn("ws command failed method={}, reason={}", method, ex.getMessage());
            return false;
        }
    }

    private String toBookTickerStream(String symbol) {
        return symbol.toLowerCase(Locale.ROOT) + "@bookTicker";
    }

    private String normalizeWsUrl(String baseUrl) {
        String trimmed = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (trimmed.endsWith("/ws") || trimmed.endsWith("/stream")) {
            return trimmed;
        }
        return trimmed + "/ws";
    }

    private static class SimpleListener implements WebSocket.Listener {
        private final Consumer<String> consumer;

        private SimpleListener(Consumer<String> consumer) {
            this.consumer = consumer;
        }

        @Override
        public java.util.concurrent.CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            if (last && consumer != null) {
                consumer.accept(data.toString());
            }
            return WebSocket.Listener.super.onText(webSocket, data, last);
        }
    }
}
