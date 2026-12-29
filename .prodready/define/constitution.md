# Constitution

## Non-Negotiables
- Consent-before-capture: nothing is recorded until the consent clause is displayed and oral consent explicitly confirmed; backend refuses capture without consent; consent withdrawal purge <1.0 s (GDPR/RODO Art. 7§3 & Art. 17)
- Fail-Safe numerical integrity: zero numerical hallucinations; unspoken/ambiguous/out-of-absolute values render `--`; within absolute but outside species norms amber `⚠`; LLM prohibited from guessing/hallucinating missing vitals; manual edits marked `✎` never overwritten by later ASR speech; ASR dedup preserves punctuation/decimal separators (38,6; 14,2)
- 100% on-premise & offline sovereignty: zero cloud dependencies, outbound telemetry, recurring API fees; full pipeline operates within clinic LAN during total internet outage
- Zero-persistence & GDPR/RODO Art. 17 compliance: raw audio PCM and working transcripts exist only in volatile RAM; purge latency strictly <1.0 s on approval, consent withdrawal, or cancellation; zero persistent audio/transcript files on disk; guaranteed LLM swap-gate VRAM cleanup on solo-vulkan failure/cancel/revocation
- Zero-ops appliance ergonomics & offline installability: zero software installs/drivers/daemons on Windows PMS workstation; zero Maven/JDK/internet on clinic hosts; prebuilt containers deployed air-gapped via offline bundle; browser-only Chrome/Edge LAN access at `https://vetscribe.lan:8443` or LAN IP; TLS; per-room single-session tab locking prevents concurrent LAN browsers silently overwriting/pausing active visit
- Mandatory Human-in-the-Loop authorization & edit integrity: clinician must visually inspect and explicitly approve SOAP before clipboard export enabled; manual/voice-dictated edits persist server-side and appear 1:1 in approved export; raw unverified LLM output never injected into external clinical software without human oversight
- VRAM & host RAM stability ceilings: solo-vulkan ≤1 heavy inference engine resident with guaranteed gate cleanup; rtx-cuda Whisper + configurable LLM ≤10.0 GB VRAM + ≥2.0 GB safety buffer, `--parallel 1` FIFO queue; rtx-hybrid Whisper AMD iGPU Vulkan + LLM RTX VRAM configurable `--parallel` slots; 8 GB host RAM budget, JVM heap -Xms256m -Xmx1280m, llama.cpp load-mode no host mlock pinning; 3-room audio ring RAM ≈173 MB total
- Dual-format clipboard standard: full-note export populates both text/html and text/plain simultaneously; per-section copy buttons write text/plain only without degrading full-note dual-MIME guarantee
- Append-only anonymized audit.log: technical/compliance timestamps only (consent granted/revoked, session start/stop, duration, purge verification, error codes); zero PII/clinical data (owner names, pet names, microchip IDs, transcript text) in logs
- Words-only recognition with speech priority: only clinician/owner human speech transcribed; non-speech (barking, doors, HVAC, silence) not classified, counted, logged as event, or surfaced in UI — produces no text; confidence gates silently discard non-speech; invented non-speech text violates Zero-Hallucination invariant; non-speech handling never pauses/interrupts/delays live transcript or Time-to-SOAP
- Consent withdrawal and defined exceptions: consent revocable anytime; withdrawal halts capture and purges buffers <1.0 s; pre-session mic self-test/room-noise calibration in transient RAM only; clinician-only post-visit dictation mode with `oralConsent=null`, audited CLINICIAN_NOTE_STARTED, `/ws/audio` locked, purge <1.0 s

## Explicit Non-Goals
- No local patient database or historical visit archive
- No autonomous clinical decision-making or treatment recommendations
- No patient/owner identity fields (no names, chart/visit number, contact info, microchip IDs)
- No animal-sound/non-speech classification
- No direct PMS API integration or write-back in v1.0 (clipboard only)
- No billing/invoicing/payment functionality
- No scheduling/appointment management
- No cloud sync or cloud storage
- Zero-auth architecture — no user accounts/admin/password/JWT/OAuth/roles
- No native mobile app or remote smartphone client
- No inline predictive ghost autocomplete in SOAP editors
- No voice biometrics or patient profiling
- No external document OCR/lab analysis in v1.0
- No dictaphone audio upload in v1.0
- No cooperative multi-device co-editing in v1.0
- No wireless foot pedal integration / multi-language UI / specialized worksheets in v1.0
- No persistent clinical export/file storage

