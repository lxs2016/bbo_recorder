package com.ambition.bbo.query;

import com.ambition.bbo.api.dto.BboQueryResponse;
import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.query.model.BboQueryRow;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QueryServiceTest {

    @Test
    void shouldBuildResponseFromRepositoryRows() {
        BboProperties properties = new BboProperties();
        QueryParamValidator validator = new QueryParamValidator(properties);
        InfluxQueryRepository repository = mock(InfluxQueryRepository.class);
        when(repository.queryRange(anyString(), anyLong(), anyLong(), anyInt()))
                .thenReturn(List.of(new BboQueryRow("BTCUSDT", 1, 2, 3, 4, 5, 7)));

        QueryService service = new QueryService(
                properties,
                validator,
                repository,
                new QueryCache(properties),
                new SimpleMeterRegistry()
        );

        BboQueryResponse response = service.query("BTCUSDT", 1_000_000L, 20, 100);
        assertEquals("BTCUSDT", response.symbol());
        assertEquals(1, response.count());
        assertEquals(20, response.queryWindowMs());
    }
}
