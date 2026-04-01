package com.ambition.bbo.infrastructure.influx;

import com.influxdb.client.InfluxDBClient;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("influx")
public class InfluxHealthIndicator implements HealthIndicator {

    private final InfluxDBClient influxDBClient;

    public InfluxHealthIndicator(InfluxDBClient influxDBClient) {
        this.influxDBClient = influxDBClient;
    }

    @Override
    public Health health() {
        try {
            boolean reachable = influxDBClient.ping();
            if (reachable) {
                return Health.up().withDetail("reachable", true).build();
            }
            return Health.down().withDetail("reachable", false).build();
        } catch (Exception ex) {
            return Health.down(ex).withDetail("reachable", false).build();
        }
    }
}
