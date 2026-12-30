#!/usr/bin/env bash
# Clinic-host installer. Requires Docker and Docker Compose only; no application build.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROFILE_ARG="${1:-}"
if [[ $# -gt 1 ]]; then
  echo "Usage: scripts/install-offline-bundle.sh [rtx-hybrid|solo-vulkan|rtx-cuda]" >&2
  exit 2
fi
case "$PROFILE_ARG" in
  ""|rtx-hybrid|solo-vulkan|rtx-cuda)
    ;;
  *)
    echo "Unknown hardware profile: $PROFILE_ARG" >&2
    exit 2
    ;;
esac

command -v docker >/dev/null 2>&1 || {
  echo "Docker and Docker Compose are required on the clinic host" >&2
  exit 1
}

if [[ ! -f "$ROOT_DIR/.env" ]]; then
  cp "$ROOT_DIR/.env.example" "$ROOT_DIR/.env"
fi
if [[ -n "$PROFILE_ARG" ]]; then
  if grep -q '^VETASSISTANT_PROFILE=' "$ROOT_DIR/.env"; then
    sed -i "s/^VETASSISTANT_PROFILE=.*/VETASSISTANT_PROFILE=${PROFILE_ARG}/" "$ROOT_DIR/.env"
  else
    printf 'VETASSISTANT_PROFILE=%s\n' "$PROFILE_ARG" >> "$ROOT_DIR/.env"
  fi
fi

PROBE_ARGS=()
if [[ "${VETASSISTANT_CONFIG_ONLY:-false}" == true ]]; then
  PROBE_ARGS=(--config-only)
fi
bash "$ROOT_DIR/scripts/profile-probe.sh" "${PROBE_ARGS[@]}" "$ROOT_DIR/.env"

shopt -s nullglob
archives=("$ROOT_DIR"/images/*.tar)
[[ ${#archives[@]} -gt 0 ]] || {
  echo "No image archives found; copy the complete USB bundle" >&2
  exit 1
}
for archive in "${archives[@]}"; do
  docker load -i "$archive"
done

read_env_value() {
  local key="$1"
  local value
  value="$(sed -n "s/^[[:space:]]*${key}[[:space:]]*=[[:space:]]*//p" "$ROOT_DIR/.env" | tail -n 1)"
  value="${value%$'\r'}"
  if [[ ${#value} -ge 2 && "$value" == \"*\" && "$value" == *\" ]]; then
    value="${value:1:${#value}-2}"
  elif [[ ${#value} -ge 2 && "$value" == \'*\' && "$value" == *\' ]]; then
    value="${value:1:${#value}-2}"
  fi
  printf '%s' "$value"
}

# Generate TLS on the host without a host JDK. The fallback uses the loaded
# keytool image and never pulls or rebuilds anything.
if [[ ! -f "$ROOT_DIR/certs/keystore.p12" ]]; then
  SAN_VALUE="$(read_env_value SAN)"
  PASSWORD_VALUE="$(read_env_value TLS_KEYSTORE_PASSWORD)"
  KEY_PASSWORD_VALUE="$(read_env_value TLS_KEY_PASSWORD)"
  KEYTOOL_IMAGE_VALUE="$(read_env_value TLS_KEYTOOL_IMAGE)"
  [[ -z "$SAN_VALUE" ]] || export SAN="$SAN_VALUE"
  [[ -z "$PASSWORD_VALUE" ]] || export TLS_KEYSTORE_PASSWORD="$PASSWORD_VALUE"
  [[ -z "$KEY_PASSWORD_VALUE" ]] || export TLS_KEY_PASSWORD="$KEY_PASSWORD_VALUE"
  [[ -z "$KEYTOOL_IMAGE_VALUE" ]] || export TLS_KEYTOOL_IMAGE="$KEYTOOL_IMAGE_VALUE"
  TLS_KEYSTORE_PATH="$ROOT_DIR/certs/keystore.p12" \
    bash "$ROOT_DIR/scripts/generate-san.sh"
fi

PROFILE="$(read_env_value VETASSISTANT_PROFILE)"
PROFILE="${PROFILE:-rtx-hybrid}"
case "$PROFILE" in
  rtx-hybrid)
    COMPOSE_FILE=compose.rtx-hybrid.yml
    ;;
  solo-vulkan)
    COMPOSE_FILE=compose.yml
    ;;
  rtx-cuda)
    COMPOSE_FILE=compose.rtx.yml
    ;;
  *)
    echo "Unknown hardware profile: $PROFILE" >&2
    exit 2
    ;;
esac

cd "$ROOT_DIR"
if [[ "$PROFILE" == solo-vulkan ]]; then
  # Remove any previous Bielik instance before starting the single-engine preset.
  docker compose --profile solo-vulkan-bielik -f "$COMPOSE_FILE" -f compose.prod.yml stop bielik
  docker compose --profile solo-vulkan-bielik -f "$COMPOSE_FILE" -f compose.prod.yml rm -f bielik
  # Only Whisper starts initially; the lifecycle gate starts Bielik after a swap.
  docker compose --profile solo-vulkan-whisper \
    -f "$COMPOSE_FILE" -f compose.prod.yml up -d --no-build
else
  docker compose -f "$COMPOSE_FILE" -f compose.prod.yml up -d --no-build
fi
printf 'VetScribe started with %s at https://vetscribe.lan:8443\n' "$PROFILE"
