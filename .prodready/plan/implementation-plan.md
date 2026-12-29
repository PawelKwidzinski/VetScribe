# Implementation Plan

## Overview

Project: VetAssistant — 100% on-premise offline clinic LAN appliance for consent-gated spoken triadic dialogue capture, local whisper.cpp ASR + Silero VAD v5 segmentation, deterministic species-conditioned Fail-Safe metric extraction, llama.cpp/Bielik SOAP synthesis, clinician approval, dual-format clipboard export into clinic PMS, and RAM-only privacy.

Pattern: Modular Monolith — single Spring Boot deployable with modules web, consent, audioingest, asrorchestration, notegeneration, metrics, dictionary, session/rooms, privacy, config/tls; sidecars whisper.cpp, Silero VAD v5 via ONNX Runtime, llama.cpp/Bielik OpenAI-compatible sidecar.

Stack: Java 25 LTS (Virtual Threads/Loom) + Spring Boot 4.0.9 + Lombok 1.18.46 + Spring RestClient; Database=NONE, ORM=NONE; JTE 3.2.4 + HTMX 2.0.4 + vendored Alpine.js 3.14.x + Tailwind CSS 4 standalone CLI; ONNX Runtime 1.20.0 + Silero VAD v5; whisper.cpp configurable models/placement `--no-fallback`; llama.cpp/Bielik GGUF sidecar; Docker Compose profiles rtx-hybrid -> solo-vulkan -> rtx-cuda; TLS HTTPS/WSS 8443 PKCS12 keystore bind-mount + SAN generator; Maven 3.9+, Spotless/Checkstyle, ArchUnit, JUnit Jupiter/AssertJ/Mockito, Testcontainers, Playwright Java.

Scope: 31 user stories across 5 epics (P0/P1), zero-auth LAN perimeter, RAM-only clinical state, append-only anonymized `audit.log`, offline air-gapped deployment.

## Phases / Sprints

### Sprint 1: Foundation (TASK-001 to TASK-008)
**Goal**: Project scaffolding, modular boundaries, config/TLS, volatile records, catalog/lexicon loaders, privacy/audit core.
- Maven Spring Boot 4.0.9 Java 25 LTS project scaffolding, ArchUnit module boundaries
- `.env`/YAML config loader + hardware profile presets
- TLS HTTPS/WSS 8443 PKCS12 bind-mount keystore + SAN generator + HTTP :8080 redirect (US-028)
- Privacy/audit core module: RAM purge helper, append-only anonymized audit writer
- Volatile Java 25 Records/DTOs for Session, TranscriptSegment, ClinicalMetric, SoapDraft, DiagnosisCatalogEntry, DiagnosisCodeEntry, AuditEvent, RoomContext, AudioRingBuffer, TabLease
- SRW/VeNom catalog loader `srw-vet-pl.csv` ConcurrentHashMap (<0.5 ms); lexicon/prompt loaders (species-ranges.yml, parameter-synonyms.yml, srw-synonyms.yml, symptom-lexicon.yml, asr-corrections.yml, whisper-prompts.yml fed by Baza Terminologii dla ASR)

### Sprint 2: Consent & Capture (TASK-009 to TASK-017)
**Goal**: Consent gate, species conditioning, withdrawal purge, mic gain/calibration, browser AudioWorklet capture/WSS pipeline, clinician-only exception.
- Consent clause v1.3 Screen 1 + registration/backend consent enforcement, WebSocket close code 4403
- Species tiles Pies/Kot/Inne + conditioned norms/prompt context
- Consent withdrawal halt capture/WS close/purge <1.0 s + RODO Art. 17 banner
- Gain trim 1.0x-8.0x step 0.5 default 4.0 localStorage + transient room-noise calibration ~10 s constants
- AudioWorkletNode Float32 48 kHz PCM secure WSS; server resampling 48->16 kHz mono PCM16 per-room ring buffer 30-min cap bounded queue; frames refused outside RECORDING/CONSENT_REVOKED
- Recording lifecycle Start/End/Cancel controls; cancel purge <1 s; End drains/flushes
- Clinician-only post-visit dictation session exception (AWAITING_APPROVAL, clinicianOnly=true, oralConsent=null, CLINICIAN_NOTE_STARTED audit, /ws/audio locked)

