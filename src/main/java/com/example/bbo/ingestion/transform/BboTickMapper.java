package com.example.bbo.ingestion.transform;

import com.example.bbo.ingestion.model.BboTick;
import com.example.bbo.ingestion.model.BookTickerEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class BboTickMapper {

    public BboTick toTick(BookTickerEvent event) {
        long receivedTimeNs = Instant.now().toEpochMilli() * 1_000_000L;
        return new BboTick(
                event.symbol(),
                event.bidPrice(),
                event.bidQty(),
                event.askPrice(),
                event.askQty(),
                event.updateId(),
                event.binanceEventTimeMs(),
                receivedTimeNs
        );
    }
}
