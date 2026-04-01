package com.ambition.bbo.ingestion.parser;

import com.ambition.bbo.ingestion.model.BookTickerEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

@Component
public class BookTickerDecoder {

    private final ObjectMapper objectMapper;

    public BookTickerDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Optional<BookTickerEvent> decode(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            JsonNode payload = root.has("data") ? root.get("data") : root;
            if (!payload.has("s") || !payload.has("b") || !payload.has("B")
                    || !payload.has("a") || !payload.has("A") || !payload.has("u")) {
                return Optional.empty();
            }

            String symbol = payload.path("s").asText("").trim().toUpperCase(Locale.ROOT);
            double bidPrice = parseDouble(payload.path("b").asText());
            double bidQty = parseDouble(payload.path("B").asText());
            double askPrice = parseDouble(payload.path("a").asText());
            double askQty = parseDouble(payload.path("A").asText());
            long updateId = payload.path("u").asLong(0L);
            long eventTime = payload.has("E") ? payload.path("E").asLong(0L) : payload.path("time").asLong(0L);

            return Optional.of(new BookTickerEvent(
                    symbol,
                    bidPrice,
                    bidQty,
                    askPrice,
                    askQty,
                    updateId,
                    eventTime
            ));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private double parseDouble(String value) {
        return Double.parseDouble(value);
    }
}
