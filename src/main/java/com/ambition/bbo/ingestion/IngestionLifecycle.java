package com.ambition.bbo.ingestion;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

@Component
public class IngestionLifecycle {

    private final IngestionOrchestrator ingestionOrchestrator;

    public IngestionLifecycle(IngestionOrchestrator ingestionOrchestrator) {
        this.ingestionOrchestrator = ingestionOrchestrator;
    }

    @PreDestroy
    public void beforeShutdown() {
        ingestionOrchestrator.flushNow();
    }
}
