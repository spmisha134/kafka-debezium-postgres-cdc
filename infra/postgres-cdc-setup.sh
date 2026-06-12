#!/bin/sh
set -eu

POSTGRES_HOST="${POSTGRES_HOST:-127.0.0.1}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
POSTGRES_USER="${POSTGRES_USER:-postgres}"
POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-postgres}"
AUDIT_DATABASE="${AUDIT_DATABASE:-transaction_audit}"
DEBEZIUM_USER="${DEBEZIUM_USER:-debezium}"
DEBEZIUM_PASSWORD="${DEBEZIUM_PASSWORD:-debezium}"

export PGPASSWORD="${POSTGRES_PASSWORD}"

psql_base() {
  psql \
    -h "${POSTGRES_HOST}" \
    -p "${POSTGRES_PORT}" \
    -U "${POSTGRES_USER}" \
    -v ON_ERROR_STOP=1 \
    "$@"
}

role_exists="$(psql_base -d postgres -tAc "SELECT 1 FROM pg_catalog.pg_roles WHERE rolname = '${DEBEZIUM_USER}'")"
if [ "${role_exists}" = "1" ]; then
  psql_base -d postgres -c "ALTER ROLE ${DEBEZIUM_USER} WITH LOGIN REPLICATION PASSWORD '${DEBEZIUM_PASSWORD}'"
else
  psql_base -d postgres -c "CREATE ROLE ${DEBEZIUM_USER} WITH LOGIN REPLICATION PASSWORD '${DEBEZIUM_PASSWORD}'"
fi

database_exists="$(psql_base -d postgres -tAc "SELECT 1 FROM pg_catalog.pg_database WHERE datname = '${AUDIT_DATABASE}'")"
if [ "${database_exists}" != "1" ]; then
  psql_base -d postgres -c "CREATE DATABASE ${AUDIT_DATABASE}"
fi

psql_base -d "${AUDIT_DATABASE}" -c "GRANT CONNECT ON DATABASE ${AUDIT_DATABASE} TO ${DEBEZIUM_USER}"
psql_base -d "${AUDIT_DATABASE}" -c "GRANT USAGE ON SCHEMA public TO ${DEBEZIUM_USER}"
psql_base -d "${AUDIT_DATABASE}" -c "ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public GRANT SELECT ON TABLES TO ${DEBEZIUM_USER}"

table_exists="$(psql_base -d "${AUDIT_DATABASE}" -tAc "SELECT 1 FROM pg_catalog.pg_tables WHERE schemaname = 'public' AND tablename = 'transaction_audit'")"
if [ "${table_exists}" = "1" ]; then
  psql_base -d "${AUDIT_DATABASE}" -c "GRANT SELECT ON TABLE public.transaction_audit TO ${DEBEZIUM_USER}"
fi
