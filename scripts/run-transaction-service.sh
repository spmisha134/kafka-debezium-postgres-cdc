#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export KAFKA_BOOTSTRAP_SERVERS="${KAFKA_BOOTSTRAP_SERVERS:-localhost:9092}"
export KAFKA_SCHEMA_REGISTRY_URL="${KAFKA_SCHEMA_REGISTRY_URL:-http://localhost:8081}"
export KAFKA_AUTO_REGISTER_SCHEMAS="${KAFKA_AUTO_REGISTER_SCHEMAS:-true}"
export KAFKA_API_KEY="${KAFKA_API_KEY:-}"
export KAFKA_API_SECRET="${KAFKA_API_SECRET:-}"
export KAFKA_SCHEMA_REGISTRY_API_KEY="${KAFKA_SCHEMA_REGISTRY_API_KEY:-}"
export KAFKA_SCHEMA_REGISTRY_API_SECRET="${KAFKA_SCHEMA_REGISTRY_API_SECRET:-}"

cd "${ROOT_DIR}/transaction-service"
exec ./mvnw spring-boot:run