### Sprint 3: Transcription & SOAP Synthesis (TASK-018 to TASK-026)
**Goal**: Silero VAD v5, whisper.cpp incremental ASR, confidence gates/dedup, concurrency limiter/queue, race-free drain, llama.cpp/Bielik synthesis, FIFO/swap cleanup, role attribution/normalization.
- Silero VAD v5 ONNX Runtime integration + spectral fallback 32 ms frames thresholds pre-roll 250 ms/min-speech 300 ms/silence-flush 900 ms/max-segment 10 s
- whisper.cpp configurable models/threads/compute placement/timeouts `--no-fallback` + prompts/lexicons
- AsrConcurrencyLimiter max concurrent 1, bounded segment queue capacity 16, partial inference skipped/preempted when finalized queued
- Confidence gates no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4 silently discard non-speech (no transcript/events/logs/counters/UI state); dedup preserves punctuation/decimals; fixture tuning recall >=99%, phantom 0.0%
- Race-free drain/trailing-tail flush <=1.5 s on rtx-cuda, ASR RTF <=0.35 hybrid/solo; finalized transcript available for synthesis
- llama.cpp/Bielik sidecar orchestration configurable inference params/profile ceilings; FIFO coordination rtx-cuda `--parallel 1`, rtx-hybrid `--parallel 2..3`, solo-vulkan sequential Whisper<->Bielik swap cleanup completion/failure/cancel/revocation; regenerate re-runnable before approval; clinician-only regenerate 409 `CLINICIAN_NOTE_NO_TRANSCRIPT`
- Role attribution owner narratives->S, clinician findings->A/P; colloquial normalization concise professional 3rd-person prose grounded transcript; zero hallucination S/O

### Sprint 4: Fail-Safe Metric Extraction & Verification (TASK-027 to TASK-032)
**Goal**: Deterministic species-conditioned Row1/Row2 extraction, Fail-Safe invariants, chip verification/manual correction, custom params.
- Row1 metrics: weight kg/grams conversion, rectal temp °C, HR/pulse bpm, respiration /min, systolic BP Cat mmHg, pain score 0-10 Dog/Cat, behavior BAR/QAR/LAQ; decimal conservation 38,6/14,2
- Row2 extended metrics always visible: CRT s, mucous membranes, dehydration %, BCS/MCS 1-9, systolic BP Dog/Other, lymph nodes, heart auscultation Levine I-VI murmur grade, lung auscultation, abdomen, head & oral cavity, skin & coat; Other (rabbits/exotics) wide conservative bands; SpO2 excluded as crucial chip
- Fail-Safe invariants: missing/impossible/ambiguous/out-of-abs `--`, amber `⚠` out-of-species norms, manual edits marked `✎` never overwritten by later ASR, LLM prohibited from guessing missing vitals, zero numerical hallucination
- Metric chip UI Row1/Row2 species norm hints steppers/basic edit controls amber warnings; PUT metric edit endpoint server-side volatile persistence 1:1 approved export purge
- Vet-added custom parameter API + UI chip SpO2; RAM-only purge; no PII/clinical audit/disk; 1:1 export

### Sprint 5: Clinician Review, Dictation, Approval, Export & Diagnosis (TASK-033 to TASK-043)
**Goal**: Screen 3 review/edit, dictation controls, approval purge, dual clipboard export, diagnosis catalog/validation.
- Screen3 S/O/A/P panels/edit controls; PUT soap volatile persistence revisionCount/lastModifiedAt; approved lock 403 `SOAP_APPROVED_LOCKED`
- Dictation backend WebSocket `/ws/dictation` targeted S/O/A/P clip transient RAM Whisper transcription zero disk clinician-only; 403 approved lock, 503/504 sidecar errors; UI Nagraj + Right-Ctrl push-to-talk controls
- Approval endpoint explicit confirmed logs `NOTE_APPROVED`, creates approved export snapshot transient volatile RAM purges audio/transcript/metrics/SOAP buffers <1.0 s `RAM_PURGED_SUCCESS`; ApprovalControls export disabled until approval
- Export payload GET `/api/sessions/{sessionId}/export` html/plain/sectionPlain reflecting approved edits + SRW/VeNom codes; snapshot purged after delivery; export rejected unapproved `EXPORT_NOT_APPROVED`; UI ClipboardItem dual-MIME + per-section plain copy
- Diagnosis validation POST/GET diagnosis-codes validates catalog rejects unknown `DIAGNOSIS_CODE_UNKNOWN`, derived fields validated=true grounded export; catalog lookup endpoints; UI DiagnosisPanel minimal deterministic catalog lookup, suggestion/adjudication/search deferred v1.1

