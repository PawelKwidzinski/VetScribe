#!/usr/bin/env bash
# Generate a PKCS12 keystore with a parameterized SAN. No application image is rebuilt.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUTPUT="${TLS_KEYSTORE_PATH:-${ROOT_DIR}/certs/keystore.p12}"
OUTPUT="${OUTPUT#file:}"
if [[ "${OUTPUT}" != /* ]]; then
  OUTPUT="${ROOT_DIR}/${OUTPUT}"
fi
PASSWORD="${TLS_KEYSTORE_PASSWORD:-devpassword}"
KEY_PASSWORD="${TLS_KEY_PASSWORD:-${PASSWORD}}"
ALIAS="${TLS_KEY_ALIAS:-vetassistant}"
SAN="${SAN:-dns:vetscribe.lan,dns:localhost,ip:127.0.0.1}"
CN="${CN:-vetscribe.lan}"
TLS_KEYTOOL_IMAGE="${TLS_KEYTOOL_IMAGE:-eclipse-temurin:25-jdk-noble}"
TEMP_OUTPUT="${OUTPUT}.tmp"

mkdir -p "$(dirname "${OUTPUT}")"
rm -f "${TEMP_OUTPUT}"
trap 'rm -f "${TEMP_OUTPUT}"' EXIT

# Prefer a host keytool when available. On an air-gapped clinic host, use the
# preloaded JDK image from the USB bundle; --pull=never prevents network access.
KEYTOOL=(keytool)
KEYSTORE="${TEMP_OUTPUT}"
if ! command -v keytool >/dev/null 2>&1; then
  command -v docker >/dev/null 2>&1 || {
    echo "keytool is unavailable; load the offline TLS_KEYTOOL_IMAGE first" >&2
    exit 1
  }
  OUTPUT_DIR="$(cd "$(dirname "${OUTPUT}")" && pwd)"
  KEYTOOL=(docker run --rm --pull=never -v "${OUTPUT_DIR}:/work" "${TLS_KEYTOOL_IMAGE}" keytool)
  KEYSTORE="/work/$(basename "${TEMP_OUTPUT}")"
fi

"${KEYTOOL[@]}" \
  -genkeypair \
  -alias "${ALIAS}" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 3650 \
  -dname "CN=${CN}" \
  -ext "SAN=${SAN}" \
  -storetype PKCS12 \
  -keystore "${KEYSTORE}" \
  -storepass "${PASSWORD}" \
  -keypass "${KEY_PASSWORD}" \
  -noprompt
mv "${TEMP_OUTPUT}" "${OUTPUT}"
trap - EXIT
