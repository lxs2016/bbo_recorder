package com.example.bbo.api;

import com.example.bbo.api.dto.SubscriptionsResponse;
import com.example.bbo.subscription.SubscriptionService;
import com.example.bbo.subscription.SubscriptionView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bbo")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/subscriptions")
    public SubscriptionsResponse listSubscriptions() {
        List<SubscriptionView> items = subscriptionService.listSubscriptions();
        return new SubscriptionsResponse(items, items.size(), "BOOTSTRAP");
    }
}
