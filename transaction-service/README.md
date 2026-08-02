# Transaction Service

Spring Boot 4 service for accepting transaction requests and publishing transaction events to Kafka.

The service exposes an HTTP API, maps accepted requests into internal transaction event payloads, and publishes each event to Kafka.

## What It Does

- Accepts transaction events over HTTP.
- Validates request payloads using Jakarta validation annotations.
- Builds generic `TransactionEvent<T>` envelopes from API requests.
- Publishes transaction events through a generic publisher contract.
- Routes events to Kafka topics through a messaging-layer topic resolver.
- Sends each event to exactly one topic selected by event type.
- Uses a publisher abstraction so transaction orchestration does not depend on Kafka-specific implementation details.

## Tech Stack

- Java 25
- Spring Boot 4.0.6
- Maven Wrapper
- Spring WebMVC
- Spring WebFlux and WebClient
- Spring Kafka
- Confluent JSON Schema Serializer
- SpringDoc OpenAPI
- Spring REST Docs
- Testcontainers

## Project Layout

```text
src/main/java/com/solly/transaction/service/
|-- TransactionServiceApplication.java
|-- config/
|-- controller/
|-- mapper/
|-- messaging/
|   `-- publisher/
|-- model/
|   |-- dto/
|   |-- event/
`-- service/
```

Layering follows the guidance in `AGENTS.md`:

- Controllers stay thin and handle HTTP concerns.
- Services own business flow and orchestration.
- Mappers translate between API DTOs and internal event models.
- Messaging code owns Kafka publication and serialization boundaries.
- Configuration code owns Spring beans and externalized properties.

## Publishing Design

`TransactionService` depends on the `TransactionEventPublisher` abstraction instead of a concrete Kafka producer.

Current publishing flow:

```text
TransactionService
|-- TransactionEventMapper
|   `-- TransactionEvent<UserTransactionEvent>
`-- TransactionEventPublisher
    `-- KafkaTransactionEventPublisher
        |-- TransactionEventKeyResolver
        `-- TransactionEventTopicResolver
```

Topic names should not be passed from the service layer. They are infrastructure routing details, so `TransactionEventTopicResolver` owns topic selection inside the messaging layer.

The resolver uses a switch expression over `TransactionEventType`. When a new event type is introduced, routing must be updated at compile time instead of silently falling back to the wrong topic.

To add another event model, keep the payload as a plain record/class and publish it through `TransactionEventPublisher`. To change topic or key routing, update the resolver classes. To change the transport, add another `TransactionEventPublisher` implementation and wire it through Spring configuration.

Event metadata is modeled with `TransactionEventMetadata` inside the generic `TransactionEvent<T>` envelope. Payload classes stay plain; metadata does not belong on every payload model.

## API

### Create Transaction Event

```http
POST /api/transactions
Content-Type: application/json
```

Returns `202 Accepted` with an API response describing the accepted event. The controller does not expose the internal event envelope directly.

Example request:

```json
{
  "transactionId": "txn_10001",
  "userId": "user_42",
  "accountId": "acct_987",
  "merchantId": "merchant_123",
  "eventType": "TRANSACTION_CREATED",
  "transactionStatus": "PENDING",
  "amountMinor": 1299,
  "currency": "USD",
  "countryCode": "US",
  "riskScore": 12,
  "eventTime": "2026-05-25T10:15:30Z"
}
```

`eventTime` is optional. When it is omitted, publication metadata uses the ingest timestamp.

Allowed `eventType` values:

- `TRANSACTION_CREATED`
- `TRANSACTION_AUTHORIZED`
- `TRANSACTION_CAPTURED`
- `TRANSACTION_SETTLED`
- `TRANSACTION_FAILED`
- `TRANSACTION_REFUNDED`

Allowed `transactionStatus` values:

- `PENDING`
- `AUTHORIZED`
- `CAPTURED`
- `SETTLED`
- `FAILED`
- `REFUNDED`

## Configuration

Default configuration lives in `src/main/resources/application.yaml`.

| Variable | Default | Purpose |
| --- | --- | --- |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka bootstrap servers |
| `KAFKA_SCHEMA_REGISTRY_URL` | `http://localhost:8081` | Schema Registry URL |
| `KAFKA_SCHEMA_REGISTRY_API_KEY` | empty | Schema Registry API key |
| `KAFKA_SCHEMA_REGISTRY_API_SECRET` | empty | Schema Registry API secret |
| `KAFKA_SECURITY_PROTOCOL` | `SASL_SSL` | Kafka security protocol used when Kafka API credentials are set |
| `KAFKA_SECURITY_MECHANISM` | `PLAIN` | Kafka SASL mechanism used when Kafka API credentials are set |
| `KAFKA_API_KEY` | empty | Kafka API key for SASL authentication |
| `KAFKA_API_SECRET` | empty | Kafka API secret for SASL authentication |

The producer always uses `acks=all` with idempotence enabled. These guarantees are not runtime-tunable because weaker acknowledgements can make the HTTP API report success before a durable Kafka write.

When `KAFKA_API_KEY` and `KAFKA_API_SECRET` are set, producer properties are configured for `SASL_SSL` with `PLAIN` authentication.

## Run Locally

Start Kafka and Schema Registry locally, then run:

```bash
./mvnw spring-boot:run
```

The service starts on:

```text
http://localhost:9081
```

Send a sample request:

```bash
curl -i -X POST http://localhost:9081/api/transactions \
  -H 'Content-Type: application/json' \
  -d '{
    "transactionId": "txn_10001",
    "userId": "user_42",
    "accountId": "acct_987",
    "merchantId": "merchant_123",
    "eventType": "TRANSACTION_CREATED",
    "transactionStatus": "PENDING",
    "amountMinor": 1299,
    "currency": "USD",
    "countryCode": "US",
    "riskScore": 12
  }'
```

## Tests

There are currently no test sources. When tests are reintroduced, prefer integration-style coverage for Kafka publication, serialization, and HTTP boundaries.

## Logging

Plain console logging is enabled through `src/main/resources/logback.xml`.

## Documentation Files

- `README.md` is the primary project guide.
- `AGENTS.md` contains maintainer and coding-agent conventions for future changes.
