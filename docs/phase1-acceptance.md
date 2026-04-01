# Phase 1 Acceptance Script

## Preconditions

- Service is running: `mvn spring-boot:run`
- Security is disabled for local acceptance:
  - `BBO_SECURITY_ENABLED=false`

## Step 1: Subscribe symbols

```bash
curl -s -X POST "http://localhost:62080/api/v1/bbo/subscribe" \
  -H "Content-Type: application/json" \
  -d '{"symbols":["BTCUSDT","ETHUSDT"]}'
```

Expected:

- `accepted` contains at least requested symbols when WS is reachable.
- `alreadyProcessed`/`invalidSymbols`/`notFound` are valid arrays.

## Step 2: Check status

```bash
curl -s "http://localhost:62080/api/v1/bbo/subscriptions"
```

Expected:

- Records include `symbol/state/shardId/desired/lastError/updatedAtEpochMs`.
- Subscribed symbols appear with `desired=true`.

## Step 3: Unsubscribe symbols

```bash
curl -s -X POST "http://localhost:62080/api/v1/bbo/unsubscribe" \
  -H "Content-Type: application/json" \
  -d '{"symbols":["BTCUSDT","ETHUSDT"]}'
```

Expected:

- `accepted` includes unsubscribed symbols.
- Follow-up `GET /subscriptions` shows `desired=false`.

## Step 4: Reconnect behavior

- Simulate WS outage by blocking Binance WS endpoint.
- Check logs for:
  - `schedule reconnect`
  - `reconnect succeeded`
