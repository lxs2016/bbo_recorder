package com.example.bbo.ingestion.store;

import com.example.bbo.config.BboProperties;
import com.example.bbo.ingestion.model.BboTick;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import org.springframework.stereotype.Component;

@Component
public class InfluxPointMapper {

    private final String measurement;

    public InfluxPointMapper(BboProperties properties) {
        this.measurement = properties.getInflux().getMeasurement();
    }

    public Point map(BboTick tick) {
        return Point.measurement(measurement)
                .addTag("symbol", tick.symbol())
                .addField("bid_price", tick.bidPrice())
                .addField("bid_qty", tick.bidQty())
                .addField("ask_price", tick.askPrice())
                .addField("ask_qty", tick.askQty())
                .addField("update_id", tick.updateId())
                .addField("binance_time", tick.binanceTimeMs())
                .addField("received_time", tick.receivedTimeNs())
                .time(tick.receivedTimeNs(), WritePrecision.NS);
    }
}
