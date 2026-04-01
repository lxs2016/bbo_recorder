package com.ambition.bbo.query;

import com.ambition.bbo.api.dto.BboQueryRecord;
import com.ambition.bbo.api.dto.BboQueryResponse;
import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.query.model.BboQueryRow;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class QueryService {

    private static final Logger log = LoggerFactory.getLogger(QueryService.class);

    private final QueryParamValidator validator;
    private final InfluxQueryRepository repository;
    private final QueryCache queryCache;
    private final int timeoutMs;
    private final Counter requestCount;
    private final Counter timeoutCount;
    private final Counter errorCount;
    private final Timer latency;
    private final DistributionSummary resultSize;
    private final ExecutorService queryExecutor;

    public QueryService(
            BboProperties properties,
            QueryParamValidator validator,
            InfluxQueryRepository repository,
            QueryCache queryCache,
            MeterRegistry meterRegistry
    ) {
        this.validator = validator;
        this.repository = repository;
        this.queryCache = queryCache;
        this.timeoutMs = properties.getQuery().getTimeoutMs();
        this.requestCount = meterRegistry.counter("bbo.query.request.count");
        this.timeoutCount = meterRegistry.counter("bbo.query.timeout.count");
        this.errorCount = meterRegistry.counter("bbo.query.error.count");
        this.latency = meterRegistry.timer("bbo.query.latency");
        this.resultSize = DistributionSummary.builder("bbo.query.result.size").register(meterRegistry);
        this.queryExecutor = Executors.newFixedThreadPool(properties.getQuery().getAsyncThreads());
    }

    public BboQueryResponse query(String symbol, long timestamp, Integer windowMs, Integer limit) {
        requestCount.increment();
        long start = System.nanoTime();
        try {
            QueryParamValidator.ValidatedQueryParams params = validator.validate(symbol, timestamp, windowMs, limit);
            String cacheKey = params.symbol() + ":" + params.timestamp() + ":" + params.windowMs() + ":" + params.limit();
            BboQueryResponse cached = queryCache.get(cacheKey);
            if (cached != null) {
                return cached;
            }

            long halfWindow = params.windowMs() / 2L;
            long startMs = params.timestamp() - halfWindow;
            long stopMs = params.timestamp() + halfWindow;

            CompletableFuture<List<BboQueryRow>> future = CompletableFuture.supplyAsync(
                    () -> repository.queryRange(params.symbol(), startMs, stopMs, params.limit()),
                    queryExecutor
            );

            List<BboQueryRow> rows = future.orTimeout(timeoutMs, TimeUnit.MILLISECONDS).join();
            List<BboQueryRecord> records = rows.stream().map(this::toRecord).toList();
            BboQueryResponse response = new BboQueryResponse(
                    params.symbol(),
                    params.timestamp(),
                    records,
                    records.size(),
                    params.windowMs()
            );
            resultSize.record(records.size());
            queryCache.put(cacheKey, response);
            log.info("query served: symbol={}, timestamp={}, windowMs={}, limit={}, count={}",
                    params.symbol(), params.timestamp(), params.windowMs(), params.limit(), records.size());
            return response;
        } catch (Exception ex) {
            if (ex.getCause() instanceof java.util.concurrent.TimeoutException || ex instanceof java.util.concurrent.TimeoutException) {
                timeoutCount.increment();
                log.warn("query timeout: symbol={}, timestamp={}, windowMs={}, limit={}",
                        symbol, timestamp, windowMs, limit);
                throw new QueryTimeoutException("query timed out", ex);
            }
            errorCount.increment();
            if (ex instanceof IllegalArgumentException) {
                throw (IllegalArgumentException) ex;
            }
            log.warn("query failed: symbol={}, timestamp={}, windowMs={}, limit={}, reason={}",
                    symbol, timestamp, windowMs, limit, ex.getMessage());
            throw new IllegalStateException("query failed", ex);
        } finally {
            latency.record(Duration.ofNanos(System.nanoTime() - start));
        }
    }

    private BboQueryRecord toRecord(BboQueryRow row) {
        return new BboQueryRecord(
                row.receivedTime(),
                row.bidPrice(),
                row.bidQty(),
                row.askPrice(),
                row.askQty(),
                row.updateId()
        );
    }

    @PreDestroy
    void shutdown() {
        queryExecutor.shutdownNow();
    }
}
