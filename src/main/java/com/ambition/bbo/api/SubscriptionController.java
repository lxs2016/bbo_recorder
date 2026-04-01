package com.ambition.bbo.api;

import com.ambition.bbo.api.dto.SubscriptionChangeResponse;
import com.ambition.bbo.api.dto.SubscriptionsResponse;
import com.ambition.bbo.api.dto.SymbolsRequest;
import com.ambition.bbo.subscription.SubscriptionChangeResult;
import com.ambition.bbo.subscription.SubscriptionService;
import com.ambition.bbo.subscription.SubscriptionView;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bbo")
public class SubscriptionController {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionController.class);

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/subscriptions")
    public SubscriptionsResponse listSubscriptions() {
        List<SubscriptionView> items = subscriptionService.listSubscriptions();
        return new SubscriptionsResponse(items, items.size(), "BOOTSTRAP");
    }

    @GetMapping("/subscribed")
    public SubscriptionsResponse listSubscribed() {
        List<SubscriptionView> items = subscriptionService.listSubscribed();
        return new SubscriptionsResponse(items, items.size(), "SUBSCRIBED");
    }

    @PostMapping("/subscribe")
    public SubscriptionChangeResponse subscribe(@Valid @RequestBody SymbolsRequest request) {
        String requestId = UUID.randomUUID().toString();
        SubscriptionChangeResult result = subscriptionService.subscribeSymbols(request.symbols());
        log.info("subscribe request processed: requestId={}, symbolsCount={}, accepted={}",
                requestId, request.symbols().size(), result.accepted().size());
        return new SubscriptionChangeResponse(
                result.accepted(),
                result.alreadyProcessed(),
                result.invalidSymbols(),
                result.notFound()
        );
    }

    @PostMapping("/unsubscribe")
    public SubscriptionChangeResponse unsubscribe(@Valid @RequestBody SymbolsRequest request) {
        String requestId = UUID.randomUUID().toString();
        SubscriptionChangeResult result = subscriptionService.unsubscribeSymbols(request.symbols());
        log.info("unsubscribe request processed: requestId={}, symbolsCount={}, accepted={}",
                requestId, request.symbols().size(), result.accepted().size());
        return new SubscriptionChangeResponse(
                result.accepted(),
                result.alreadyProcessed(),
                result.invalidSymbols(),
                result.notFound()
        );
    }
}
