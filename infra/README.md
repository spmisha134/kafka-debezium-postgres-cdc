# Local CDC Infrastructure

This folder contains a fresh local Docker Compose setup for:

- Postgres
- ZooKeeper
- Kafka broker
- Schema Registry
- Kafka Connect with the Debezium PostgreSQL connector
- Redpanda Console

## Components

- `postgres`: Local PostgreSQL database for the Transaction Audit data. It starts with logical replication enabled so Debezium can read changes from Postgres WAL. The `transaction_audit` table itself is created by `transaction-audit-service` Flyway migrations, not by Docker Compose.
- `zookeeper`: Coordination service required by this single-node Confluent Kafka image. It stores broker coordination metadata for the local Kafka cluster.
- `broker`: Local Kafka broker. Application events, Debezium connector internal topics, and CDC output topics are stored here.
- `schema-registry`: Local Confluent Schema Registry. The application event flow can use it for schema-aware serializers/deserializers. The Debezium CDC connector in this repo currently emits plain JSON, so Schema Registry does not validate those CDC topic values.
- `kafka-init-topics`: One-shot setup container that creates and configures local Kafka topics from `kafka-topics.json`.
- `debezium-connect`: Kafka Connect worker running the Debezium connector runtime. It hosts source connectors and moves records from external systems, such as Postgres, into Kafka.
- `debezium-register-transaction-audit-connector`: One-shot setup container that calls the Kafka Connect REST API and registers the `transaction-audit-postgres-cdc` connector from `debezium-connect/transaction-audit-postgres-cdc.json`.
- `redpanda-console`: Browser UI for inspecting Kafka topics, messages, consumer groups, and Schema Registry subjects.

## Debezium Connector Plugin

Kafka Connect is the runtime. A connector plugin is the code Kafka Connect loads to support a specific source or sink system.

For Debezium PostgreSQL, the plugin is a set of JAR files containing classes such as `io.debezium.connector.postgresql.PostgresConnector`. Installing the plugin usually means placing those JARs under a directory listed in Kafka Connect's `plugin.path`, then restarting the Kafka Connect worker so it scans and loads the plugin.

In this repo, that manual install step is already handled by the Docker image:

```yaml
image: quay.io/debezium/connect:3.5
```

The `quay.io/debezium/connect` image already contains the Debezium connector plugins, including PostgreSQL. That means we do not copy JARs ourselves in this local setup. We only provide connector configuration and register it through the Connect REST API.

The registration step is different from plugin installation:

- Plugin installation: makes connector code available to Kafka Connect.
- Connector registration: creates a running connector instance using JSON config, such as database host, user, publication, replication slot, and topic prefix.

This repo registers the connector with:

```text
infra/debezium-connect/register-transaction-audit-connector.sh
```

using config from:

```text
infra/debezium-connect/transaction-audit-postgres-cdc.json
```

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
