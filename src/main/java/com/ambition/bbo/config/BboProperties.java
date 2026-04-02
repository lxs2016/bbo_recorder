package com.ambition.bbo.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "bbo")
public class BboProperties {

    private Binance binance = new Binance();
    private Influx influx = new Influx();
    private Ingestion ingestion = new Ingestion();
    private Security security = new Security();
    private Subscription subscription = new Subscription();
    private Query query = new Query();

    public Binance getBinance() {
        return binance;
    }

    public void setBinance(Binance binance) {
        this.binance = binance;
    }

    public Influx getInflux() {
        return influx;
    }

    public void setInflux(Influx influx) {
        this.influx = influx;
    }

    public Ingestion getIngestion() {
        return ingestion;
    }

    public void setIngestion(Ingestion ingestion) {
        this.ingestion = ingestion;
    }

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public void setSubscription(Subscription subscription) {
        this.subscription = subscription;
    }

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    public static class Binance {
        @NotBlank
        private String restBaseUrl = "https://api.binance.com";
        @NotBlank
        private String wsBaseUrl = "wss://stream.binance.com:9443";

        public String getRestBaseUrl() {
            return restBaseUrl;
        }

        public void setRestBaseUrl(String restBaseUrl) {
            this.restBaseUrl = restBaseUrl;
        }

        public String getWsBaseUrl() {
            return wsBaseUrl;
        }

        public void setWsBaseUrl(String wsBaseUrl) {
            this.wsBaseUrl = wsBaseUrl;
        }
    }

    public static class Influx {
        @NotBlank
        private String url = "http://localhost:8086";
        @NotBlank
        private String token = "dev-token";
        @NotBlank
        private String org = "dev-org";
        @NotBlank
        private String bucket = "bbo";
        @Min(1)
        @Max(24)
        private int retentionHours = 6;
        private boolean failFast = false;
        @NotBlank
        private String measurement = "bbo_ticks";
        private boolean gzipEnabled = true;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getOrg() {
            return org;
        }

        public void setOrg(String org) {
            this.org = org;
        }

        public String getBucket() {
            return bucket;
        }

        public void setBucket(String bucket) {
            this.bucket = bucket;
        }

        public int getRetentionHours() {
            return retentionHours;
        }

        public void setRetentionHours(int retentionHours) {
            this.retentionHours = retentionHours;
        }

        public boolean isFailFast() {
            return failFast;
        }

        public void setFailFast(boolean failFast) {
            this.failFast = failFast;
        }

        public String getMeasurement() {
            return measurement;
        }

        public void setMeasurement(String measurement) {
            this.measurement = measurement;
        }

        public boolean isGzipEnabled() {
            return gzipEnabled;
        }

        public void setGzipEnabled(boolean gzipEnabled) {
            this.gzipEnabled = gzipEnabled;
        }
    }

    public static class Ingestion {
        @Min(10)
        @Max(10_000)
        private int batchSize = 200;
        @Min(5)
        @Max(5_000)
        private int flushIntervalMs = 20;
        @Min(100)
        @Max(1_000_000)
        private int queueCapacity = 20_000;
        @Min(1_000)
        @Max(3_600_000)
        private int dedupTtlMs = 60_000;
        private boolean dropOnOverload = true;
        @Min(50)
        @Max(60_000)
        private int writeTimeoutMs = 2_000;

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public int getFlushIntervalMs() {
            return flushIntervalMs;
        }

        public void setFlushIntervalMs(int flushIntervalMs) {
            this.flushIntervalMs = flushIntervalMs;
        }

        public int getQueueCapacity() {
            return queueCapacity;
        }

        public void setQueueCapacity(int queueCapacity) {
            this.queueCapacity = queueCapacity;
        }

        public int getDedupTtlMs() {
            return dedupTtlMs;
        }

        public void setDedupTtlMs(int dedupTtlMs) {
            this.dedupTtlMs = dedupTtlMs;
        }

        public boolean isDropOnOverload() {
            return dropOnOverload;
        }

        public void setDropOnOverload(boolean dropOnOverload) {
            this.dropOnOverload = dropOnOverload;
        }

        public int getWriteTimeoutMs() {
            return writeTimeoutMs;
        }

        public void setWriteTimeoutMs(int writeTimeoutMs) {
            this.writeTimeoutMs = writeTimeoutMs;
        }
    }

    public static class Security {
        private boolean enabled = false;
        @NotBlank
        private String apiKeyHeader = "X-API-Key";
        private String apiKey = "";
        private List<String> allowedIps = new ArrayList<>();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getApiKeyHeader() {
            return apiKeyHeader;
        }

        public void setApiKeyHeader(String apiKeyHeader) {
            this.apiKeyHeader = apiKeyHeader;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public List<String> getAllowedIps() {
            return allowedIps;
        }

        public void setAllowedIps(List<String> allowedIps) {
            this.allowedIps = allowedIps;
        }
    }

    public static class Subscription {
        private boolean autoDiscoverEnabled = true;
        @Min(1)
        @Max(240)
        private int discoverIntervalMinutes = 30;
        @Min(1)
        @Max(1024)
        private int maxStreamsPerConnection = 512;
        @Min(100)
        @Max(60_000)
        private int wsConnectTimeoutMs = 5_000;
        @Min(100)
        @Max(30_000)
        private int wsReconnectBaseDelayMs = 500;
        @Min(200)
        @Max(120_000)
        private int wsReconnectMaxDelayMs = 10_000;
        @Min(1)
        @Max(60)
        private int wsMaxRetriesPerMinute = 5;
        @Min(1)
        @Max(512)
        private int wsCommandBatchSize = 100;
        @Min(0)
        @Max(5_000)
        private int wsCommandIntervalMs = 200;
        /**
         * Optional host-local IPs for outbound Binance WebSocket bind (multi-EIP / policy routing).
         * When non-empty, shard {@code k} uses {@code addresses[floorMod(k, n)]}.
         */
        private List<String> wsLocalBindAddresses = new ArrayList<>();

