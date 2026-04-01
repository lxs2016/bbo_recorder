package com.example.bbo.config;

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
    }

    public static class Ingestion {
        @Min(10)
        @Max(10_000)
        private int batchSize = 200;
        @Min(5)
        @Max(5_000)
        private int flushIntervalMs = 20;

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
}
