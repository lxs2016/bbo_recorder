package com.ambition.bbo.query;

import com.ambition.bbo.config.BboProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class QueryRateLimitFilter extends OncePerRequestFilter {

    private final int requestsPerSecond;
    private final Counter rateLimitedCount;
    private final AtomicLong secondWindow = new AtomicLong(0);
    private final AtomicInteger secondCount = new AtomicInteger(0);

    public QueryRateLimitFilter(BboProperties properties, MeterRegistry meterRegistry) {
        this.requestsPerSecond = properties.getQuery().getRateLimitPerSecond();
        this.rateLimitedCount = meterRegistry.counter("bbo.query.rate_limited.count");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!"/api/v1/bbo/query".equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        long currentSecond = System.currentTimeMillis() / 1000L;
        long previous = secondWindow.getAndSet(currentSecond);
        if (previous != currentSecond) {
            secondCount.set(0);
        }
        int count = secondCount.incrementAndGet();
        if (count > requestsPerSecond) {
            rateLimitedCount.increment();
            response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(), "query rate limit exceeded");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
