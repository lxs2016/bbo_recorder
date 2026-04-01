package com.ambition.bbo.ingestion.validate;

import com.ambition.bbo.ingestion.model.BookTickerEvent;
import org.springframework.stereotype.Component;

@Component
public class EventValidator {

    public boolean isValid(BookTickerEvent event) {
        if (event == null) {
            return false;
        }
        if (event.symbol() == null || event.symbol().isBlank()) {
            return false;
        }
        if (event.updateId() <= 0L) {
            return false;
        }
        if (event.bidPrice() <= 0 || event.askPrice() <= 0) {
            return false;
        }
        return event.bidQty() > 0 && event.askQty() > 0;
    }
}
