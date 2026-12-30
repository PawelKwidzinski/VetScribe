#!/bin/sh
# Run llama.cpp without host mlock pinning. This script is mounted into the sidecar;
# it does not build the application image or require a host JDK.
set -eu

mode="${BIELIK_LOAD_MODE:-no-mlock}"
case "$mode" in
  no-mlock)
    # Project configuration alias for llama.cpp's mmap mode.
    mode=mmap
    ;;
  mmap|none|auto|dio)
    ;;
  mlock|mmap+mlock)
    echo "host mlock pinning is forbidden by the VetScribe resource policy" >&2
    exit 2
    ;;
  *)
    echo "unsupported llama.cpp load mode: $mode" >&2
    exit 2
    ;;
esac

parallel="${BIELIK_PARALLEL:-2}"
profile="${VETASSISTANT_PROFILE:-rtx-hybrid}"
case "$profile:$parallel" in
  rtx-hybrid:2|rtx-hybrid:3|solo-vulkan:1|rtx-cuda:1)
    ;;
  *)
    echo "parallel $parallel is outside the $profile ceiling" >&2
    exit 2
    ;;
esac

exec llama-server \
  -m "${BIELIK_MODEL_PATH:-/app/models/Bielik-11B-v3.2-Instruct.Q4_K_M.gguf}" \
  --alias "${BIELIK_MODEL_ALIAS:-bielik-11b}" \
  --ctx-size "${BIELIK_CTX_SIZE:-4096}" \
  --parallel "$parallel" \
  --n-gpu-layers "${BIELIK_N_GPU_LAYERS:-12}" \
  --load-mode "$mode" \
  --cache-type-k f32 \
  --cache-type-v f32 \
  --host 0.0.0.0 \
  --port "${BIELIK_PORT:-8082}"
