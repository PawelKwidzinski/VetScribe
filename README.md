# VetScribe

VetScribe is a local-only veterinary consultation appliance. Audio, transcripts, and drafts stay in volatile RAM; inference runs on the clinic LAN and no telemetry service is configured.

## Hardware profiles (delivery order)

| Order | Profile / Compose file | Compute and concurrency | Declared resource contract |
|---|---|---|---|
| 1 | `rtx-hybrid` / `compose.rtx-hybrid.yml` | Whisper on AMD iGPU Vulkan with `/dev/dri`; LLM on NVIDIA RTX; `--parallel 2..3` | 8192 MiB host RAM envelope; JVM `-Xms256m -Xmx1280m`; NVIDIA safety buffer at least 2048 MiB |
| 2 | `solo-vulkan` / `compose.yml` | AMD Ryzen iGPU Vulkan; sequential Whisper ↔ Bielik swap, at most one heavy engine resident | Cleanup on completion, failure, cancel, and revocation; Time-to-SOAP target 70 s and hard cap 120 s |
| 3 | `rtx-cuda` / `compose.rtx.yml` | Resident Whisper + LLM on RTX; FIFO `--parallel 1` for three room finishes | 12288 MiB device declaration, 10240 MiB total ceiling (10 GiB), and at least 2048 MiB (2 GiB) safety buffer |

All presets declare three 57,600,000-byte PCM buffers (172,800,000 bytes, approximately 173 MB total) and at most 15 MiB VAD/queue budget per room. The Java startup validator rejects profile placement, parallelism, heap, RAM, VRAM, room-budget, and host-mlock violations.

## Development and profile selection

Copy `.env.example` to `.env`, choose `VETASSISTANT_PROFILE`, and run the setup probe:

```bash
make probe-config       # Compose/configuration only; no GPU required
make probe              # also checks RAM and available AMD/NVIDIA devices
make profile-rtx-hybrid
make profile-solo-vulkan
make profile-rtx
```

The profile commands use the production override and `--no-build`; build the prebuilt images on a connected builder first. `make compose-config` validates all three presets with `compose.prod.yml`.

## Air-gapped USB installation

On a connected builder with Docker and the approved prebuilt application, Whisper, llama.cpp, and keytool images available:

```bash
make offline-bundle BUNDLE_DIR=/media/usb/vetscribe
```

The bundle contains `images/*.tar` archives made with `docker save`, the required models and runtime assets, all Compose presets, the no-build production override, setup scripts, and documentation. On the clinic host, copy the USB bundle and run:

```bash
bash scripts/install-offline-bundle.sh rtx-hybrid
```

The installer uses `docker load`, selects the profile, checks the local configuration, and starts with `docker compose ... up -d --no-build`. `compose.prod.yml` sets `pull_policy: never`. The clinic host needs Docker and Docker Compose only—no Maven, host JDK, Git, or internet connection. The SAN fallback uses the preloaded keytool image with `--pull=never`.

No outbound telemetry endpoint or agent is configured; `VETASSISTANT_TELEMETRY_ENABLED=false` and `OTEL_SDK_DISABLED=true` are defaults. Operation during a total internet outage still requires the complete image bundle and local models to be present.

## TLS without rebuilding

The application bind-mounts `./certs/keystore.p12` at `/app/certs/keystore.p12`. Regenerate it with a different hostname or LAN address without rebuilding the image:

```bash
SAN=dns:vetscribe.lan,ip:192.168.1.50 ./scripts/generate-san.sh
```

A host `keytool` is used when present. Otherwise the script runs the preloaded `TLS_KEYTOOL_IMAGE` container with `--pull=never`; the offline bundle includes that image.

## Driver and validation notes

See [DEPLOYMENT.md](DEPLOYMENT.md) for AMD Vulkan, NVIDIA CUDA/CDI/SELinux requirements and solo swap cleanup commands. The repository checks include static/configuration tests and Compose validation; they do **not** prove GPU performance, actual offline installation, or clinic-host behavior. Validate those on the target hardware before deployment.
