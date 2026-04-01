package com.ambition.bbo.query;

import com.ambition.bbo.config.BboProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QueryParamValidatorTest {

    @Test
    void shouldApplyDefaultsWhenOptionalParamsMissing() {
        BboProperties properties = new BboProperties();
        QueryParamValidator validator = new QueryParamValidator(properties);

        QueryParamValidator.ValidatedQueryParams params = validator.validate("btcusdt", 1000L, null, null);
        assertEquals("BTCUSDT", params.symbol());
        assertEquals(20, params.windowMs());
        assertEquals(100, params.limit());
    }

    @Test
    void shouldRejectWindowOutOfRange() {
        BboProperties properties = new BboProperties();
        QueryParamValidator validator = new QueryParamValidator(properties);
        assertThrows(IllegalArgumentException.class, () -> validator.validate("BTCUSDT", 1000L, 10000, 10));
    }
}
