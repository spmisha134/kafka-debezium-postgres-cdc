## Summary

Describe the change and why it is needed.

## Scope

Select the affected area:

- [ ] Transaction service
- [ ] Transaction audit service
- [ ] Kafka or Schema Registry
- [ ] Postgres, Flyway, or Debezium
- [ ] Docker Compose or scripts
- [ ] Documentation only

## Validation

- [ ] Transaction service tests: `cd transaction-service && ./mvnw test`
- [ ] Audit service tests: `cd transaction-audit-service && ./mvnw test`
- [ ] Compose validation: `docker compose -f infra/docker-compose.yaml config`
- [ ] CDC demo checked: `./scripts/produce-cdc-demo.sh`
- [ ] Documentation updated

## Data and security

- [ ] Does not commit real credentials, local `.env` files, dumps, or production config
- [ ] Preserves Flyway ownership of audit schema and CDC publication changes
- [ ] Calls out any topic, schema, connector, or database migration impact
