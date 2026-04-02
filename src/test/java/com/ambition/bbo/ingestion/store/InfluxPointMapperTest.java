package com.ambition.bbo.ingestion.store;

import com.ambition.bbo.ingestion.model.BboTick;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InfluxPointMapperTest {

    @Test
    void epochNanos_distinguishesSameMillisecondDifferentUpdateIds() {
        long ms = 1_700_000_000_123L;
        BboTick a = new BboTick("BTCUSDT", 1, 1, 1.1, 1, 91337081914L, ms);
        BboTick b = new BboTick("BTCUSDT", 1, 1, 1.1, 1, 91337081915L, ms);
        assertThat(InfluxPointMapper.epochNanos(a)).isNotEqualTo(InfluxPointMapper.epochNanos(b));
    }

    @Test
    void epochNanos_sameUpdateIdAndMillis_stable() {
        long ms = 1_700_000_000_123L;
        BboTick t = new BboTick("BTCUSDT", 1, 1, 1.1, 1, 100L, ms);
        assertThat(InfluxPointMapper.epochNanos(t)).isEqualTo(ms * 1_000_000L + 100L);
    }
}
