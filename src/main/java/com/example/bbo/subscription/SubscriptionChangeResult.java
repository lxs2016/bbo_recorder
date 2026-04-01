package com.example.bbo.subscription;

import java.util.List;

public record SubscriptionChangeResult(
        List<String> accepted,
        List<String> alreadyProcessed,
        List<String> invalidSymbols,
        List<String> notFound
) {
}
