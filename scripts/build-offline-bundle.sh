#!/usr/bin/env bash
# Builder-side packaging only. The resulting USB bundle needs only Docker on the clinic host.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUNDLE_DIR="${1:-${OFFLINE_BUNDLE_DIR:-$ROOT_DIR/vetscribe-offline-bundle}}"
APP_IMAGE="${VETASSISTANT_IMAGE:-vetassistant:v1.0}"
WHISPER_IMAGE="${WHISPER_IMAGE:-vetassistant/whisper:latest}"
BIELIK_IMAGE="${BIELIK_IMAGE:-vetassistant/llama:latest}"
TLS_KEYTOOL_IMAGE="${TLS_KEYTOOL_IMAGE:-eclipse-temurin:25-jdk-noble}"
MODELS_DIR="${VETASSISTANT_MODELS_DIR:-$ROOT_DIR/models}"
ASSETS_DIR="${VETASSISTANT_ASSETS_DIR:-$ROOT_DIR/assets}"

command -v docker >/dev/null 2>&1 || {
  echo "Docker is required on the bundle builder" >&2
  exit 1
}
mkdir -p "$BUNDLE_DIR/images" "$BUNDLE_DIR/scripts" "$BUNDLE_DIR/certs"
[[ -d "$MODELS_DIR" ]] || {
  echo "models/ is required in the offline bundle" >&2
  exit 1
}
[[ -f "$ASSETS_DIR/srw-vet-pl.csv" && -f "$ASSETS_DIR/Baza Terminologii Weterynaryjnej dla ASR.txt" ]] || {
  echo "required runtime assets are missing" >&2
  exit 1
}

# Build only on the builder. The clinic installer never invokes this step.
docker build --target runner -t "$APP_IMAGE" -f "$ROOT_DIR/Dockerfile" "$ROOT_DIR"
for compose_file in compose.rtx-hybrid.yml compose.yml compose.rtx.yml; do
  docker compose -f "$compose_file" -f compose.prod.yml config --quiet
done

archive_name() {
  printf '%s' "$1" | sed 's#[/:@]#_#g'
}

save_image() {
  local image="$1"
  local archive="$BUNDLE_DIR/images/$(archive_name "$image").tar"
  if ! docker image inspect "$image" >/dev/null 2>&1; then
    # A missing image can only be fetched on the connected builder.
    docker pull "$image"
  fi
  docker save -o "$archive" "$image"
  printf '%s  %s\n' "$image" "images/$(archive_name "$image").tar" >> "$BUNDLE_DIR/manifest.txt"
}

: > "$BUNDLE_DIR/manifest.txt"
save_image "$APP_IMAGE"
save_image "$WHISPER_IMAGE"
save_image "$BIELIK_IMAGE"
save_image "$TLS_KEYTOOL_IMAGE"

cp "$ROOT_DIR/compose.yml" "$ROOT_DIR/compose.rtx-hybrid.yml" \
  "$ROOT_DIR/compose.rtx.yml" "$ROOT_DIR/compose.prod.yml" "$BUNDLE_DIR/"
cp "$ROOT_DIR/.env.example" "$ROOT_DIR/README.md" "$ROOT_DIR/DEPLOYMENT.md" "$BUNDLE_DIR/"
# Models and the two runtime text assets are required for a total-outage install.
mkdir -p "$BUNDLE_DIR/models" "$BUNDLE_DIR/assets" "$BUNDLE_DIR/logs"
cp -R "$MODELS_DIR/." "$BUNDLE_DIR/models/"
cp "$ASSETS_DIR/srw-vet-pl.csv" \
  "$ASSETS_DIR/Baza Terminologii Weterynaryjnej dla ASR.txt" \
  "$BUNDLE_DIR/assets/"
cp "$ROOT_DIR/scripts/profile-probe.sh" "$ROOT_DIR/scripts/install-offline-bundle.sh" \
  "$ROOT_DIR/scripts/generate-san.sh" "$ROOT_DIR/scripts/inference-lifecycle.sh" \
  "$ROOT_DIR/scripts/llama-entrypoint.sh" "$BUNDLE_DIR/scripts/"

cat > "$BUNDLE_DIR/BUNDLE.txt" <<EOF
VetScribe offline USB bundle
Images are stored in images/; models and runtime assets are included for offline use.
Load images with scripts/install-offline-bundle.sh.
Delivery order: rtx-hybrid -> solo-vulkan -> rtx-cuda.
No application build, Maven, host JDK, Git, or internet access is used by the installer.
Telemetry is disabled; all inference and TLS material stays on the clinic LAN.
EOF
printf 'Offline bundle created at %s\n' "$BUNDLE_DIR"
