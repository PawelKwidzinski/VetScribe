#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="v4.3.5"
CACHE_DIR="${ROOT_DIR}/.cache/tailwind"

case "$(uname -s)-$(uname -m)" in
  Linux-x86_64)
    ASSET="tailwindcss-linux-x64"
    EXPECTED_SHA256="e47695cee3f0d90623a91f3939b08bdee610eb5ad99340adff9d4145b284d6cc"
    ;;
  Linux-aarch64|Linux-arm64)
    ASSET="tailwindcss-linux-arm64"
    EXPECTED_SHA256="ffcd0d21dbd7c605dc12743ff0c0b47debc963c86b399674084c1c8f2c96ecad"
    ;;
  *)
    echo "Set TAILWIND_CLI to a Tailwind CSS ${VERSION} standalone executable for this platform." >&2
    exit 1
    ;;
esac

CLI="${TAILWIND_CLI:-${CACHE_DIR}/${ASSET}}"
if [[ ! -x "${CLI}" ]]; then
  mkdir -p "${CACHE_DIR}"
  DOWNLOAD="${CACHE_DIR}/${ASSET}.download"
  trap 'rm -f "${DOWNLOAD}"' EXIT
  curl --fail --location --silent --show-error \
    "https://github.com/tailwindlabs/tailwindcss/releases/download/${VERSION}/${ASSET}" \
    --output "${DOWNLOAD}"
  echo "${EXPECTED_SHA256}  ${DOWNLOAD}" | sha256sum --check --status
  mv "${DOWNLOAD}" "${CLI}"
  chmod +x "${CLI}"
  trap - EXIT
fi

"${CLI}" \
  --input "${ROOT_DIR}/src/main/resources/static/css/input.css" \
  --output "${ROOT_DIR}/src/main/resources/static/css/app.css" \
  --minify
