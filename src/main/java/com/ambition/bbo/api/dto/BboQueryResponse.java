package com.ambition.bbo.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record BboQueryResponse(
        String symbol,
        long timestamp,
        List<BboQueryRecord> records,
        int count,
        @JsonProperty("query_window_ms") int queryWindowMs
) {
}
