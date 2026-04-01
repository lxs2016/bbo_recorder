package com.ambition.bbo.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "bbo.security.enabled=false",
        "bbo.influx.fail-fast=false",
        "bbo.subscription.auto-discover-enabled=false"
})
@AutoConfigureMockMvc
class SubscriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnBootstrapSubscriptionsPayload() throws Exception {
        mockMvc.perform(get("/api/v1/bbo/subscriptions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.status").value("BOOTSTRAP"));
    }

    @Test
    void shouldAcceptSubscribeRequestPayload() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/bbo/subscribe")
                        .contentType("application/json")
                        .content("""
                                {"symbols":["BTCUSDT","ETHUSDT"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").isArray())
                .andExpect(jsonPath("$.alreadyProcessed").isArray())
                .andExpect(jsonPath("$.invalidSymbols").isArray())
                .andExpect(jsonPath("$.notFound").isArray());
    }

    @Test
    void shouldQuerySubscribedList() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/bbo/subscribe")
                        .contentType("application/json")
                        .content("""
                                {"symbols":["BTCUSDT"]}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/bbo/subscribed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.status").value("SUBSCRIBED"));
    }
}
