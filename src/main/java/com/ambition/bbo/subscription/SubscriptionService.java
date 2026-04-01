package com.ambition.bbo.subscription;

import java.util.List;
import java.util.Set;

public interface SubscriptionService {
    List<SubscriptionView> listSubscriptions();

    List<SubscriptionView> listSubscribed();

    SubscriptionChangeResult subscribeSymbols(List<String> symbols);

    SubscriptionChangeResult unsubscribeSymbols(List<String> symbols);

    void syncDesiredSymbols(Set<String> desiredSymbols);
}
