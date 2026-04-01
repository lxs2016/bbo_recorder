package com.ambition.bbo.infrastructure.influx;

import com.influxdb.client.InfluxDBClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InfluxHealthIndicatorTest {

    @Test
    void shouldReturnUpWhenPingSuccess() {
        InfluxDBClient client = mock(InfluxDBClient.class);
        when(client.ping()).thenReturn(true);

        InfluxHealthIndicator indicator = new InfluxHealthIndicator(client);

        assertEquals(Status.UP, indicator.health().getStatus());
    }

    @Test
    void shouldReturnDownWhenPingFails() {
        InfluxDBClient client = mock(InfluxDBClient.class);
        when(client.ping()).thenReturn(false);

        InfluxHealthIndicator indicator = new InfluxHealthIndicator(client);

        assertEquals(Status.DOWN, indicator.health().getStatus());
    }

    @Test
    void shouldReturnDownWhenPingThrows() {
        InfluxDBClient client = mock(InfluxDBClient.class);
        when(client.ping()).thenThrow(new RuntimeException("boom"));

        InfluxHealthIndicator indicator = new InfluxHealthIndicator(client);

        assertEquals(Status.DOWN, indicator.health().getStatus());
    }
}
