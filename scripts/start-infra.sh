#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="${ROOT_DIR}/infra/docker-compose.yaml"

docker compose -f "${COMPOSE_FILE}" up -d --wait

echo "Infrastructure is running."
echo "Kafka Connect: http://localhost:8083"
echo "Redpanda Console: http://localhost:8993"

