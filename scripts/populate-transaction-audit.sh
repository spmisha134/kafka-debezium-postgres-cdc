#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="${ROOT_DIR}/infra/docker-compose.yaml"

ROW_COUNT="${ROW_COUNT:-2000000}"
START_ID="${START_ID:-1}"
TRUNCATE=false
APPEND=false

usage() {
  cat <<USAGE
Usage: $0 [--truncate|--append]

Populates public.transaction_audit with generated benchmark rows.

Environment:
  ROW_COUNT  Number of rows to insert. Defaults to 2000000.
  START_ID   First generated numeric id. Defaults to 1.

Options:
  --truncate  Delete existing rows before inserting. Use this for a clean Debezium snapshot test.
  --append    Insert without checking whether the table already contains rows.

Examples:
  ROW_COUNT=2000000 $0 --truncate
  ROW_COUNT=10000 START_ID=2000001 $0 --append
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --truncate)
      TRUNCATE=true
      ;;
    --append)
      APPEND=true
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
  shift
done

if [[ "${TRUNCATE}" == "true" && "${APPEND}" == "true" ]]; then
  echo "Use either --truncate or --append, not both." >&2
  exit 1
fi

if ! [[ "${ROW_COUNT}" =~ ^[0-9]+$ ]] || [[ "${ROW_COUNT}" -lt 1 ]]; then
  echo "ROW_COUNT must be a positive integer." >&2
  exit 1
fi

if ! [[ "${START_ID}" =~ ^[0-9]+$ ]] || [[ "${START_ID}" -lt 1 ]]; then
  echo "START_ID must be a positive integer." >&2
  exit 1
fi

if ! docker compose -f "${COMPOSE_FILE}" ps --status running postgres >/dev/null 2>&1; then
  echo "Postgres is not running. Start it first:"
  echo "  docker compose -f infra/docker-compose.yaml up -d --wait postgres"
  exit 1
fi

echo "Verifying transaction_audit table was created by Flyway..."
docker compose -f "${COMPOSE_FILE}" exec -T postgres psql -U postgres -d transaction_audit \
  -v ON_ERROR_STOP=1 <<'SQL'
SELECT 1 FROM public.transaction_audit LIMIT 0;
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_catalog.pg_publication
        WHERE pubname = 'transaction_audit_publication'
    ) THEN
        RAISE EXCEPTION 'transaction_audit_publication does not exist; run Flyway migrations first';
    END IF;
END
$$;
SQL

if [[ "${TRUNCATE}" == "true" ]]; then
  echo "Truncating existing rows..."
  docker compose -f "${COMPOSE_FILE}" exec -T postgres psql -U postgres -d transaction_audit \
    -v ON_ERROR_STOP=1 -c "TRUNCATE TABLE transaction_audit;"
elif [[ "${APPEND}" != "true" ]]; then
  EXISTING_ROWS="$(
    docker compose -f "${COMPOSE_FILE}" exec -T postgres psql -U postgres -d transaction_audit \
      -tA -v ON_ERROR_STOP=1 -c "SELECT count(*) FROM transaction_audit;"
  )"

  if [[ "${EXISTING_ROWS}" != "0" ]]; then
    echo "transaction_audit already contains ${EXISTING_ROWS} rows." >&2
    echo "Re-run with --truncate for a clean benchmark or --append to add more rows." >&2
    exit 1
  fi
fi

END_ID=$((START_ID + ROW_COUNT - 1))

echo "Inserting ${ROW_COUNT} rows into transaction_audit (${START_ID}..${END_ID})..."
SECONDS=0
docker compose -f "${COMPOSE_FILE}" exec -T postgres psql -U postgres -d transaction_audit \
  -v ON_ERROR_STOP=1 \
  -v start_id="${START_ID}" \
  -v end_id="${END_ID}" <<'SQL'
INSERT INTO transaction_audit (
    event_id,
    transaction_id,
    user_id,
    account_id,
    merchant_id,
    event_type,
    transaction_status,
    amount_minor,
    currency,
    country_code,
    risk_score,
    event_time,
    ingested_at
)
SELECT
    'load-event-' || gs,
    'load-transaction-' || gs,
    'user-' || ((gs % 100000) + 1),
    'account-' || ((gs % 250000) + 1),
    'merchant-' || ((gs % 10000) + 1),
    CASE gs % 3
        WHEN 0 THEN 'TRANSACTION_CREATED'
        WHEN 1 THEN 'TRANSACTION_AUTHORIZED'
        ELSE 'TRANSACTION_SETTLED'
    END,
    CASE gs % 4
        WHEN 0 THEN 'PENDING'
        WHEN 1 THEN 'AUTHORIZED'
        WHEN 2 THEN 'SETTLED'
        ELSE 'DECLINED'
    END,
    ((gs % 1000000) + 100)::BIGINT,
    CASE gs % 4
        WHEN 0 THEN 'USD'
        WHEN 1 THEN 'EUR'
        WHEN 2 THEN 'GBP'
        ELSE 'CAD'
    END,
    CASE gs % 4
        WHEN 0 THEN 'US'
        WHEN 1 THEN 'DE'
        WHEN 2 THEN 'GB'
        ELSE 'CA'
    END,
    (gs % 100)::INTEGER,
    TIMESTAMPTZ '2026-01-01 00:00:00+00' + make_interval(secs => (gs % 2592000)::INTEGER),
    clock_timestamp()
FROM generate_series(:start_id::BIGINT, :end_id::BIGINT) AS gs;
SQL

INSERT_SECONDS="${SECONDS}"
FINAL_ROWS="$(
  docker compose -f "${COMPOSE_FILE}" exec -T postgres psql -U postgres -d transaction_audit \
    -tA -v ON_ERROR_STOP=1 -c "SELECT count(*) FROM transaction_audit;"
)"

echo "Inserted ${ROW_COUNT} rows in ${INSERT_SECONDS}s."
echo "transaction_audit row count: ${FINAL_ROWS}"
