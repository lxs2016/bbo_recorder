package com.example.bbo.ingestion;

import com.example.bbo.config.BboProperties;
import com.example.bbo.ingestion.model.BboTick;
import com.example.bbo.ingestion.store.InfluxBatchWriter;
import com.example.bbo.ingestion.store.InfluxPointMapper;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.WriteApiBlocking;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InfluxBatchWriterIntegrationTest {

    @Test
    void shouldWriteBatchToInfluxApi() {
        InfluxDBClient client = mock(InfluxDBClient.class);
        WriteApiBlocking writeApi = mock(WriteApiBlocking.class);
        when(client.getWriteApiBlocking()).thenReturn(writeApi);

        BboProperties properties = new BboProperties();
        InfluxPointMapper mapper = new InfluxPointMapper(properties);
        InfluxBatchWriter writer = new InfluxBatchWriter(client, mapper, new SimpleMeterRegistry());

        boolean success = writer.writeBatch(List.of(
                new BboTick("BTCUSDT", 1, 1, 2, 1, 1, 1000, 1000)
        ));
        assertTrue(success);
    }
}