## Technical Constraints
- Backend: Java 25 LTS with Virtual Threads, OpenJDK 25 Temurin/Eclipse glibc JRE (ONNX Runtime JNI compatibility), Spring Boot 4.0.9 + Lombok 1.18.46 + Spring RestClient; non-blocking WebSocket binary PCM handling; SRW/VeNom dictionary in ConcurrentHashMap (<0.5 ms)
- Frontend/UI: JTE 3.2.4 + HTMX 2.0.4 + vendored offline Alpine.js 3.14.x + build-time Tailwind CSS 4 standalone CLI (zero Node/npm runtime); browser-only Chrome/Edge LAN UI; consent→recording→review three-screen flow per room; up to 3 concurrent rooms; AudioWorkletNode; one multiplexed SSE EventSource per client; dual-MIME clipboard export
- Audio/VAD/ASR: AudioWorkletNode Float32 48 kHz / Int16 16 kHz PCM over secure WebSocket; gain trim 1.0×–8.0× step 0.5 default 4.0× persisted client-side; automatic room-noise calibration (~10 s; sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400); Silero VAD v5 via ONNX Runtime (onnxruntime 1.20.0, silero_vad.onnx, spectral fallback, 32 ms frames); VAD thresholds pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s; Whisper confidence gates no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4 (tunable against recall/phantom fixtures)
- Inference/licensing: whisper.cpp configurable models (`ggml-large-v3-turbo` or `ggml-voxmedic-turbo-q8_0` variants, threads, compute placement CPU/CUDA/Vulkan, timeouts, `--no-fallback`); llama.cpp / OpenAI-compatible sidecar configurable Bielik GGUF models (Bielik-11B-v3-Instruct-Q4_K_M RTX 12 GB or minitron-Bielik-7B-v3.0-Instruct-Q5_K_M iGPU; model path/alias, quantization, ctx-size, parallel, n-gpu-layers, load-mode, KV cache types, temperature, max tokens, JSON grammar) externalized via .env/YAML; permissive MIT/Apache-2.0/BSD licenses only; AGPL-3.0 strictly forbidden
- Containers/hardware profiles: Docker/Docker Compose presets all ship in v1.0 in delivery order rtx-hybrid (`compose.rtx-hybrid.yml`) first, solo-vulkan (`compose.yml`) second, rtx-cuda (`compose.rtx.yml`) last; air-gapped offline install via docker save/docker load + `--no-build` production compose, portable USB/setup bundle; bind-mounted TLS PKCS12 keystore `./certs/keystore.p12` with embedded classpath fallback + parameterized $SAN generator; RTX 3060 12 GB VRAM, 8 GB host RAM safety envelope, headless Fedora 44/45; JVM heap bounds; llama.cpp load-mode without host mlock
- TLS/auth: HTTPS/WSS on port 8443 with PKCS12 keystore; HTTP :8080 redirects to HTTPS; TLS enables browser `navigator.mediaDevices.getUserMedia` microphone capture over LAN/WSS; zero-auth LAN/WLAN perimeter isolation + volatile per-room single-session tab lease; no accounts/password/JWT/OAuth/admin user management
- Database/storage boundary: Database = NONE, ORM = NONE; volatile RAM records only (Java 25 Records/DTOs); schema.sql reference DDL contract only; `srw-vet-pl.csv` loaded in-memory; only persisted disk output append-only anonymized audit.log with no PII/clinical content
- Clinic integration: clipboard only (`Ctrl+V` into PMS — Klinika XP, Wet-System, Vetlink); dual-format export text/html + text/plain; per-section plain-text copy
- Assets: `assets/srw-vet-pl.csv` catalog loaded into ConcurrentHashMap; `assets/Baza Terminologii Weterynaryjnej dla ASR.txt` feeds Whisper prompt catalog and clinical ASR normalization; `assets/Gen-Wet_women+men_4_min.wav` and `assets/vetscribe-human-voice.wav` are fixtures (.dockerignore excludes raw WAVs from production runtime images); `assets/skryba-ui-mockup.html` approved UI reference (rejected bark filter, non-speech event panel, HTML-only copy, identity fields must not be re-implemented)

## Timeline & Resources
- Timeline: no fixed deadline; phased through ProdReady gates; 5–6 focused hours/day; 18-phase / 20-sprint roadmap through clinician-only post-visit dictation mode; milestones emerge from gate completion and hardware/clinic validation rather than calendar target
- Team: solo Fullstack/AI Engineer paired with Google Antigravity agents; no separate team for ops, UI, or clinical validation
- Constraints/blockers:
  - Broad scope phased across sprints; profile delivery order rtx-hybrid → solo-vulkan → rtx-cuda
  - Testing hardware: NVIDIA RTX GPU workstation (GMKtec K12 32 GB RAM + RTX 4070 Ti Super 16 GB VRAM), AMD Ryzen mini PC iGPU, USB conference microphone, local demo veterinary PMS for clipboard verification
  - Clinic hosts: headless Fedora 44/45, 8 GB host RAM, RTX 3060 12 GB VRAM; zero Maven/JDK/internet; prebuilt offline bundle required
  - Bind-mounted TLS keystore + parameterized SAN generator must work without rebuilding images
  - Whisper models, Bielik GGUF models, Silero VAD ONNX file/license setup; ONNX Runtime native compatibility with glibc Eclipse Temurin 25 JRE (Alpine/musl variants may lack JNI support)
  - ASR gate thresholds and calibration tuned against dialogue-recall/phantom-text fixtures to meet ≥99% recall and 0.0% phantom text
  - Hardware profile benchmarking/Time-to-SOAP budgets depend on RTX/CUDA and AMD/Vulkan environments; clinic pilot schedule not documented
  - CI gaps: lint + unit/integration only, no E2E/Docker build lane, no deploy workflow, `.prodready/verify/` absent
