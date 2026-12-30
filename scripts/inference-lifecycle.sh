#!/usr/bin/env bash
# solo-vulkan engine swap gate. Start one engine, or invoke a terminal trigger to clean up.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="${VETASSISTANT_COMPOSE_FILE:-compose.yml}"
PROFILE_FILE="${VETASSISTANT_PROFILE_FILE:-compose.prod.yml}"

usage() {
  cat <<'EOF'
Usage: scripts/inference-lifecycle.sh COMMAND
  whisper | bielik       stop the other engine, then start this one with --no-build
  run whisper | run bielik
                         run in the foreground and clean up on exit/signals
  completion | complete | failure | cancel | revocation | cleanup
                         stop/remove both engines and release their resources
EOF
}

compose() {
  docker compose -f "$COMPOSE_FILE" -f "$PROFILE_FILE" "$@"
}

cleanup() {
  compose --profile solo-vulkan-whisper --profile solo-vulkan-bielik \
    stop whisper bielik >/dev/null 2>&1 || true
  compose --profile solo-vulkan-whisper --profile solo-vulkan-bielik \
    rm -f whisper bielik >/dev/null 2>&1 || true
}

start_engine() {
  local engine="$1"
  local other=bielik
  if [[ "$engine" == bielik ]]; then
    other=whisper
  fi
  # Stop and remove the other engine before starting its replacement.
  compose --profile "solo-vulkan-$other" stop "$other" >/dev/null 2>&1
  compose --profile "solo-vulkan-$other" rm -f "$other" >/dev/null 2>&1
  compose --profile "solo-vulkan-$engine" up -d --no-build "$engine"
}

run_engine() {
  local engine="$1"
  trap cleanup EXIT INT TERM
  start_engine "$engine"
  compose --profile "solo-vulkan-$engine" logs -f "$engine"
}

cd "$ROOT_DIR"
[[ $# -ge 1 ]] || { usage >&2; exit 2; }
command="$1"
case "$command" in
  whisper|bielik)
    [[ $# -eq 1 ]] || { usage >&2; exit 2; }
    start_engine "$command"
    ;;
  run)
    [[ $# -eq 2 && ( "$2" == whisper || "$2" == bielik ) ]] || { usage >&2; exit 2; }
    run_engine "$2"
    ;;
  completion|complete|failure|cancel|revocation)
    echo "cleanup trigger: $command"
    cleanup
    ;;
  cleanup)
    cleanup
    ;;
  -h|--help)
    usage
    ;;
  *)
    usage >&2
    exit 2
    ;;
esac
