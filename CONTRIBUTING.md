# Contributing

This repository uses a lightweight, review-first GitHub flow. Changes should be small, reproducible, and validated
against the part of the CDC pipeline they affect.

## Branch flow

1. Create a topic branch from `master`.
2. Make focused changes with tests or documented validation.
3. Run the relevant local commands.
4. Open a pull request using the repository template.
5. Keep the branch current with `master` until CI passes and review is complete.

## Commit style

Use concise, imperative commit messages:

```text
docs: add CDC runbook
test: cover transaction topic routing
fix: preserve Debezium publication ownership
```

## Pull request expectations

Every pull request should explain:

- What changed and why.
- Which service, infrastructure component, or workflow is affected.
- How the change was validated.
- Any follow-up work or operational risk.

## Validation matrix

| Change area | Required validation |
| ----------- | ------------------- |
| Transaction API or producer | `cd transaction-service && ./mvnw test` |
| Audit consumer, persistence, or Flyway | `cd transaction-audit-service && ./mvnw test` |
| Shared event model or Kafka contract | Tests in both services |
| Docker Compose or connector config | `docker compose -f infra/docker-compose.yaml config` |
| End-to-end CDC behavior | Startup scripts plus `./scripts/produce-cdc-demo.sh` |
| Documentation only | Proofread links and commands touched by the change |

Run full verification when a change crosses service or infrastructure boundaries:

```bash
cd transaction-service && ./mvnw verify
cd ../transaction-audit-service && ./mvnw verify
docker compose -f ../infra/docker-compose.yaml config
```

## Design guidelines

- Keep HTTP, service, mapper, messaging, persistence, and configuration boundaries explicit.
- Keep topic and key routing in messaging infrastructure classes.
- Keep Flyway as the owner of audit database schema and CDC publication changes.
- Keep Docker credentials local and non-secret.
- Prefer typed configuration and tests over hardcoded values hidden in business logic.

## Security

Do not commit real credentials, private keys, local `.env` files, database dumps, Kafka cloud credentials, or production
configuration. See [SECURITY.md](SECURITY.md) for reporting guidance.
