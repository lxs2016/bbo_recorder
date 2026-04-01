package com.ambition.bbo.infrastructure.influx;

import com.ambition.bbo.config.BboProperties;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InfluxClientConfig {

    @Bean(destroyMethod = "close")
    public InfluxDBClient influxDBClient(BboProperties properties) {
        BboProperties.Influx influx = properties.getInflux();
        return InfluxDBClientFactory.create(
                influx.getUrl(),
                influx.getToken().toCharArray(),
                influx.getOrg(),
                influx.getBucket()
        );
    }
}
