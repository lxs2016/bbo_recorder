# Phase 3 Performance Plan

## Target

- Query endpoint: `GET /api/v1/bbo/query`
- Performance goal:
  - QPS >= 500
  - P99 <= 10ms

## Tooling

- Preferred: k6
- Alternative: JMeter

## Test Scenarios

1. Baseline single-symbol hot query
   - fixed symbol `BTCUSDT`
   - fixed window `20ms`
   - limit `100`

2. Multi-symbol mixed workload
   - 20-100 symbols rotation
   - window `20-50ms`
   - limit `20-200`

3. Stress workload
   - gradually ramp to saturation
   - observe timeout and 429 ratio

## Metrics to Collect

- `bbo.query.request.count`
- `bbo.query.latency` (P50/P95/P99)
- `bbo.query.timeout.count`
- `bbo.query.rate_limited.count`
- `bbo.query.error.count`

## Tuning Levers

- `bbo.query.timeout-ms`
- `bbo.query.max-limit`
- `bbo.query.max-window-ms`
- `bbo.query.rate-limit-per-second`
- optional query cache enable/ttl
