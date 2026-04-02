package com.ambition.bbo.subscription.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public class BinanceWsConnection {

    private static final Logger log = LoggerFactory.getLogger(BinanceWsConnection.class);

    private final String wsBaseUrl;
    private final int connectTimeoutMs;
    private final int shardId;
    private final ObjectMapper objectMapper;
    private final Consumer<String> messageConsumer;
    private final Consumer<String> disconnectConsumer;
    /** When non-null, outbound TCP bind address for this connection (multi-EIP / policy routing). */
    private final InetAddress localBindAddress;
    private final AtomicLong commandId = new AtomicLong(1);

    private volatile WebSocket webSocket;

    public BinanceWsConnection(
            String wsBaseUrl,
            int connectTimeoutMs,
            int shardId,
            ObjectMapper objectMapper,
            Consumer<String> messageConsumer,
            Consumer<String> disconnectConsumer,
            InetAddress localBindAddress
    ) {
        this.wsBaseUrl = wsBaseUrl;
        this.connectTimeoutMs = connectTimeoutMs;
        this.shardId = shardId;
        this.objectMapper = objectMapper;
        this.messageConsumer = messageConsumer;
        this.disconnectConsumer = disconnectConsumer;
        this.localBindAddress = localBindAddress;
    }

    public synchronized boolean connect() {
        if (isOpen()) {
            return true;
        }
        try {
            String normalizedUrl = normalizeWsUrl(wsBaseUrl);
            HttpClient client = newHttpClient(connectTimeoutMs, localBindAddress);
            AtomicBoolean disconnectSignaled = new AtomicBoolean(false);
            CompletableFuture<WebSocket> future = client.newWebSocketBuilder()
                    .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                    .buildAsync(URI.create(normalizedUrl),
                            new SimpleListener(shardId, normalizedUrl, messageConsumer, disconnectConsumer, disconnectSignaled));
            this.webSocket = future.get(connectTimeoutMs, TimeUnit.MILLISECONDS);
            log.info("ws connected: shardId={}, url={}, localBind={}",
                    shardId, normalizedUrl, localBindAddress != null ? localBindAddress.getHostAddress() : "default");
            return true;
        } catch (Exception ex) {
            log.warn("ws connect failed: shardId={}, reason={}", shardId, ex.getMessage());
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
            log.info("ws close requested: shardId={}", shardId);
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
            long id = commandId.getAndIncrement();
            String payload = objectMapper.writeValueAsString(Map.of(
                    "method", method,
                    "params", params,
                    "id", id
            ));
            webSocket.sendText(payload, true).join();
            log.info("ws command sent: shardId={}, method={}, paramsCount={}, id={}",
                    shardId, method, params.size(), id);
            return true;
        } catch (Exception ex) {
            log.warn("ws command failed: shardId={}, method={}, reason={}", shardId, method, ex.getMessage());
            return false;
        }
    }

    private String toBookTickerStream(String symbol) {
        return symbol.toLowerCase(Locale.ROOT) + "@bookTicker";
    }

    static HttpClient newHttpClient(int connectTimeoutMs, InetAddress localBindAddress) {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs));
        if (localBindAddress != null) {
            builder = builder.localAddress(localBindAddress);
        }
        return builder.build();
    }

    private String normalizeWsUrl(String baseUrl) {
        String trimmed = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (trimmed.endsWith("/ws") || trimmed.endsWith("/stream")) {
            return trimmed;
        }
        return trimmed + "/ws";
    }

    private static class SimpleListener implements WebSocket.Listener {
        private final int shardId;
        private final String wsUrl;
        private final Consumer<String> consumer;
        private final Consumer<String> disconnectConsumer;
        private final AtomicBoolean disconnectSignaled;
        private final StringBuilder textBuffer = new StringBuilder(512);

        private SimpleListener(
                int shardId,
                String wsUrl,
                Consumer<String> consumer,
                Consumer<String> disconnectConsumer,
                AtomicBoolean disconnectSignaled
        ) {
            this.shardId = shardId;
            this.wsUrl = wsUrl;
            this.consumer = consumer;
            this.disconnectConsumer = disconnectConsumer;
            this.disconnectSignaled = disconnectSignaled;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            log.info("ws open: shardId={}, url={}", shardId, wsUrl);
            WebSocket.Listener.super.onOpen(webSocket);
        }

        @Override
        public java.util.concurrent.CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            if (consumer == null) {
                return WebSocket.Listener.super.onText(webSocket, data, last);
            }
            textBuffer.append(data);
            if (last) {
                String fullMessage = textBuffer.toString();
                textBuffer.setLength(0);
                consumer.accept(fullMessage);
            }
            return WebSocket.Listener.super.onText(webSocket, data, last);
        }

        @Override
        public java.util.concurrent.CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            log.warn("ws closed: shardId={}, statusCode={}, reason={}", shardId, statusCode, reason);
            notifyDisconnected("ws closed: statusCode=" + statusCode + ", reason=" + reason);
            return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            log.warn("ws error: shardId={}, reason={}", shardId, error.getMessage());
            notifyDisconnected("ws error: " + error.getMessage());
            WebSocket.Listener.super.onError(webSocket, error);
        }

        private void notifyDisconnected(String reason) {
            if (disconnectConsumer != null && disconnectSignaled.compareAndSet(false, true)) {
                disconnectConsumer.accept(reason);
            }
        }
    }
}
