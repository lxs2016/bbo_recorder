package com.ambition.bbo.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record BboQueryRecord(
        @JsonProperty("received_time") long receivedTime,
        @JsonProperty("bid_price") double bidPrice,
        @JsonProperty("bid_qty") double bidQty,
        @JsonProperty("ask_price") double askPrice,
        @JsonProperty("ask_qty") double askQty,
        @JsonProperty("update_id") long updateId
) {
}
