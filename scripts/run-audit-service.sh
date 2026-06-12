#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-local}"
export DB_HOST="${DB_HOST:-localhost}"
export DB_PORT="${DB_PORT:-5432}"
export DB_USERNAME="${DB_USERNAME:-postgres}"
export DB_PASSWORD="${DB_PASSWORD:-postgres}"
export KAFKA_BOOTSTRAP_SERVERS="${KAFKA_BOOTSTRAP_SERVERS:-localhost:9092}"
export KAFKA_SCHEMA_REGISTRY_URL="${KAFKA_SCHEMA_REGISTRY_URL:-http://localhost:8081}"
export KAFKA_API_KEY="${KAFKA_API_KEY:-}"
export KAFKA_API_SECRET="${KAFKA_API_SECRET:-}"
export KAFKA_SCHEMA_REGISTRY_API_KEY="${KAFKA_SCHEMA_REGISTRY_API_KEY:-}"
export KAFKA_SCHEMA_REGISTRY_API_SECRET="${KAFKA_SCHEMA_REGISTRY_API_SECRET:-}"

cd "${ROOT_DIR}/transaction-audit-service"
exec ./mvnw spring-boot:run

