package com.example.bbo.subscription;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class InMemorySubscriptionService implements SubscriptionService {

    private final CopyOnWriteArrayList<SubscriptionView> subscriptions = new CopyOnWriteArrayList<>();

    @Override
    public List<SubscriptionView> listSubscriptions() {
        return List.copyOf(subscriptions);
    }
}
