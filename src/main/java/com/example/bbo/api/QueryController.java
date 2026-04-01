package com.example.bbo.api;

import com.example.bbo.api.dto.BboQueryResponse;
import com.example.bbo.query.QueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bbo")
public class QueryController {

    private final QueryService queryService;

    public QueryController(QueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/query")
    public BboQueryResponse query(
            @RequestParam String symbol,
            @RequestParam long timestamp,
            @RequestParam(name = "window_ms", required = false) Integer windowMs,
            @RequestParam(required = false) Integer limit
    ) {
        return queryService.query(symbol, timestamp, windowMs, limit);
    }
}
