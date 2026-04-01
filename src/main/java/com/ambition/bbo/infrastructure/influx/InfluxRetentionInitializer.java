package com.ambition.bbo.infrastructure.influx;

import com.ambition.bbo.config.BboProperties;
import com.influxdb.client.BucketsApi;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.domain.Bucket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class InfluxRetentionInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InfluxRetentionInitializer.class);

    private final InfluxDBClient influxDBClient;
    private final BboProperties properties;

    public InfluxRetentionInitializer(InfluxDBClient influxDBClient, BboProperties properties) {
        this.influxDBClient = influxDBClient;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        try {
            BucketsApi bucketsApi = influxDBClient.getBucketsApi();
            Bucket bucket = bucketsApi.findBucketByName(properties.getInflux().getBucket());
            if (bucket == null) {
                log.warn("influx bucket not found for retention check: {}", properties.getInflux().getBucket());
                return;
            }
            log.info("influx retention check: bucket={}, configuredRetentionHours={}",
                    properties.getInflux().getBucket(),
                    properties.getInflux().getRetentionHours());
        } catch (Exception ex) {
            log.warn("influx retention check failed: {}", ex.getMessage());
        }
    }
}
