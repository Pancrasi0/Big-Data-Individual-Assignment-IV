#!/usr/bin/env bash
# Starts one worker on THIS machine for experiment M (several machines). Run it on every machine,
# then run scripts/run_cluster.py on the coordinator machine. Stop it with Ctrl+C.
#
#   bash scripts/start_worker.sh --members 192.168.1.10,192.168.1.11,192.168.1.12 --bind 192.168.1.11
#
# --members  the IP of every machine that runs a worker (the same list on every machine)
# --bind     the IP of THIS machine on the network shared with the others
# WORKER_HEAP (environment variable, default 2g) sets the worker's maximum heap.
set -euo pipefail
cd "$(dirname "$0")/.."

WORKER_HEAP="${WORKER_HEAP:-2g}"
HAZELCAST_MODULE_FLAGS=(--add-modules java.se
  --add-exports java.base/jdk.internal.ref=ALL-UNNAMED
  --add-opens java.base/java.lang=ALL-UNNAMED
  --add-opens java.base/sun.nio.ch=ALL-UNNAMED
  --add-opens java.management/sun.management=ALL-UNNAMED
  --add-opens jdk.management/com.sun.management.internal=ALL-UNNAMED)

if [ ! -d out ]; then
  echo "Build first: bash scripts/build.sh" >&2
  exit 1
fi

exec java "-Xmx${WORKER_HEAP}" -XX:+UseParallelGC "${HAZELCAST_MODULE_FLAGS[@]}" \
  -cp "out:lib/*" bigdata.matmul.Main worker "$@"