        public boolean isAutoDiscoverEnabled() {
            return autoDiscoverEnabled;
        }

        public void setAutoDiscoverEnabled(boolean autoDiscoverEnabled) {
            this.autoDiscoverEnabled = autoDiscoverEnabled;
        }

        public int getDiscoverIntervalMinutes() {
            return discoverIntervalMinutes;
        }

        public void setDiscoverIntervalMinutes(int discoverIntervalMinutes) {
            this.discoverIntervalMinutes = discoverIntervalMinutes;
        }

        public int getMaxStreamsPerConnection() {
            return maxStreamsPerConnection;
        }

        public void setMaxStreamsPerConnection(int maxStreamsPerConnection) {
            this.maxStreamsPerConnection = maxStreamsPerConnection;
        }

        public int getWsConnectTimeoutMs() {
            return wsConnectTimeoutMs;
        }

        public void setWsConnectTimeoutMs(int wsConnectTimeoutMs) {
            this.wsConnectTimeoutMs = wsConnectTimeoutMs;
        }

        public int getWsReconnectBaseDelayMs() {
            return wsReconnectBaseDelayMs;
        }

        public void setWsReconnectBaseDelayMs(int wsReconnectBaseDelayMs) {
            this.wsReconnectBaseDelayMs = wsReconnectBaseDelayMs;
        }

        public int getWsReconnectMaxDelayMs() {
            return wsReconnectMaxDelayMs;
        }

        public void setWsReconnectMaxDelayMs(int wsReconnectMaxDelayMs) {
            this.wsReconnectMaxDelayMs = wsReconnectMaxDelayMs;
        }

        public int getWsMaxRetriesPerMinute() {
            return wsMaxRetriesPerMinute;
        }

        public void setWsMaxRetriesPerMinute(int wsMaxRetriesPerMinute) {
            this.wsMaxRetriesPerMinute = wsMaxRetriesPerMinute;
        }

        public int getWsCommandBatchSize() {
            return wsCommandBatchSize;
        }

        public void setWsCommandBatchSize(int wsCommandBatchSize) {
            this.wsCommandBatchSize = wsCommandBatchSize;
        }

        public int getWsCommandIntervalMs() {
            return wsCommandIntervalMs;
        }

        public void setWsCommandIntervalMs(int wsCommandIntervalMs) {
            this.wsCommandIntervalMs = wsCommandIntervalMs;
        }

        public List<String> getWsLocalBindAddresses() {
            return wsLocalBindAddresses;
        }

        public void setWsLocalBindAddresses(List<String> wsLocalBindAddresses) {
            this.wsLocalBindAddresses = wsLocalBindAddresses != null ? wsLocalBindAddresses : new ArrayList<>();
        }
    }

    public static class Query {
        @Min(2)
        @Max(1000)
        private int defaultWindowMs = 20;
        @Min(1)
        @Max(1000)
        private int minWindowMs = 2;
        @Min(2)
        @Max(5000)
        private int maxWindowMs = 200;
        @Min(1)
        @Max(10_000)
        private int defaultLimit = 100;
        @Min(1)
        @Max(100_000)
        private int maxLimit = 1000;
        @Min(1)
        @Max(60_000)
        private int timeoutMs = 20;
        private boolean enableCache = false;
        @Min(1)
        @Max(60_000)
        private int cacheTtlMs = 100;
        @Min(1)
        @Max(10_000)
        private int rateLimitPerSecond = 1000;
        @Min(1)
        @Max(256)
        private int asyncThreads = 8;

        public int getDefaultWindowMs() {
            return defaultWindowMs;
        }

        public void setDefaultWindowMs(int defaultWindowMs) {
            this.defaultWindowMs = defaultWindowMs;
        }

        public int getMinWindowMs() {
            return minWindowMs;
        }

        public void setMinWindowMs(int minWindowMs) {
            this.minWindowMs = minWindowMs;
        }

        public int getMaxWindowMs() {
            return maxWindowMs;
        }

        public void setMaxWindowMs(int maxWindowMs) {
            this.maxWindowMs = maxWindowMs;
        }

        public int getDefaultLimit() {
            return defaultLimit;
        }

        public void setDefaultLimit(int defaultLimit) {
            this.defaultLimit = defaultLimit;
        }

        public int getMaxLimit() {
            return maxLimit;
        }

        public void setMaxLimit(int maxLimit) {
            this.maxLimit = maxLimit;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }

        public boolean isEnableCache() {
            return enableCache;
        }

        public void setEnableCache(boolean enableCache) {
            this.enableCache = enableCache;
        }

        public int getCacheTtlMs() {
            return cacheTtlMs;
        }

        public void setCacheTtlMs(int cacheTtlMs) {
            this.cacheTtlMs = cacheTtlMs;
        }

        public int getRateLimitPerSecond() {
            return rateLimitPerSecond;
        }

        public void setRateLimitPerSecond(int rateLimitPerSecond) {
            this.rateLimitPerSecond = rateLimitPerSecond;
        }

        public int getAsyncThreads() {
            return asyncThreads;
        }

        public void setAsyncThreads(int asyncThreads) {
            this.asyncThreads = asyncThreads;
        }
    }
}
