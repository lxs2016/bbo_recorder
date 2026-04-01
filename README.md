# bbo-recorder

Phase 0 bootstrap for Binance BBO recorder service.

## Prerequisites

- Java 21
- Maven 3.9+
- Optional local InfluxDB (for green health on `influx`)

## Run

```bash
mvn spring-boot:run
```

## Verify

```bash
curl -s http://localhost:8080/actuator/health
curl -s http://localhost:8080/api/v1/bbo/subscriptions
```

Expected:

- `health` returns 200 and includes `influx` component.
- `subscriptions` returns:
  - `items`: empty array
  - `count`: `0`
  - `status`: `BOOTSTRAP`

## Configuration

See `.env.example` for all environment variables.
