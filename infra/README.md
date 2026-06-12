# Local Kafka Stack

This folder contains a fresh local Docker Compose setup for:

- Postgres
- ZooKeeper
- Kafka broker
- Schema Registry
- Kafka Connect with the Debezium PostgreSQL connector
- Redpanda Console

Notes:

- No existing secrets or cloud credentials are used.
- This stack is focused on local Kafka infrastructure, Transaction Audit Postgres, and CDC.
- Postgres starts with logical replication enabled from `postgres-conf/postgresql.conf`.
- `postgres-init/01-create-debezium-user.sql` creates the local Debezium replication user.
- `postgres-start-with-cdc-setup.sh` starts Postgres and runs `postgres-cdc-setup.sh` on every container start, so existing volumes also get the Debezium role/database/grants.
- `kafka-topics.json` is the managed local topic catalog, based on the platform infra Kafka Terraform definitions plus local transaction topics.
- `kafka-init-topics.sh` creates missing topics and applies managed topic configs from the catalog.
- `debezium-connect/transaction-audit-postgres-cdc.json` contains the Debezium connector config.
- `debezium-connect/register-transaction-audit-connector.sh` registers the connector with Kafka Connect.
- The Transaction Audit Service owns the `transaction_audit` table and `transaction_audit_publication` through Flyway.

Useful endpoints after startup:

- Postgres: `localhost:5432`
- Kafka bootstrap from host: `localhost:9092`
- Schema Registry: `http://localhost:8081`
- Kafka Connect: `http://localhost:8083`
- Redpanda Console: `http://localhost:8993`

CDC validation:

- Connector config: `curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/config`
- Connector status: `curl -fsS http://localhost:8083/connectors/transaction-audit-postgres-cdc/status`
- CDC topic: `cdc.public.transaction_audit`
- Redpanda Console can inspect the CDC topic at `http://localhost:8993`.
- Console consumer:

```bash
docker compose exec broker kafka-console-consumer \
  --bootstrap-server broker:29092 \
  --topic cdc.public.transaction_audit \
  --from-beginning
```
