# Tech Stack

## Core

| Layer | Technology | Rationale |
|-------|------------|-----------|
| Language | Java 25 LTS (Virtual Threads / Project Loom) | Readable blocking PCM/AI sidecar handling without reactive complexity |
| Runtime | OpenJDK 25 Temurin/Eclipse glibc JRE | ONNX Runtime JNI compatibility and stable clinic appliance runtime |
| Framework | Spring Boot 4.0.9 + Lombok 1.18.46 + Spring RestClient | Fixed backend stack; non-blocking WebSocket PCM handling and synchronous sidecar clients |
| Database | NONE | Strict zero-database architecture; RAM-only privacy and zero persistent clinical data |
| ORM | NONE | Volatile Java 25 Records/DTOs; schema.sql is reference DDL contract only |

## Frontend & UI

| Component | Technology | Rationale |
|-----------|------------|-----------|
| Templating | JTE 3.2.4 | Zero-latency server-side HTML rendering |
| Reactivity | HTMX 2.0.4 | Hypermedia partial DOM swaps |
| Client state | Vendored Alpine.js 3.14.x | Declarative UI state without Node/npm runtime |
| CSS | Tailwind CSS 4 build-time standalone CLI | Static minified app.css, offline zero-node runtime |
| Browser APIs | AudioWorkletNode, single multiplexed SSE EventSource, dual-MIME clipboard export | Hands-free capture and PMS-ready export |

## Infrastructure

| Component | Technology | Rationale |
|-----------|------------|-----------|
| Container | Docker/Docker Compose | Offline clinic appliance packaging and hardware presets |
| Profiles | rtx-hybrid → solo-vulkan → rtx-cuda (all ship v1.0) | Respect VRAM/RAM ceilings and delivery order |
| Reverse Proxy | None — Spring Boot embedded server HTTPS/WSS 8443 + HTTP 8080 redirect | Local TLS PKCS12 keystore bind-mount plus SAN generator |
| Offline deployment | docker save/docker load + --no-build compose + USB setup bundle | Zero Maven/JDK/internet on clinic hosts; LAN operation during outage |
| CI/CD | GitHub Actions | Initial lint + unit/integration; E2E/Docker build/deploy lanes planned in Build phase |
| Monitoring | Append-only audit.log via Logback/SLF4J async appenders; /api/health, /api/diagnostics/asr | No cloud telemetry/SaaS; anonymized technical-only auditable evidence |

## Local AI / Inference

| Component | Technology | Rationale |
|-----------|------------|-----------|
| Audio pipeline | AudioWorkletNode Float32 48 kHz → WSS → server resampling to 16 kHz mono PCM16 → volatile ring buffer | Lossless capture-to-RAM pipeline within latency ceilings |
| VAD | Silero VAD v5 via ONNX Runtime 1.20.0 + spectral fallback, 32 ms frames | Utterance segmentation, not non-speech classification |
| ASR sidecar | whisper.cpp configurable models (ggml-large-v3-turbo / ggml-voxmedic-turbo-q8_0 variants, CPU/CUDA/Vulkan placement, --no-fallback) | Local inference with tunable gates |
| LLM sidecar | llama.cpp / OpenAI-compatible sidecar with configurable Bielik GGUF models (Bielik-11B-Q4 RTX / minitron-Bielik-7B-Q5 iGPU) | Offline SOAP synthesis with profile-aware FIFO coordination |
| Licensing | MIT/Apache-2.0/BSD only; AGPL-3.0 forbidden | Compliance boundary |

## Development

| Tool | Purpose |
|------|---------|
| Maven 3.9+ | Build lifecycle |
| Spotless / Checkstyle | Formatting and linting |
| ArchUnit | Enforce module boundaries and forbid circular dependencies |
| JUnit Jupiter / AssertJ / Mockito | Unit and integration tests |
| Testcontainers | Container-backed integration verification where applicable |
| Playwright Java | Browser/E2E validation |
| Git hooks | Optional lightweight pre-commit hook for lint/test smoke checks |

## Versions

```json
{
  "java": "25 LTS",
  "jdk": "OpenJDK 25 Temurin/Eclipse glibc JRE",
  "springBoot": "4.0.9",
  "lombok": "1.18.46",
  "jte": "3.2.4",
  "htmx": "2.0.4",
  "alpine": "3.14.x",
  "tailwind": "4 standalone CLI",
  "onnxRuntime": "1.20.0",
  "sileroVad": "v5",
  "maven": "3.9+",
  "dockerProfiles": ["rtx-hybrid", "solo-vulkan", "rtx-cuda"]
}
```

## Authentication

- Strategy: Zero-auth LAN/WLAN perimeter isolation + volatile per-room single-session tab lease; consent gate independent
- Library: None — no accounts/password/JWT/OAuth/HTTP Basic
- Storage: volatile `leaseToken` in RoomContext/TabLease; no auth cookies; browser localStorage only for mic device ID, gain, theme

## Monitoring (Optional)

- Logging: append-only anonymized audit.log via Logback/SLF4J async appenders (technical fields only, no PII/clinical data)
- Error tracking: None — no cloud/SaaS/analytics
- Analytics: None
- Diagnostics: `/api/health` and `/api/diagnostics/asr`
