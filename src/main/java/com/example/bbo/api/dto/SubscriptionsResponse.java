package com.example.bbo.api.dto;

import com.example.bbo.subscription.SubscriptionView;

import java.util.List;

public record SubscriptionsResponse(
        List<SubscriptionView> items,
        int count,
        String status
) {
}
