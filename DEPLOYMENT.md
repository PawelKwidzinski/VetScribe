# Deployment and clinic installation

## 1. Driver prerequisites

### AMD iGPU Vulkan (hybrid and solo-vulkan)

Install the AMD Vulkan/ICD driver supported by the clinic OS and expose `/dev/dri` to the Whisper container. The preset mounts `/dev/dri:/dev/dri` and sets `GGML_VULKAN=1`; the image must be built with Vulkan support. On SELinux systems, apply the appropriate container mount labels/permissions to the DRM devices. Verify the device and Vulkan ICD before starting the profile.

### NVIDIA RTX (hybrid and rtx-cuda)

Install the NVIDIA driver and CUDA runtime, NVIDIA Container Toolkit, and a CDI configuration for the GPU. The hybrid and RTX presets set `GGML_CUDA=1` for their NVIDIA workloads. On Fedora/RHEL SELinux, allow the container runtime to access `/dev/nvidia*` and the CDI spec; do not disable SELinux as a substitute for the required policy. The setup probe checks for `nvidia-smi` and a device reporting at least 12 GiB.

These are configuration requirements, not a claim that the drivers or GPUs have been tested by the repository's static tests.

## 2. Select a profile

```bash
cp .env.example .env
# Edit VETASSISTANT_PROFILE and TLS/model settings.
make probe-config
make probe
```

Delivery order is fixed: **rtx-hybrid → solo-vulkan → rtx-cuda**. The corresponding files are `compose.rtx-hybrid.yml`, `compose.yml`, and `compose.rtx.yml`. Unknown profile values are rejected by `scripts/profile-probe.sh`.

The JVM command in every preset and in the runner image is exactly:

```text
-Xms256m -Xmx1280m
```

The admission-control defaults are 8192 MiB host RAM, three 57,600,000-byte PCM buffers (172,800,000 bytes total), and 15 MiB VAD/queue per room. The optional resource variable names in `.env.example` use Spring Boot's system-environment form (dashes removed). RTX declarations use 12288 MiB device VRAM, a 10240 MiB ceiling, and a 2048 MiB safety buffer. `rtx-cuda` declares 4096 MiB for Whisper plus 6144 MiB for the LLM (10240 MiB total). `solo-vulkan` permits only one resident heavy engine.

## 3. Solo-Vulkan swap gate

Start the app and one engine, then swap explicitly:

```bash
scripts/inference-lifecycle.sh whisper
scripts/inference-lifecycle.sh bielik
```

Each start stops/removes the other engine before starting its replacement with `--no-build`. For foreground operation, `run whisper` or `run bielik` installs exit/signal cleanup. Terminal triggers are:

```bash
scripts/inference-lifecycle.sh complete
scripts/inference-lifecycle.sh failure
scripts/inference-lifecycle.sh cancel
scripts/inference-lifecycle.sh revocation
```

All triggers stop and remove both sidecars. The application/orchestration must invoke the matching trigger on each event; static tests do not prove that event integration. The preset declares the 70 s typical and 120 s hard Time-to-SOAP budgets. Actual latency and cleanup timing must be measured on the clinic appliance.

## 4. Build an offline USB bundle

Run this step only on a connected builder. Supply the approved prebuilt `vetassistant/whisper:latest` and `vetassistant/llama:latest` images (or override `WHISPER_IMAGE`/`BIELIK_IMAGE`) and then run:

```bash
scripts/build-offline-bundle.sh /media/usb/vetscribe
```

The script builds the application runner image, saves every required image with `docker save`, and copies the models, runtime text assets, Compose files, scripts, `.env.example`, and documentation. The archive manifest is `manifest.txt`.

On the clinic host, with no Maven, host JDK, Git, or internet required:

```bash
bash scripts/install-offline-bundle.sh rtx-cuda
```

The installer loads every archive with `docker load`, generates a keystore if one is absent, runs the profile probe, and starts the selected preset with `--no-build`. `compose.prod.yml` sets `pull_policy: never` for app, Whisper, Bielik, and the keytool image. Set `VETASSISTANT_CONFIG_ONLY=true` only when intentionally skipping hardware checks.

The bundle has no telemetry endpoint or agent configured. Keep the clinic network LAN-only and ensure all models and images are included before disconnecting the builder.

## 5. TLS SAN regeneration

The app uses the bind mount `./certs/keystore.p12:/app/certs/keystore.p12:ro`. To change SANs without rebuilding:

```bash
SAN=dns:vetscribe.lan,dns:localhost,ip:192.168.1.50 \
  ./scripts/generate-san.sh
```

`CN`, `TLS_KEYSTORE_PASSWORD`, `TLS_KEY_PASSWORD`, `TLS_KEY_ALIAS`, and `TLS_KEYTOOL_IMAGE` are parameterized. If host `keytool` is unavailable, the script uses the already loaded keytool image with `docker run --pull=never`; it never builds an application image or pulls from the internet.

## 6. Validation and limitations

```bash
make compose-config
mvn --batch-mode --no-transfer-progress test
```

Static/configuration tests and `docker compose config` do not exercise physical GPUs, driver/CDI/SELinux behavior, measured latency, or a complete air-gapped installation. Perform those checks on the target clinic host with the bundled images and models before go-live.
