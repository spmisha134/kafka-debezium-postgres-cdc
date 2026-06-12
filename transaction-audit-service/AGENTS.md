# Agent Guide

This repository is a Spring Boot 4 Maven service for consuming transaction event envelopes from Kafka and recording audit activity.

Keep this file focused on how coding agents should work in this codebase. Human-facing setup, architecture overview, and operating instructions belong in `README.md`. Longer project documentation, diagrams, message contracts, and runbooks belong under `docs/` when that folder is introduced.

## Project Profile

- Build tool: Maven Wrapper (`./mvnw`)
- Runtime: Java 25
- Default server port: `8080`
- Core integrations: Spring Kafka, Confluent JSON Schema serialization, Schema Registry, SpringDoc OpenAPI, and Testcontainers
- Runtime configuration: Kafka and schema registry settings are loaded from environment variables declared in `src/main/resources/application.yaml`

## Source Layout

Application code lives under `com.solly.transaction.audit`:

```text
src/main/java/com/solly/transaction/audit/
├── TransactionAuditServiceApplication.java
├── config/
├── consumer/
├── mapper/
├── model/
└── service/
```

Test code lives under:

```text
src/test/java/com/solly/transaction/audit/
├── config/
├── consumer/
├── integration/
└── service/
```

## Layer Boundaries

- `consumer/`: Kafka listener classes only. Keep consumers thin: receive the Kafka envelope, convert payloads to the concrete event type, and delegate to services.
- `service/`: Audit behavior, orchestration, and persistence/logging decisions.
- `mapper/`: Translation between event metadata/payload models and audit records.
- `config/`: Spring configuration and bean wiring. Keep Kafka consumer factory setup focused here.
- `model/`: Kafka envelope models, transaction payload models, audit records, and enums.

Preferred consumer flow:

1. `@KafkaListener` receives a `TransactionEvent` envelope.
2. The consumer converts `event.payload()` to the concrete payload type it owns.
3. The consumer delegates to a service.
4. The service uses mappers for record construction or model translation.
5. Service code performs audit/logging/persistence decisions.

## Kafka Consumer Pattern

- Prefer Spring Kafka `@KafkaListener` methods over manually creating `ConcurrentMessageListenerContainer` beans.
- Keep the shared listener factory bean named `kafkaListenerContainerFactory` so consumers do not need to specify `containerFactory` manually.
- Keep the Kafka consumer group id centralized in `KafkaConfig.consumerProperties()` via `ConsumerConfig.GROUP_ID_CONFIG`; do not repeat `groupId` on each listener unless a consumer intentionally needs a different group.
- For the same raw Kafka envelope type (`TransactionEvent`), reuse the same listener factory.
- Add a new consumer class or method for each distinct topic/event family.
- Each consumer owns its topic and concrete payload type conversion.
- Add a second listener factory only when the raw Kafka value type, deserializer, error handling, ack mode, concurrency, or other container behavior genuinely differs.
- Avoid central routing enums, custom listener annotations, generic dispatcher frameworks, or processor registries unless multiple consumers create enough duplication to justify that abstraction.

Example shape:

```java
@KafkaListener(topics = "${kafka.topics.auditEvents}")
public void consume(TransactionEvent event) {
    UserTransactionEvent payload = objectMapper.convertValue(event.payload(), UserTransactionEvent.class);
    transactionAuditService.audit(event.metadata(), payload);
}
```

## Working Rules

- Prefer small, focused changes.
- Preserve Spring Boot conventions and the current package structure.
- Keep producer/consumer infrastructure details behind configuration and consumer classes; services should not know Kafka listener mechanics.
- Keep concrete event payload conversion in the consumer that owns that topic.
- Keep audit record construction in mapper classes instead of building records inline in services.
- Do not place Java source files under `src/main/resources`; application Java belongs under `src/main/java` and test Java belongs under `src/test/java`.
- Do not edit generated output under `target/`.
- Avoid generated starter files or orphan scaffolding. If a test configuration is not referenced by tests, remove it.
- Keep test support classes as dedicated files under the appropriate test package instead of using large nested helper classes inside integration tests.
- Keep configuration changes compatible with local development defaults.
- Add integration-style tests when a change touches Kafka listener wiring, serialization, schema registry behavior, or other infrastructure boundaries.

## Build And Test

- Compile production code with `./mvnw -DskipTests compile`.
- Run the full test suite with `./mvnw test`.
- Kafka integration tests use Testcontainers and require Docker.
- Run the application locally with `./mvnw spring-boot:run`.

## Configuration

The application reads these environment variables for Kafka and schema registry integration:

- `KAFKA_BOOTSTRAP_SERVERS`
- `KAFKA_SCHEMA_REGISTRY_URL`
- `KAFKA_SCHEMA_REGISTRY_API_KEY`
- `KAFKA_SCHEMA_REGISTRY_API_SECRET`
- `KAFKA_SECURITY_PROTOCOL`
- `KAFKA_SECURITY_MECHANISM`
- `KAFKA_API_KEY`
- `KAFKA_API_SECRET`
- `KAFKA_AUTO_OFFSET_RESET`

Topic and group defaults are declared under `kafka.topics` in `src/main/resources/application.yaml`.

## Documentation Boundaries

- `README.md`: Human-facing project overview, local setup, configuration examples, and common commands.
- `docs/`: Detailed architecture notes, diagrams, message contracts, troubleshooting, and operational runbooks.
- `AGENTS.md`: Agent-specific coding rules, package boundaries, implementation patterns, and verification expectations.

Do not duplicate long-form README or docs content here. Keep this file short enough to guide implementation decisions.

## Missing Source Files

If source files are absent or need to be introduced:

- Place application code under `src/main/java`.
- Place tests under `src/test/java`.
- Place resources under `src/main/resources`.
- Place test fixtures under `src/test/resources`.
