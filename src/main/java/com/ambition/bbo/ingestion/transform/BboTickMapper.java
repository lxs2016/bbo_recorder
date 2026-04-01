package com.ambition.bbo.ingestion.transform;

import com.ambition.bbo.ingestion.model.BboTick;
import com.ambition.bbo.ingestion.model.BookTickerEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class BboTickMapper {

    public BboTick toTick(BookTickerEvent event) {
        long receivedTimeMs = Instant.now().toEpochMilli();
        return new BboTick(
                event.symbol(),
                event.bidPrice(),
                event.bidQty(),
                event.askPrice(),
                event.askQty(),
                event.updateId(),
                receivedTimeMs
        );
    }
}
