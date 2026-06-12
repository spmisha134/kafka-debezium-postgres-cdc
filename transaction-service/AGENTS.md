# Agent Guide

This repository is a Spring Boot 4 Maven service for accepting transaction requests and publishing transaction events.

## Project Profile

- Build tool: Maven Wrapper (`./mvnw`)
- Runtime: Java 25
- Default server port: `9081`
- Core integrations: Kafka, WebMVC, WebFlux, WebClient, SpringDoc OpenAPI, Spring REST Docs, and Testcontainers
- Runtime configuration: Kafka and schema registry settings are loaded from environment variables declared in `src/main/resources/application.yaml`

## Source Layout

Application code lives under `com.solly.transaction.service`:

```text
src/main/java/com/solly/transaction/service/
├── TransactionServiceApplication.java
├── config/
├── controller/
├── mapper/
├── messaging/
│   └── publisher/
├── model/
│   ├── dto/
│   └── event/
└── service/
```

## Layer Boundaries

- `controller/`: HTTP endpoints only. Keep controllers thin: validation, request/response mapping, and service delegation.
- `service/`: Business rules, orchestration, downstream coordination, and transaction flow decisions.
- `mapper/`: Translation between API DTOs and internal event/domain models.
- `messaging/`: Event publisher contracts, Kafka publisher implementation, topic resolution, and key resolution.
- `config/`: Spring configuration and bean wiring. Keep Kafka configuration in one focused config class unless the application grows enough to justify extraction.
- `exception/`: Custom exceptions and global exception handling, if needed.
- `model/dto/`: API request and response payloads.
- `model/event/`: Internal transaction payloads, generic event envelope, event metadata, and event enums.
- `util/`: Small shared helpers only when the logic does not belong in a stronger layer, if needed.

Preferred request flow:

1. Controller validates and maps the incoming request.
2. Controller delegates to a service.
3. Service applies business rules and coordinates downstream work.
4. Mappers translate between public DTOs and internal models.
5. Messaging and external API interactions remain outside the controller layer.

## Working Rules

- Prefer small, focused changes.
- Preserve Spring Boot conventions and the current package structure.
- Depend on abstractions at service boundaries. Keep producer-specific details behind `TransactionEventPublisher` implementations instead of coupling services to Kafka classes.
- Keep topic names and routing decisions inside the messaging layer. Services should publish events, not choose Kafka topics.
- Route one event to one topic unless the contract explicitly calls for fan-out. New `TransactionEventType` values must have explicit topic routing.
- Generated publication metadata such as `eventId` and `ingestedAt` belongs in the generic `TransactionEvent<T>` envelope, not in payload models.
- Keep event payload classes plain. Publication metadata belongs in `TransactionEvent<T>`, not on every payload model.
- Do not return internal event models directly from controllers. Expose dedicated response DTOs from `model/dto/`.
- Avoid extra packages or classes for patterns that are not pulling their weight. Prefer a simple interface plus one implementation before introducing strategy, decorator, AOP, or composite abstractions.
- Do not place Java source files under `src/main/resources`; application Java belongs under `src/main/java` and test Java belongs under `src/test/java`.
- Do not add event decorator classes unless there is a real cross-cutting need. Event metadata is currently created by `TransactionEvent.of(...)`.
- Do not edit generated output under `target/`.
- Keep configuration changes compatible with local development defaults.
- Add integration-style tests when a change touches Kafka, HTTP clients, serialization, or other infrastructure boundaries.

## Build And Test

- Compile production code with `./mvnw -DskipTests compile`.
- There are currently no test sources. When tests are reintroduced, run them with `./mvnw test`.
- Run the application locally with `./mvnw spring-boot:run`.
- If endpoint or contract changes affect REST Docs or Asciidoctor output, verify the documentation build through Maven packaging.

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

## Logging

- Plain console logging is configured in `src/main/resources/logback.xml`.

## Documentation

- `README.md` is the primary project guide for humans and should stay aligned with runtime behavior.
- Avoid generated starter documentation such as `HELP.md` unless it adds project-specific value.
- Keep generated API and documentation artifacts aligned with endpoint and message-contract changes.

## Missing Source Files

If source files are absent or need to be introduced:

- Place application code under `src/main/java`.
- Place tests under `src/test/java`.
- Place resources under `src/main/resources`.
- Place test fixtures under `src/test/resources`.
