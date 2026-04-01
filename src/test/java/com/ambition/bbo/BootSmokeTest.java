package com.ambition.bbo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "bbo.security.enabled=false",
        "bbo.influx.fail-fast=false",
        "bbo.subscription.auto-discover-enabled=false"
})
class BootSmokeTest {

    @Test
    void contextLoads() {
    }
}
