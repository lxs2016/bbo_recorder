package com.ambition.bbo.subscription;

import java.util.List;

public record SubscriptionChangeResult(
        List<String> accepted,
        List<String> alreadyProcessed,
        List<String> invalidSymbols,
        List<String> notFound
) {
}
