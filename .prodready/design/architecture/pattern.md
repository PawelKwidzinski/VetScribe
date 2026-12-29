# Architecture Pattern

## Selected Pattern: Modular Monolith

## Rationale
Based on:
- Deployment: 100% on-premise clinic LAN appliance; horizontal per-clinic appliance scaling; no cloud/VPS
- Scale: bounded per host — max 3 concurrent exam rooms, 15–30 consultations/day/room, recordings 10–15 min average, 30-min ring buffer cap per room, audio RAM ~173 MB for 3 rooms; spikes when 3 rooms finish simultaneously are handled by FIFO synthesis queue and bounded ASR queue
- Team: solo Fullstack/AI Engineer with Java/Spring/local AI/browser frontend skills; phased ProdReady roadmap; fixed stack

Modular Monolith was selected because:
- Enforces clean module boundaries via ArchUnit and forbids circular dependencies, prioritizing clinical robustness, compliance, privacy, and Fail-Safe correctness over shipping speed
- Matches bounded LAN appliance scale and zero-ops offline packaging as a single deployable Spring Boot app
- Lets a solo engineer build incrementally across sprints with low long-term rework while enabling future module split/scaling paths
- Avoids microservices operational overhead and serverless cold starts/vendor lock-in

## Structure

Browser-only Chrome/Edge LAN client over HTTPS/WSS 8443:
- JTE server-rendered screens; HTMX partial DOM swaps; vendored Alpine.js declarative UI state
- AudioWorkletNode 48 kHz Float32 PCM capture → secure WebSocket audio stream
- One multiplexed SSE stream per client

Spring Boot Modular Monolith modules:
- web — JTE controllers, HTMX endpoints, SSE multiplexer, clipboard export UI
- consent — consent clause v1.3 gate, consent withdrawal purge coordination, consent audit references
- audioingest — WebSocket binary PCM handlers, server resampling 48→16 kHz mono PCM16, isolated per-room volatile ring buffers (30-min cap)
- asrorchestration — Silero VAD v5 ONNX Runtime + spectral fallback, bounded producer-consumer queue, whisper.cpp sidecar orchestration, confidence gates, dedup preserving punctuation/decimals, race-free drain/trailing-tail flush
- notegeneration — llama.cpp/Bielik sidecar orchestration, FIFO synthesis queue, solo-vulkan swap-gate cleanup, role attribution, colloquial→clinical normalization
- metrics — deterministic species-conditioned Row 1/Row 2 extraction, Fail-Safe invariants, chip verification and manual edit protection
- dictionary — srw-vet-pl.csv ConcurrentHashMap catalog, diagnosis validation, grounded export codes
- session/rooms — room-scoped contexts (/rooms/1..3), isolated buffers/transcripts, volatile per-room tab lease, FIFO synthesis coordination
- privacy — RAM-only lifecycle, purge <1.0 s on approval/revocation/cancel, append-only anonymized audit.log
- config/tls — .env/YAML hardware presets/model config, TLS PKCS12 keystore bind-mount + SAN generator, offline bundle packaging

Sidecars:
- whisper.cpp — configurable models, threads, compute placement CPU/CUDA/Vulkan, --no-fallback
- Silero VAD v5 ONNX Runtime — utterance segmentation, spectral fallback
- llama.cpp / OpenAI-compatible Bielik sidecar — configurable GGUF models and inference parameters

Persisted disk output: append-only anonymized audit.log only.

## Key Decisions
- Single Spring Boot deployable; packages separated by modules; ArchUnit dependency rules enforce boundaries/no cycles
- Primary design complexity concentrated in audioingest + asrorchestration pipeline; secondary in session/rooms and offline packaging
- Java 25 Loom virtual threads for readable synchronous blocking PCM/AI sidecar handling via RestClient; thin web layer with minimal custom JS
- Volatile in-memory Records/DTOs; Database=NONE/ORM=NONE
- Privacy/purge lifecycle centralized in privacy module; consent gate independent of auth

## Future Considerations
- If central multi-appliance coordination ever becomes required, module boundaries support future splitting; current non-goals forbid cloud/central scaling
- Extend modules incrementally for v1.2+ features without circular dependencies
- Revisit module boundaries via ArchUnit only if scale/compliance model changes
