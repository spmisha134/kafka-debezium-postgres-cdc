# Local Runbook

This runbook covers the commands maintainers use to build, test, and operate the local Kafka + Debezium + Postgres CDC
demo.

## Prerequisites

- Docker with Docker Compose
- Java 25
- Bash and curl

## Standard local workflow

Start infrastructure:

```bash
./scripts/start-infra.sh
```

Start the audit service:

```bash
./scripts/run-audit-service.sh
```

Start the transaction service:

```bash
./scripts/run-transaction-service.sh
```

Produce demo events and check CDC output:

```bash
./scripts/produce-cdc-demo.sh
```

## Health checks

```bash
curl -fsS http://localhost:8081/subjects
curl -fsS http://localhost:8083/connectors
curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/status
```

Open Redpanda Console at:

```text
http://localhost:8993
```

## Kafka topics

The local topic catalog is maintained in:

```text
infra/kafka-topics.json
```

Topic creation and configuration are handled by:

```text
infra/kafka-init-topics.sh
```

Inspect the CDC topic:

```bash
docker compose -f infra/docker-compose.yaml exec broker kafka-console-consumer \
  --bootstrap-server broker:29092 \
  --topic cdc.public.transaction_audit \
  --from-beginning \
  --timeout-ms 10000
```

## Debezium connector

Connector config:

```text
infra/debezium-connect/transaction-audit-postgres-cdc.json
```

Connector registration script:

```text
infra/debezium-connect/register-transaction-audit-connector.sh
```

Useful checks:

```bash
curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/config
curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/status
```

Restart connector:

```bash
curl -fsS -X POST http://localhost:8083/connectors/transaction-audit-postgres-cdc/restart
```

## Clean local state

Stop containers and keep volumes:

```bash
docker compose -f infra/docker-compose.yaml down
```

Stop containers and remove volumes:

```bash
docker compose -f infra/docker-compose.yaml down -v
```

Use `down -v` when changing connector identity, replication slots, table schema, publications, or topic initialization
behavior and you need a clean Postgres/Kafka state.

## Bulk snapshot test

Use this flow when you want Debezium to snapshot a preloaded `transaction_audit` table. The audit service owns the table
and publication through Flyway migrations, so do not create them manually.

Start from clean Compose state:

```bash
docker compose -f infra/docker-compose.yaml down -v
```

Start only Postgres:

```bash
docker compose -f infra/docker-compose.yaml up -d --wait postgres
```

Run the audit service until Flyway applies the table and publication migrations, then stop it with `Ctrl+C`:

```bash
./scripts/run-audit-service.sh
```

Insert rows:

```bash
ROW_COUNT=2000000 ./scripts/populate-transaction-audit.sh --truncate
```

Start the full stack:

```bash
docker compose -f infra/docker-compose.yaml up -d --wait
```

Check the connector and inspect the CDC topic:

```bash
curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/status
docker compose -f infra/docker-compose.yaml exec broker kafka-console-consumer \
  --bootstrap-server broker:29092 \
  --topic cdc.public.transaction_audit \
  --from-beginning \
  --max-messages 1
```

## Build and test

Run unit tests:

```bash
cd transaction-service
./mvnw test

cd ../transaction-audit-service
./mvnw test
```

Run full Maven verification:

```bash
cd transaction-service
./mvnw verify

cd ../transaction-audit-service
./mvnw verify
```

Validate Compose syntax:

```bash
docker compose -f infra/docker-compose.yaml config
```

## Troubleshooting

If the CDC topic is empty:

- Confirm both Spring Boot services are running.
- Confirm `transaction-audit-service` applied Flyway migrations successfully.
- Check `http://localhost:8083/connectors/transaction-audit-postgres-cdc/status`.
- Check that the replication user and publication exist in Postgres.
- Confirm demo events were accepted by `transaction-service`.

If tests fail while starting containers, check that Docker is running and that local ports `5432`, `8080`, `8081`,
`8083`, `8993`, `9092`, and `9081` are not already owned by another process.
