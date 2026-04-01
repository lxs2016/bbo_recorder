package com.ambition.bbo.ingestion.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookTickerDecoderTest {

    private final BookTickerDecoder decoder = new BookTickerDecoder(new ObjectMapper());

    @Test
    void shouldDecodeRawPayload() {
        String raw = """
                {"s":"BTCUSDT","b":"100.1","B":"1.2","a":"100.2","A":"1.3","u":10,"E":1000}
                """;
        var decoded = decoder.decode(raw);
        assertTrue(decoded.isPresent());
        assertEquals("BTCUSDT", decoded.get().symbol());
        assertEquals(10L, decoded.get().updateId());
    }

    @Test
    void shouldDecodeCombinedPayload() {
        String combined = """
                {"stream":"btcusdt@bookTicker","data":{"s":"BTCUSDT","b":"100.1","B":"1.2","a":"100.2","A":"1.3","u":11,"E":1001}}
                """;
        var decoded = decoder.decode(combined);
        assertTrue(decoded.isPresent());
        assertEquals(11L, decoded.get().updateId());
    }
}
