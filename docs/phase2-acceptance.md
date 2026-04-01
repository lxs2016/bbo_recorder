# Phase 2 Acceptance Script

## Preconditions

- Service is running (`mvn spring-boot:run`)
- At least one symbol is subscribed

## 1) Send sample bookTicker message (mock WS or internal hook)

Payload sample:

```json
{"s":"BTCUSDT","b":"65000.12","B":"0.5432","a":"65000.34","A":"1.2345","u":1234567890,"E":1743500000100}
```

## 2) Verify ingestion metrics

- `bbo.ingestion.received.count` increases
- `bbo.ingestion.valid.count` increases
- `bbo.ingestion.duplicate.count` remains stable for unique updateId
- `bbo.ingestion.write.fail.count` stays 0 in normal case

## 3) Verify InfluxDB records

Query `bbo_ticks` and confirm fields:

- `symbol` tag exists
- fields include `bid_price,bid_qty,ask_price,ask_qty,update_id,binance_time,received_time`
- timestamps are persisted in ns precision

## 4) Verify dedup behavior

Send same message (same `symbol + update_id`) twice:

- `duplicate.count` increments
- only one record is persisted for that update id

## 5) Verify graceful shutdown flush

Stop service and check logs:

- no pending batch loss warnings
- final flush logs are present
