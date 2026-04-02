package com.ambition.bbo.ingestion.store;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.ingestion.model.BboTick;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import org.springframework.stereotype.Component;

@Component
public class InfluxPointMapper {

    private final String measurement;

    public InfluxPointMapper(BboProperties properties) {
        this.measurement = properties.getInflux().getMeasurement();
    }

    /**
     * Influx merges points that share measurement + tag set + timestamp. Millisecond {@code receivedTimeMs}
     * alone collapses many bookTicker updates per symbol/ms; spread into sub-millisecond nanoseconds using
     * {@code updateId} (unique per symbol stream) so each tick is a distinct point.
     */
    static long epochNanos(BboTick tick) {
        long ms = tick.receivedTimeMs();
        long subMsNs = Math.floorMod(tick.updateId(), 1_000_000L);
        return ms * 1_000_000L + subMsNs;
    }

    public Point map(BboTick tick) {
        return Point.measurement(measurement)
                .addTag("symbol", tick.symbol())
                .addField("bid_price", tick.bidPrice())
                .addField("bid_qty", tick.bidQty())
                .addField("ask_price", tick.askPrice())
                .addField("ask_qty", tick.askQty())
                .addField("update_id", tick.updateId())
                .addField("received_time", tick.receivedTimeMs())
                .time(epochNanos(tick), WritePrecision.NS);
    }
}
