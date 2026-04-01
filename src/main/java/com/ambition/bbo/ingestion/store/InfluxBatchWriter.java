package com.ambition.bbo.ingestion.store;

import com.ambition.bbo.ingestion.model.BboTick;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.WriteApiBlocking;
import com.influxdb.client.write.Point;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
public class InfluxBatchWriter {

    private static final Logger log = LoggerFactory.getLogger(InfluxBatchWriter.class);

    private final WriteApiBlocking writeApi;
    private final InfluxPointMapper pointMapper;
    private final Timer writeLatency;
    private final Counter writeFailCount;

    public InfluxBatchWriter(
            InfluxDBClient influxDBClient,
            InfluxPointMapper pointMapper,
            MeterRegistry meterRegistry
    ) {
        this.writeApi = influxDBClient.getWriteApiBlocking();
        this.pointMapper = pointMapper;
        this.writeLatency = meterRegistry.timer("bbo.ingestion.write.latency");
        this.writeFailCount = meterRegistry.counter("bbo.ingestion.write.fail.count");
    }

    public boolean writeBatch(List<BboTick> ticks) {
        if (ticks == null || ticks.isEmpty()) {
            return true;
        }
        long start = System.nanoTime();
        try {
            List<Point> points = ticks.stream().map(pointMapper::map).toList();
            writeApi.writePoints(points);
            log.info("influx batch write success: batchSize={}", ticks.size());
            return true;
        } catch (Exception first) {
            try {
                Thread.sleep(50L);
                List<Point> points = ticks.stream().map(pointMapper::map).toList();
                writeApi.writePoints(points);
                log.info("influx batch write success after retry: batchSize={}", ticks.size());
                return true;
            } catch (Exception second) {
                writeFailCount.increment();
                log.warn("influx batch write failed: size={}, reason={}", ticks.size(), second.getMessage());
                return false;
            }
        } finally {
            long costNs = System.nanoTime() - start;
            writeLatency.record(Duration.ofNanos(costNs));
            log.info("influx batch write completed: batchSize={}, costMs={}", ticks.size(), costNs / 1_000_000.0d);
        }
    }
}
