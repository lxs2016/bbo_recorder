package com.ambition.bbo.query;

import com.ambition.bbo.config.BboProperties;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class QueryParamValidator {

    private final BboProperties.Query queryConfig;

    public QueryParamValidator(BboProperties properties) {
        this.queryConfig = properties.getQuery();
    }

    public ValidatedQueryParams validate(String symbol, long timestamp, Integer windowMs, Integer limit) {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("symbol is required");
        }
        String normalizedSymbol = symbol.trim().toUpperCase(Locale.ROOT);
        if (!normalizedSymbol.matches("^[A-Z0-9]{4,20}$")) {
            throw new IllegalArgumentException("symbol format is invalid");
        }

        if (timestamp <= 0) {
            throw new IllegalArgumentException("timestamp must be positive");
        }

        int resolvedWindow = windowMs == null ? queryConfig.getDefaultWindowMs() : windowMs;
        if (resolvedWindow < queryConfig.getMinWindowMs() || resolvedWindow > queryConfig.getMaxWindowMs()) {
            throw new IllegalArgumentException("window_ms out of allowed range");
        }

        int resolvedLimit = limit == null ? queryConfig.getDefaultLimit() : limit;
        if (resolvedLimit < 1 || resolvedLimit > queryConfig.getMaxLimit()) {
            throw new IllegalArgumentException("limit out of allowed range");
        }

        return new ValidatedQueryParams(normalizedSymbol, timestamp, resolvedWindow, resolvedLimit);
    }

    public record ValidatedQueryParams(String symbol, long timestamp, int windowMs, int limit) {
    }
}
