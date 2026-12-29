# ADR-001: Framework Selection

## Status
Accepted

## Date
2026-12-23

## Context
VetAssistant is a 100% on-premise clinic LAN appliance requiring consent-gated PCM capture, local ASR/VAD, deterministic metric extraction, local LLM SOAP synthesis, RAM-only privacy, offline Docker profiles, and zero-auth LAN access. The stack preferences in `.prodready/define/constraints.md` fix Spring Boot 4.0.9 + Lombok 1.18.46 + Spring RestClient on Java 25 LTS with Virtual Threads, plus JTE 3.2.4 + HTMX 2.0.4 + vendored Alpine.js 3.14.x + Tailwind CSS 4 standalone CLI.

## Decision
We will use **Spring Boot 4.0.9 on Java 25 LTS** as the backend framework of the modular monolith, with Lombok 1.18.46 and Spring RestClient for synchronous local sidecar HTTP calls; JTE/HTMX/Alpine/Tailwind build-time CSS for browser-only LAN UI; embedded HTTPS/WSS on port 8443; ONNX Runtime 1.20.0 for Silero VAD v5 JNI; whisper.cpp and llama.cpp/Bielik sidecars externalized via `.env`/YAML.

Why:
- Fixed constitutional technical constraints and license boundaries (MIT/Apache-2.0/BSD only; AGPL-3.0 forbidden).
- Java 25 Virtual Threads allow readable blocking PCM/sidecar handling without reactive framework complexity.
- Spring Boot single deployable supports ArchUnit-enforced module boundaries and offline Docker appliance packaging.
- Embedded server TLS/WSS meets clinic LAN microphone capture requirements with PKCS12 bind-mount keystore and SAN generator.
- JTE/HTMX/vendored Alpine/Tailwind compiled static assets avoid Node/npm runtime on clinic hosts.

## Consequences

### Positive
- Single Spring Boot deployable supports bounded 3-room LAN appliance scale and offline packaging.
- Virtual threads keep PCM ingestion and synchronous sidecar orchestration simple while non-blocking WebSocket binary handling remains supported.
- Modular boundaries enforced via ArchUnit support future module split.
- Zero Node/npm runtime on clinic hosts; offline air-gapped deployment fits Docker bundle.

### Negative
- JVM process carries baseline memory overhead; host RAM budget requires heap bounds (`-Xms256m -Xmx1280m`) and bounded audio buffers (~173 MB total).
- Embedded server TLS PKCS12 bind-mount + SAN generator configuration adds deployment complexity.
- Blocking sidecar calls must respect profile ceilings and FIFO/swap coordination (rtx-cuda `--parallel 1`, rtx-hybrid `--parallel 2..3`, solo-vulkan sequential Whisper↔Bielik).

### Risks
- ONNX Runtime native JNI compatibility with glibc Eclipse Temurin 25 JRE: mitigate by fixing runtime version and running compatibility smoke tests; Alpine/musl variants may lack JNI support.
- Spring Boot 4.0.9/JTE 3.2.4 compatibility and version maturity: mitigate via locked versions and CI integration checks.
- TLS/WebSocket integration with port 8443 and HTTP :8080 redirect: mitigate via keystore bind-mount fallback, SAN generator validation, and startup smoke verification.

## Alternatives Considered
1. **Node.js/Next.js**: Rejected because backend stack is fixed by constraints; conflicts with zero-Node/npm runtime UI constraint and offline appliance packaging.
2. **Python FastAPI**: Rejected because stack is fixed; ONNX Runtime native compatibility relies on glibc Eclipse Temurin 25 JRE and Java 25 Virtual Threads.
3. **Quarkus/Go/Rust**: Rejected because constitution fixes Spring Boot 4.0.9 + Lombok + RestClient + JTE constraints and team stack preference.
