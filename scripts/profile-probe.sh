#!/usr/bin/env bash
# Select and validate a hardware profile without requiring Maven, a JDK, or Git.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CONFIG_ONLY=false
PROFILE_ARG=""
ENV_ARG="${VETASSISTANT_ENV_FILE:-$ROOT_DIR/.env}"
ENV_POSITIONAL=false

usage() {
  cat <<'EOF'
Usage: scripts/profile-probe.sh [--config-only] [--profile ID] [ENV_FILE]
  --config-only  validate Compose selection without checking GPU/RAM hardware
  --profile ID   override VETASSISTANT_PROFILE from ENV_FILE
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --config-only)
      CONFIG_ONLY=true
      shift
      ;;
    --profile)
      [[ $# -ge 2 ]] || { usage >&2; exit 2; }
      PROFILE_ARG="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      [[ "$ENV_POSITIONAL" == false ]] || {
        echo "unexpected argument: $1" >&2
        exit 2
      }
      ENV_ARG="$1"
      ENV_POSITIONAL=true
      shift
      ;;
  esac
done

read_env_value() {
  local file="$1"
  local key="$2"
  local value
  [[ -f "$file" ]] || return 0
  value="$(sed -n "s/^[[:space:]]*${key}[[:space:]]*=[[:space:]]*//p" "$file" | tail -n 1)"
  value="${value%$'\r'}"
  if [[ ${#value} -ge 2 && "$value" == \"*\" && "$value" == *\" ]]; then
    value="${value:1:${#value}-2}"
  elif [[ ${#value} -ge 2 && "$value" == \'*\' && "$value" == *\' ]]; then
    value="${value:1:${#value}-2}"
  fi
  printf '%s' "$value"
}

PROFILE="${PROFILE_ARG:-}"
if [[ -z "$PROFILE" ]]; then
  PROFILE="$(read_env_value "$ENV_ARG" VETASSISTANT_PROFILE)"
fi
PROFILE="${PROFILE:-${VETASSISTANT_PROFILE:-rtx-hybrid}}"

case "$PROFILE" in
  rtx-hybrid)
    COMPOSE_FILE="compose.rtx-hybrid.yml"
    ORDER=1
    ;;
  solo-vulkan)
    COMPOSE_FILE="compose.yml"
    ORDER=2
    ;;
  rtx-cuda)
    COMPOSE_FILE="compose.rtx.yml"
    ORDER=3
    ;;
  *)
    echo "Unknown hardware profile: $PROFILE" >&2
    exit 2
    ;;
esac

PARALLEL_VALUE="$(read_env_value "$ENV_ARG" BIELIK_PARALLEL)"
if [[ -n "$PARALLEL_VALUE" && ! "$PARALLEL_VALUE" =~ ^[1-3]$ ]]; then
  echo "Invalid BIELIK_PARALLEL: $PARALLEL_VALUE (expected 1, 2, or 3)" >&2
  exit 2
fi
if [[ "$PROFILE" == rtx-hybrid && -n "$PARALLEL_VALUE" && "$PARALLEL_VALUE" != 2 && "$PARALLEL_VALUE" != 3 ]]; then
  echo "rtx-hybrid requires BIELIK_PARALLEL=2 or 3" >&2
  exit 2
fi
LOAD_MODE_VALUE="$(read_env_value "$ENV_ARG" BIELIK_LOAD_MODE)"
if [[ -n "$LOAD_MODE_VALUE" ]]; then
  case "$LOAD_MODE_VALUE" in
    no-mlock|mmap|none|auto|dio)
      ;;
    *)
      echo "Invalid BIELIK_LOAD_MODE: $LOAD_MODE_VALUE (host mlock is forbidden)" >&2
      exit 2
      ;;
  esac
fi

[[ -f "$ROOT_DIR/$COMPOSE_FILE" ]] || {
  echo "missing Compose preset: $COMPOSE_FILE" >&2
  exit 2
}
grep -q "^x-vetassistant-profile: ${PROFILE}$" "$ROOT_DIR/$COMPOSE_FILE" || {
  echo "Compose file $COMPOSE_FILE does not select $PROFILE" >&2
  exit 2
}

cd "$ROOT_DIR"
if command -v docker >/dev/null 2>&1; then
  docker compose -f "$COMPOSE_FILE" -f compose.prod.yml config --quiet
else
  # The runner image intentionally contains no Docker CLI. Static checks above still
  # validate profile selection; full Compose parsing runs on the clinic host.
  echo "Docker CLI unavailable; skipped Compose parser validation" >&2
fi

printf 'Selected hardware profile: %s\n' "$PROFILE"
printf 'Compose file: %s\n' "$COMPOSE_FILE"
printf 'Delivery order: %s\n' "$ORDER"

if [[ "$CONFIG_ONLY" == true ]]; then
  printf 'Hardware probe: skipped (config-only)\n'
  exit 0
fi

RAM_MIB="$(awk '/MemTotal/ {print int($2 / 1024)}' /proc/meminfo)"
[[ "$RAM_MIB" -ge 8192 ]] || {
  echo "host RAM probe failed: ${RAM_MIB} MiB is below the 8192 MiB envelope" >&2
  exit 1
}

case "$PROFILE" in
  rtx-hybrid|solo-vulkan)
    [[ -d /dev/dri ]] || {
      echo "AMD Vulkan probe failed: /dev/dri is not available" >&2
      exit 1
    }
    ;;
esac
case "$PROFILE" in
  rtx-hybrid|rtx-cuda)
    command -v nvidia-smi >/dev/null 2>&1 || {
      echo "NVIDIA CUDA probe failed: nvidia-smi is not available" >&2
      exit 1
    }
    VRAM_MIB="$(nvidia-smi --query-gpu=memory.total --format=csv,noheader,nounits | head -n 1 | tr -d ' ')"
    [[ "$VRAM_MIB" =~ ^[0-9]+$ && "$VRAM_MIB" -ge 12288 ]] || {
      echo "NVIDIA VRAM probe failed: a 12 GiB or larger device is required" >&2
      exit 1
    }
    ;;
esac
printf 'Hardware probe: passed (configuration and declared ceilings only)\n'
