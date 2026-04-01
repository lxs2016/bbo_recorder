package com.ambition.bbo.api.dto;

import java.util.List;

public record SubscriptionChangeResponse(
        List<String> accepted,
        List<String> alreadyProcessed,
        List<String> invalidSymbols,
        List<String> notFound
) {
}
