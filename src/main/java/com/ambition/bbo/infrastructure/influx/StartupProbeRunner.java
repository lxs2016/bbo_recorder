package com.ambition.bbo.infrastructure.influx;

import com.ambition.bbo.config.BboProperties;
import com.influxdb.client.InfluxDBClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupProbeRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupProbeRunner.class);

    private final InfluxDBClient influxDBClient;
    private final BboProperties properties;

    public StartupProbeRunner(InfluxDBClient influxDBClient, BboProperties properties) {
        this.influxDBClient = influxDBClient;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        boolean failFast = properties.getInflux().isFailFast();
        try {
            boolean ok = influxDBClient.ping();
            if (ok) {
                log.info("influx startup probe passed");
            } else if (failFast) {
                throw new IllegalStateException("influx startup probe failed");
            } else {
                log.warn("influx startup probe degraded");
            }
        } catch (Exception ex) {
            if (failFast) {
                throw new IllegalStateException("influx startup probe failed", ex);
            }
            log.warn("influx startup probe degraded: {}", ex.getMessage());
        }
    }
}
