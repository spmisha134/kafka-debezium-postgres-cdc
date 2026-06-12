#!/bin/bash
set -euo pipefail

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-broker:29092}"
TOPIC_CATALOG="${TOPIC_CATALOG:-/kafka-topics.json}"
REPLICATION_FACTOR="${REPLICATION_FACTOR:-1}"

export LOG_DIR="${LOG_DIR:-/tmp}"
export KAFKA_LOG4J_OPTS="${KAFKA_LOG4J_OPTS:--Dlog4j.configuration=file:/etc/kafka/tools-log4j.properties}"

echo "Waiting for Kafka to be ready..."
cub kafka-ready -b "${BOOTSTRAP_SERVER}" 1 60

if [[ ! -f "${TOPIC_CATALOG}" ]]; then
  echo "Topic catalog not found: ${TOPIC_CATALOG}" >&2
  exit 1
fi

topic_exists() {
  local name="$1"
  kafka-topics --bootstrap-server "${BOOTSTRAP_SERVER}" --describe --topic "${name}" >/dev/null 2>&1
}

current_partitions() {
  local name="$1"
  kafka-topics --bootstrap-server "${BOOTSTRAP_SERVER}" --describe --topic "${name}" \
    | awk -F'PartitionCount: ' '/PartitionCount:/ { split($2, value, /[[:space:]]/); print value[1]; exit }'
}

create_topic() {
  local name="$1"
  local partitions="$2"
  local config_entries="$3"
  local create_args=()
  local config_entry

  echo "Creating topic ${name} with ${partitions} partition(s)"
  IFS='|' read -r -a create_configs <<< "${config_entries}"
  for config_entry in "${create_configs[@]}"; do
    create_args+=(--config "${config_entry}")
  done

  kafka-topics \
    --create \
    --topic "${name}" \
    --partitions "${partitions}" \
    --replication-factor "${REPLICATION_FACTOR}" \
    "${create_args[@]}" \
    --if-not-exists \
    --bootstrap-server "${BOOTSTRAP_SERVER}"
}

ensure_partitions() {
  local name="$1"
  local desired="$2"
  local current

  current="$(current_partitions "${name}")"
  if [[ -z "${current}" ]]; then
    echo "Could not determine partition count for ${name}" >&2
    exit 1
  fi

  if (( current < desired )); then
    echo "Increasing partitions for ${name}: ${current} -> ${desired}"
    kafka-topics \
      --bootstrap-server "${BOOTSTRAP_SERVER}" \
      --alter \
      --topic "${name}" \
      --partitions "${desired}"
  elif (( current > desired )); then
    echo "Topic ${name} has ${current} partitions; desired is ${desired}. Kafka cannot shrink partitions, leaving unchanged."
  fi
}

apply_config() {
  local name="$1"
  local alter_config="$2"

  echo "Applying config for ${name}"
  kafka-configs \
    --bootstrap-server "${BOOTSTRAP_SERVER}" \
    --entity-type topics \
    --entity-name "${name}" \
    --alter \
    --add-config "${alter_config}"
}

topic_rows() {
  python3 - "${TOPIC_CATALOG}" <<'PY'
import json
import sys

catalog_path = sys.argv[1]
with open(catalog_path, encoding="utf-8") as catalog_file:
    catalog = json.load(catalog_file)

for topic in catalog["topics"]:
    name = topic["name"]
    partitions = topic["partitions"]
    config = topic.get("config", {})
    create_config = "|".join(f"{key}={value}" for key, value in config.items())
    alter_config = ",".join(
        f"{key}=[{value}]" if "," in str(value) else f"{key}={value}"
        for key, value in config.items()
    )
    print(f"{name}\t{partitions}\t{create_config}\t{alter_config}")
PY
}

while IFS=$'\t' read -r name partitions create_config alter_config; do
  if topic_exists "${name}"; then
    ensure_partitions "${name}" "${partitions}"
  else
    create_topic "${name}" "${partitions}" "${create_config}"
  fi

  if [[ -n "${alter_config}" ]]; then
    apply_config "${name}" "${alter_config}"
  fi
done < <(topic_rows)

echo "Kafka topic management complete."
