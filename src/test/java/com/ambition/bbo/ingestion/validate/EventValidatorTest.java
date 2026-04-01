package com.ambition.bbo.ingestion.validate;

import com.ambition.bbo.ingestion.model.BookTickerEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventValidatorTest {

    private final EventValidator validator = new EventValidator();

    @Test
    void shouldValidateLegalEvent() {
        BookTickerEvent event = new BookTickerEvent("BTCUSDT", 100, 1, 101, 1, 1, 1000);
        assertTrue(validator.isValid(event));
    }

    @Test
    void shouldRejectZeroPrice() {
        BookTickerEvent event = new BookTickerEvent("BTCUSDT", 0, 1, 101, 1, 1, 1000);
        assertFalse(validator.isValid(event));
    }
}