### Sprint 6: Privacy, Audit, Runtime Safety & Deployment Profiles (TASK-044 to TASK-058)
**Goal**: RAM-only lifecycle verification, audit endpoint, health/diagnostics endpoints, multi-room 3 rooms, tab lease, room dashboard, Docker hardware profiles delivery order, air-gapped offline bundle, browser-only UI integration.
- RAM-only lifecycle integration tests purge approval/revocation/cancel <1.0 s `RAM_PURGED_SUCCESS`; solo-vulkan swap cleanup completion/failure/cancel/revocation; only persisted disk audit.log no PII/clinical
- GET `/api/audit/logs` readable anonymized audit evidence fields eventId timestamp sessionId eventType durationSeconds purgeLatencyMs status consentClauseVersion; consent clause ref no PII
- GET `/api/health` sidecar status/profile visibility deployment smoke verification/profile status reported
- GET `/api/diagnostics/asr` counters/metrics partial isolated finalized RTF metrics status/runtime profile hardware
- Multi-room `/rooms/1..3` isolated buffers/transcripts/contexts FIFO coordination; memory ceilings per-room 57 MB each ~173 MB total, VAD state+queues <=15 MB, JVM heap `-Xms256m -Xmx1280m`
- Tab lease backend endpoints acquire/takeover/release volatile lease token atomic takeover no clobber active visit data/state; TabLeaseLockBanner UI
- Room dashboard Gabinet 1-3 occupancy/tab lease/session state routes `/rooms/{roomId}` zero-auth no login collapse localStorage
- Docker profiles delivery order rtx-hybrid (`compose.rtx-hybrid.yml`) first AMD iGPU Vulkan `/dev/dri` Whisper + RTX LLM parallel 2..3 drivers; solo-vulkan (`compose.yml`) second sequential Whisper<->Bielik swap <=1 heavy engine cleanup Time-to-SOAP <=70 s typical/<=120 s cap; rtx-cuda (`compose.rtx.yml`) last Whisper+LLM resident RTX12GB total <=10.0 GB + >=2.0 GB buffer parallel1 FIFO up to 3 finishes; profile orchestration config JVM heap llama load-mode no host mlock
- Air-gapped offline bundle docker save/load + `--no-build` compose + USB setup bundle zero Maven/JDK/internet during outage zero telemetry TLS keystore bind-mount SAN generator without rebuild
- Browser-only LAN UI integration `/rooms/{roomId}` consent->recording->review three screens Chrome/Edge URL https://vetscribe.lan:8443/LAN IP zero installs/drivers/daemons zero-auth no accounts/login consent gate independent deferred v1.1 features absent core controls present

## Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| ONNX Runtime JNI compatibility with glibc Eclipse Temurin 25 JRE | High | Lock JRE/version; compatibility smoke tests; avoid Alpine/musl variants |
| ASR gate thresholds/calibration failing recall >=99%, phantom 0.0% | High | Tune against Gen-Wet_women+men_4_min.wav and vetscribe-human-voice.wav fixtures; calibration tests |
| Hardware profile VRAM/RAM ceilings and solo-vulkan swap cleanup | High | Bounded ring buffers, ASR queue cap 16, FIFO coordination, swap cleanup hooks/tests, profile resource validation |
| RAM-only purge correctness/concurrency across approval/revocation/cancel | High | Centralized privacy module, deterministic purge verification, purgeLatencyMs audit evidence `RAM_PURGED_SUCCESS` |
| TLS keystore bind-mount SAN generator and WSS 8443 | Medium | PKCS12 classpath fallback, SAN generator validation, HTTPS/WSS startup smoke tests |
| Spring Boot 4.0.9/JTE compatibility and JVM heap limits | Medium | Lock versions, ArchUnit boundaries, CI lint/unit/integration checks, heap bounds tests |
| Solo engineer scope risk | Medium | Task sizing <4h, phased sprints, dependency graph, incremental commits |
| Mockup references deferred v1.1 features conflicting US-031 acceptance | Medium | Build core v1.0 controls only; verify deferred features absent in UI integration tests |

## Dependencies

External/Asset dependencies:
- [ ] Assets available: `assets/srw-vet-pl.csv`, `assets/Baza Terminologii Weterynaryjnej dla ASR.txt`, `assets/Gen-Wet_women+men_4_min.wav`, `assets/vetscribe-human-voice.wav`, `assets/skryba-ui-mockup.html`
- [ ] Models available (gitignored `models/`): `Bielik-11B-v3.2-Instruct.Q4_K_M.gguf`, `ggml-large-v3-turbo.bin`, `ggml-voxmedic-turbo-q8_0.bin`, `minitron-Bielik-7B-v3.0-Instruct-Q5_K_M.gguf`
- [ ] OpenJDK 25 Temurin/Eclipse glibc JRE; Maven 3.9+; Docker/Docker Compose; Silero VAD v5 ONNX file + `onnxruntime` 1.20.0; whisper.cpp and llama.cpp sidecars
- [ ] Permissive licenses only MIT/Apache-2.0/BSD; AGPL-3.0 forbidden
- [ ] Clinic hardware testing: GMKtec K12 16 GB host + RTX3060 12 GB, AMD Ryzen mini PC iGPU, USB conference mic, local demo PMS for clipboard verification; dev workstation GMKtec K12 32 GB + RTX4070 Ti Super 16 GB
- [ ] TLS PKCS12 keystore `./certs/keystore.p12` bind-mount + parameterized `$SAN` generator
- [ ] CI GitHub Actions for lint/unit/integration; Playwright Java E2E later build phase

