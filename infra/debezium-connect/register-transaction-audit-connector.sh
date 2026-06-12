#!/bin/sh
set -eu

CONNECT_URL="${CONNECT_URL:-http://debezium-connect:8083}"
CONNECTOR_NAME="${CONNECTOR_NAME:-transaction-audit-postgres-cdc}"
CONNECTOR_CONFIG="${CONNECTOR_CONFIG:-/debezium-connect/transaction-audit-postgres-cdc.json}"
MAX_ATTEMPTS="${MAX_ATTEMPTS:-30}"

curl -fsS -X PUT "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/config" \
  -H 'Content-Type: application/json' \
  --data-binary "@${CONNECTOR_CONFIG}"

for attempt in $(seq 1 "${MAX_ATTEMPTS}"); do
  status="$(curl -fsS "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/status" || true)"
  echo "${status}"

  if echo "${status}" | grep -Eq '"state"[[:space:]]*:[[:space:]]*"FAILED"'; then
    curl -fsS -X DELETE "${CONNECT_URL}/connectors/${CONNECTOR_NAME}" || true
    exit 1
  fi

  if echo "${status}" | grep -Eq '"connector"[[:space:]]*:[[:space:]]*\{[[:space:]]*"state"[[:space:]]*:[[:space:]]*"RUNNING"' &&
     echo "${status}" | grep -Eq '"tasks"[[:space:]]*:[[:space:]]*\[[[:space:]]*\{[[:space:]]*"id"[[:space:]]*:[[:space:]]*0,[[:space:]]*"state"[[:space:]]*:[[:space:]]*"RUNNING"'; then
    exit 0
  fi

  echo "Waiting for connector ${CONNECTOR_NAME} to run, attempt ${attempt}/${MAX_ATTEMPTS}"
  sleep 2
done

exit 1
