# Phase 3 Acceptance

## Functional checks

1. Normal query

```bash
curl -s "http://localhost:62080/api/v1/bbo/query?symbol=BTCUSDT&timestamp=1743500000000&window_ms=20&limit=100"
```

Expected:

- `symbol` is present
- `records` sorted ascending by `received_time`
- `count` equals `records.length`

2. Invalid parameter checks

- invalid symbol -> 400
- `window_ms` out of range -> 400
- `limit` out of range -> 400

3. Timeout/limit checks

- forced slow query should return timeout error when over `bbo.query.timeout-ms`
- high-frequency query should trigger 429 when over rate limit

## Performance checks

- Run test plan in `docs/phase3-perf-plan.md`
- Confirm:
  - QPS >= 500
  - P99 <= 10ms
  - error ratio and timeout ratio are within expected bounds
