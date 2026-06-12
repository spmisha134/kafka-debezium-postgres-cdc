#!/bin/sh
set -eu

/usr/local/bin/docker-entrypoint.sh postgres "$@" &
postgres_pid="$!"

until pg_isready -h 127.0.0.1 -p "${POSTGRES_PORT:-5432}" -U "${POSTGRES_USER:-postgres}" -d "${POSTGRES_DB:-postgres}"; do
  sleep 1
done

POSTGRES_HOST=127.0.0.1 sh /postgres-cdc-setup.sh

wait "${postgres_pid}"
