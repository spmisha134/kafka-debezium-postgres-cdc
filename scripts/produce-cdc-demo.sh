#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="${ROOT_DIR}/infra/docker-compose.yaml"
API_URL="${API_URL:-http://localhost:9081/api/transactions}"
COUNT="${COUNT:-3}"
RUN_ID="${RUN_ID:-cdc-demo-$(date +%Y%m%d%H%M%S)}"
CDC_TOPIC="${CDC_TOPIC:-cdc.public.transaction_audit}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-60}"

require_http_ok() {
  local url="$1"
  local status
  status="$(curl -sS -o /dev/null -w '%{http_code}' "${url}")"
  if [[ "${status}" != "200" && "${status}" != "404" ]]; then
    echo "Expected ${url} to be reachable, got HTTP ${status}" >&2
    exit 1
  fi
}

require_http_ok "http://localhost:8083/connectors"

for index in $(seq 1 "${COUNT}"); do
  transaction_id="${RUN_ID}-txn-${index}"
  event_time="$(date -u '+%Y-%m-%dT%H:%M:%SZ')"

  curl -fsS -X POST "${API_URL}" \
    -H 'Content-Type: application/json' \
    -d "{
      \"transactionId\": \"${transaction_id}\",
      \"userId\": \"${RUN_ID}-user-${index}\",
      \"accountId\": \"${RUN_ID}-acct-${index}\",
      \"merchantId\": \"${RUN_ID}-merchant\",
      \"eventType\": \"TRANSACTION_CREATED\",
      \"transactionStatus\": \"PENDING\",
      \"amountMinor\": $((1000 + index)),
      \"currency\": \"USD\",
      \"countryCode\": \"US\",
      \"riskScore\": $((index * 7)),
      \"eventTime\": \"${event_time}\"
    }" >/dev/null

  echo "Produced ${transaction_id}"
done

deadline=$((SECONDS + TIMEOUT_SECONDS))
matches_file="$(mktemp)"
trap 'rm -f "${matches_file}"' EXIT

while (( SECONDS < deadline )); do
  docker compose -f "${COMPOSE_FILE}" exec -T broker kafka-console-consumer \
    --bootstrap-server broker:29092 \
    --topic "${CDC_TOPIC}" \
    --from-beginning \
    --timeout-ms 5000 > "${matches_file}" 2>/dev/null || true

  if [[ "$(grep -c "${RUN_ID}" "${matches_file}" || true)" -ge "${COUNT}" ]]; then
    echo
    echo "CDC records for ${RUN_ID}:"
    grep "${RUN_ID}" "${matches_file}"
    exit 0
  fi

  sleep 2
done

echo "Timed out waiting for ${COUNT} CDC records containing ${RUN_ID} in ${CDC_TOPIC}." >&2
echo "Check Redpanda Console at http://localhost:8993/topics/${CDC_TOPIC}" >&2
exit 1

