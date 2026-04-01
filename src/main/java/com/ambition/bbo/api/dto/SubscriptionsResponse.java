package com.ambition.bbo.api.dto;

import com.ambition.bbo.subscription.SubscriptionView;

import java.util.List;

public record SubscriptionsResponse(
        List<SubscriptionView> items,
        int count,
        String status
) {
}
