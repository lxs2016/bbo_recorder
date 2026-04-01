package com.ambition.bbo.query;

import com.ambition.bbo.config.BboProperties;
import com.ambition.bbo.query.model.BboQueryRow;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class InfluxQueryRepository {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final BboProperties.Influx influxConfig;

    public InfluxQueryRepository(BboProperties properties, ObjectMapper objectMapper) {
        this.restClient = RestClient.builder().baseUrl(properties.getInflux().getUrl()).build();
        this.objectMapper = objectMapper;
        this.influxConfig = properties.getInflux();
    }

    public List<BboQueryRow> queryRange(String symbol, long startMs, long stopMs, int limit) {
        String sql = "SELECT symbol,bid_price,bid_qty,ask_price,ask_qty,update_id,received_time "
                + "FROM " + influxConfig.getMeasurement()
                + " WHERE symbol = '" + symbol + "'"
                + " AND received_time >= " + startMs
                + " AND received_time <= " + stopMs
                + " ORDER BY received_time ASC LIMIT " + limit;

        String body = "{\"db\":\"" + influxConfig.getBucket() + "\",\"q\":\"" + sql.replace("\"", "\\\"") + "\"}";

        String response = restClient.post()
                .uri("/api/v3/query_sql")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + influxConfig.getToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        if (response == null || response.isBlank()) {
            return List.of();
        }

        try {
            List<Map<String, Object>> rows = objectMapper.readValue(response, new TypeReference<>() {
            });
            List<BboQueryRow> mapped = new ArrayList<>(rows.size());
            for (Map<String, Object> row : rows) {
                mapped.add(new BboQueryRow(
                        toStringValue(row.get("symbol")),
                        toDoubleValue(row.get("bid_price")),
                        toDoubleValue(row.get("bid_qty")),
                        toDoubleValue(row.get("ask_price")),
                        toDoubleValue(row.get("ask_qty")),
                        toLongValue(row.get("update_id")),
                        toLongValue(row.get("received_time"))
                ));
            }
            return mapped;
        } catch (Exception ex) {
            throw new IllegalStateException("failed to parse influx query result", ex);
        }
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private double toDoubleValue(Object value) {
        if (value == null) {
            return 0d;
        }
        return ((Number) value).doubleValue();
    }

    private long toLongValue(Object value) {
        if (value == null) {
            return 0L;
        }
        return ((Number) value).longValue();
    }
}
