#!/usr/bin/env bash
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
TEMP_OUTPUT="${OUTPUT}.tmp"

mkdir -p "$(dirname "${OUTPUT}")"
rm -f "${TEMP_OUTPUT}"
trap 'rm -f "${TEMP_OUTPUT}"' EXIT
keytool -genkeypair \
  -alias "${ALIAS}" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 3650 \
  -dname "CN=${CN}" \
  -ext "SAN=${SAN}" \
  -storetype PKCS12 \
  -keystore "${TEMP_OUTPUT}" \
  -storepass "${PASSWORD}" \
  -keypass "${KEY_PASSWORD}" \
  -noprompt
mv "${TEMP_OUTPUT}" "${OUTPUT}"
trap - EXIT
