# Kafka Debezium Postgres CDC Demo

Local end-to-end change data capture demo built with Spring Boot, Kafka, Schema Registry, Postgres logical replication, Debezium, and Redpanda Console.

## Architecture

```text
HTTP client
  -> transaction-service
  -> Kafka topic: transaction.audit.events.v1
  -> transaction-audit-service
  -> Postgres table: transaction_audit
  -> Debezium PostgreSQL connector
  -> Kafka topic: cdc.public.transaction_audit
  -> Redpanda Console
```

## What Is Included

- `transaction-service`: HTTP API that accepts transaction events and publishes them to Kafka.
- `transaction-audit-service`: Kafka consumer that persists transaction audit records to Postgres.
- `infra`: Docker Compose stack for Postgres, Kafka, Schema Registry, Kafka Connect with Debezium, and Redpanda Console.
- `scripts`: local workflow scripts for startup and CDC verification.

## Prerequisites

- Docker with Docker Compose
- Java 25
- Bash and curl

## Quick Start

Start the local infrastructure:

```bash
./scripts/start-infra.sh
```

In a second terminal, start the audit consumer:

```bash
./scripts/run-audit-service.sh
```

In a third terminal, start the transaction API:

```bash
./scripts/run-transaction-service.sh
```

Generate demo transactions and verify they appear in the CDC topic:

```bash
./scripts/produce-cdc-demo.sh
```

Useful local endpoints:

- Transaction API: `http://localhost:9081/api/transactions`
- Schema Registry: `http://localhost:8081`
- Kafka Connect: `http://localhost:8083`
- Redpanda Console: `http://localhost:8993`

## Bulk Snapshot Test With 2 Million Rows

Use this flow when you want Debezium to snapshot a preloaded `transaction_audit` table.
The table and CDC publication are owned by `transaction-audit-service` Flyway migrations, so do not create them manually in Postgres.

For a clean run, remove the existing Docker Compose state:

```bash
docker compose -f infra/docker-compose.yaml down -v
```

Start only Postgres:

```bash
docker compose -f infra/docker-compose.yaml up -d --wait postgres
```

Run the audit service long enough for Flyway to create `transaction_audit` and `transaction_audit_publication`:

```bash
./scripts/run-audit-service.sh
```

After the logs show Flyway applied both migrations, stop the audit service with `Ctrl+C`.

Insert 2 million rows:

```bash
ROW_COUNT=2000000 ./scripts/populate-transaction-audit.sh --truncate
```

The script verifies that Flyway already created the table and publication before loading data. It then truncates the table and inserts generated rows.

Start the full Kafka, Schema Registry, Debezium Connect, connector registration, and Redpanda Console stack:

```bash
docker compose -f infra/docker-compose.yaml up -d --wait
```

Check the connector:

```bash
curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/status
```

Inspect the CDC topic:

```bash
docker compose -f infra/docker-compose.yaml exec broker kafka-console-consumer \
  --bootstrap-server broker:29092 \
  --topic cdc.public.transaction_audit \
  --from-beginning \
  --max-messages 1
```

The CDC value is Debezium's JSON change-event envelope. With the local connector config it is payload-only JSON, not Kafka Connect's extra `{"schema": ..., "payload": ...}` wrapper.

## Security Notes

This repository is configured for local development only. The checked-in credentials are non-secret Docker demo defaults such as `postgres/postgres` and `debezium/debezium`.

Do not commit real `.env` files, cloud API keys, Kafka credentials, private keys, database dumps, or production config. Use `.env.example` as the public template.

## Verification

The CDC demo script posts unique transaction events through the API, waits for Debezium to publish them to `cdc.public.transaction_audit`, and prints matching CDC messages.

Manual CDC inspection:

```bash
docker compose -f infra/docker-compose.yaml exec broker kafka-console-consumer \
  --bootstrap-server broker:29092 \
  --topic cdc.public.transaction_audit \
  --from-beginning \
  --timeout-ms 10000
```

## Project Documentation

- [Infrastructure README](infra/README.md)
- [Transaction Service README](transaction-service/README.md)
