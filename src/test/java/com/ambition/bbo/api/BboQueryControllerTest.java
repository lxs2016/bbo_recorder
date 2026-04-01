package com.ambition.bbo.api;

import com.ambition.bbo.api.dto.BboQueryResponse;
import com.ambition.bbo.query.QueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "bbo.security.enabled=false",
        "bbo.influx.fail-fast=false",
        "bbo.subscription.auto-discover-enabled=false"
})
@AutoConfigureMockMvc
class BboQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QueryService queryService;

    @Test
    void shouldReturnQueryResponse() throws Exception {
        when(queryService.query(any(), any(Long.class), any(), any()))
                .thenReturn(new BboQueryResponse("BTCUSDT", 1000L, List.of(), 0, 20));

        mockMvc.perform(get("/api/v1/bbo/query")
                        .param("symbol", "BTCUSDT")
                        .param("timestamp", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("BTCUSDT"))
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.query_window_ms").value(20));
    }

    @Test
    void shouldReturnBadRequestForInvalidParams() throws Exception {
        when(queryService.query(any(), any(Long.class), any(), any()))
                .thenThrow(new IllegalArgumentException("symbol format is invalid"));

        mockMvc.perform(get("/api/v1/bbo/query")
                        .param("symbol", "!")
                        .param("timestamp", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }
}
