# Implementation Backlog

## Sprint 1: Foundation

### TASK-001: Project Scaffolding
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Initialize Maven Spring Boot 4.0.9 Java 25 LTS project with Lombok 1.18.46, JTE 3.2.4, HTMX 2.0.4, vendored Alpine.js 3.14.x, Tailwind CSS 4 standalone CLI build setup and base modular monolith package structure.

**Acceptance Criteria**:
- [x] Maven 3.9+ Spring Boot 4.0.9 project initialized with Java 25 LTS
- [x] Lombok 1.18.46 configured; JTE 3.2.4 templates + HTMX 2.0.4 + vendored Alpine.js 3.14.x + Tailwind 4 standalone CLI build setup
- [x] Base package structure stubbing modular monolith modules
- [x] Spotless/Checkstyle configured; project compiles via mvn

**Blocked by**: None
**Blocks**: TASK-002, TASK-003, TASK-004, TASK-009

---

### TASK-002: Modular Monolith Module Boundaries & ArchUnit Rules
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Define modular monolith package boundaries and enforce dependency rules/no circular dependencies via ArchUnit.

**Acceptance Criteria**:
- [x] packages for modules web, consent, audioingest, asrorchestration, notegeneration, metrics, dictionary, session/rooms, privacy, config/tls
- [x] ArchUnit dependency rules forbid circular dependencies and enforce module boundaries
- [x] ArchUnit tests pass

**Blocked by**: TASK-001
**Blocks**: TASK-005, TASK-006, TASK-009

---

### TASK-003: Configuration Loader & Hardware Profile Presets
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Externalize whisper.cpp/Bielik model paths, inference parameters, thresholds and hardware profile presets via `.env`/application.yml.

**Acceptance Criteria**:
- [x] `.env`/application.yml loader for whisper.cpp model variants threads compute CPU/CUDA/Vulkan timeouts `--no-fallback`
- [x] llama.cpp/Bielik GGUF model path/alias quantization ctx-size parallel n-gpu-layers load-mode KV cache types temperature max tokens JSON grammar externalized
- [x] profile presets rtx-hybrid/solo-vulkan/rtx-cuda env selection with validation tests

**Blocked by**: TASK-001
**Blocks**: TASK-004, TASK-005, TASK-007, TASK-008, TASK-018, TASK-019, TASK-022, TASK-046, TASK-047, TASK-048, TASK-053

---

### TASK-004: TLS HTTPS/WSS 8443, PKCS12 Keystore Bind-Mount & SAN Generator (US-028)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Configure embedded Spring Boot HTTPS/WSS port 8443 with bind-mounted PKCS12 keystore fallback, parameterized SAN generator and HTTP :8080 redirect enabling Chrome/Edge LAN `getUserMedia` microphone capture and encrypted WSS streaming.

**Acceptance Criteria**:
- [x] HTTPS/WSS on port 8443 configured with PKCS12 keystore bind-mount `./certs/keystore.p12` + embedded classpath fallback
- [x] Parameterized `$SAN` generator updates SAN without rebuilding app image
- [x] HTTP :8080 redirects to HTTPS :8443
- [x] TLS enables Chrome/Edge LAN browser `getUserMedia` microphone permission and encrypted WSS audio streaming; startup TLS smoke tests pass

**Blocked by**: TASK-001, TASK-003
**Blocks**: TASK-014, TASK-015, TASK-035, TASK-046, TASK-054, TASK-055, TASK-056, TASK-057, TASK-058

---

### TASK-005: Privacy & Audit Core Module
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement centralized privacy module with deterministic RAM purge helper and append-only anonymized `audit.log` writer via Logback/SLF4J async appenders using technical fields only.

**Acceptance Criteria**:
- [x] RAM purge helper clears session buffers deterministically and tracks purgeLatencyMs
- [x] append-only anonymized audit.log writer records eventId timestamp sessionId eventType durationSeconds purgeLatencyMs status consentClauseVersion
- [x] sanitized fields exclude owner names, pet names, microchip IDs, transcript text and clinical data
- [x] RAM_PURGED_SUCCESS audit evidence helper + unit tests

**Blocked by**: TASK-002, TASK-003
**Blocks**: TASK-010, TASK-012, TASK-016, TASK-017, TASK-026, TASK-030, TASK-032, TASK-033, TASK-039, TASK-041, TASK-044, TASK-045

---

### TASK-006: Volatile Java 25 Records/DTOs & Runtime Structures
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Define volatile Java 25 Records/DTOs for Session, TranscriptSegment, ClinicalMetric, SoapDraft, DiagnosisCatalogEntry, DiagnosisCodeEntry, AuditEvent, RoomContext, AudioRingBuffer and TabLease mirroring entities.md/schema.sql; Database=NONE, ORM=NONE.

**Acceptance Criteria**:
- [x] Session record fields sessionId UUID, roomId 1-3, species Dog/Cat/Other, consentState enum, consentClauseVersion nullable `v1.3`, consentTimestamp nullable, clinicianOnly, oralConsent nullable, recordingState enum, leaseToken nullable UUID, startedAt/endedAt nullable, isApproved
- [x] TranscriptSegment, ClinicalMetric, SoapDraft, DiagnosisCatalogEntry, DiagnosisCodeEntry, AuditEvent, RoomContext, AudioRingBuffer, TabLease records mirror entity fields/schema checks
- [x] No patient/owner identity fields; schema.sql remains reference DDL only; runtime state volatile RAM only

**Blocked by**: TASK-002
**Blocks**: TASK-007, TASK-010, TASK-011, TASK-015, TASK-022, TASK-027, TASK-028, TASK-029, TASK-030, TASK-032, TASK-033, TASK-037, TASK-038, TASK-039, TASK-045, TASK-048, TASK-050

---

### TASK-007: SRW/VeNom Catalog Loader (ConcurrentHashMap)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Load `assets/srw-vet-pl.csv` into ConcurrentHashMap keyed by `srwCode` (Kod_SRW) at boot with ~550+ entries and lookup <0.5 ms; SRW/VeNom catalog sole diagnosis source, ICD-10 unused.

**Acceptance Criteria**:
- [x] Boot loads srw-vet-pl.csv into ConcurrentHashMap keyed srwCode with ~550+ entries
- [x] Maps srwCode, category, officialPolishName, latinName, veNomCode, species, diagnosticStatus, estimatedPrevalence
- [x] Lookup <0.5 ms tested; ICD-10 unused; static non-PII catalog

**Blocked by**: TASK-003, TASK-006
**Blocks**: TASK-037, TASK-038

---

### TASK-008: Lexicon & ASR Prompt Loaders
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Load clinical lexicon YAMLs (`species-ranges.yml`, `parameter-synonyms.yml`, `srw-synonyms.yml`, `symptom-lexicon.yml`, `asr-corrections.yml`, `whisper-prompts.yml`) fed by `assets/Baza Terminologii Weterynaryjnej dla ASR.txt` for species-conditioned norms and veterinary terminology transcription accuracy.

**Acceptance Criteria**:
- [x] species-ranges.yml, parameter-synonyms.yml, srw-synonyms.yml, symptom-lexicon.yml, asr-corrections.yml, whisper-prompts.yml loaders present
- [x] whisper-prompts.yml fed by assets/Baza Terminologii Weterynaryjnej dla ASR.txt
- [x] read-only lookup maps for ASR normalization and metric extraction species norms; Other wide conservative bands supported

**Blocked by**: TASK-003
**Blocks**: TASK-011, TASK-019, TASK-027, TASK-028

---

## Sprint 2: Consent & Capture

### TASK-009: Consent Clause v1.3 Screen 1 UI + GET /api/consent/clause (US-001 part 1)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Screen 1 consent clause card displays Polish clause v1.3 with GDPR/RODO citations; checkbox gate disables Start recording; GET `/api/consent/clause` returns clause contract.

**Acceptance Criteria**:
- [x] Screen 1 displays consent clause v1.3 with GDPR/RODO Art. 13, Art. 9(2)(h), Art. 7§3 citations
- [x] GET `/api/consent/clause` returns version `v1.3`, text and citations
- [x] Consent checkbox unchecked disables Start recording button

**Blocked by**: TASK-001, TASK-002
**Blocks**: TASK-010, TASK-011, TASK-013, TASK-058

---

### TASK-010: Consent Registration Endpoint & Server Consent Enforcement (US-001 part 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement session creation POST `/api/sessions`, GET `/api/sessions/{sessionId}`, consent registration POST `/api/sessions/{sessionId}/consent` with clause v1.3 validation, volatile consent storage, consent audit entry without PII, and backend transition/WS consent refusal.

**Acceptance Criteria**:
- [x] POST `/api/sessions` creates volatile session in AWAITING_CONSENT with roomId/species
- [x] POST consent validates clause v1.3 and stores CONSENT_GRANTED consentTimestamp/clauseVersion volatile only; consent audit references clause version without PII
- [x] GET `/api/sessions/{sessionId}` returns volatile session status
- [x] Backend rejects transitions out of AWAITING_CONSENT; audio frames without consent refused with WebSocket close code 4403

**Blocked by**: TASK-005, TASK-006, TASK-009
**Blocks**: TASK-011, TASK-012, TASK-014, TASK-015, TASK-016, TASK-017, TASK-048, TASK-050

---

### TASK-011: Species Tile Group UI + PUT Species Conditioning Endpoint (US-002)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Build Screen 1 Polish species tiles Pies/Kot/Inne and PUT `/api/sessions/{sessionId}/species` endpoint conditioning norms/prompt context to Dog/Cat/Other; rabbits/exotics under Other use wide conservative bands.

**Acceptance Criteria**:
- [x] Screen 1 renders Polish species tiles Pies/Kot/Inne with active state and aria-pressed
- [x] PUT `/api/sessions/{sessionId}/species` applies Dog/Cat/Other selection to volatile session state
- [x] species norms from species-ranges.yml and species prompt context conditioned to selected species boundaries; Other wide conservative bands

**Blocked by**: TASK-006, TASK-008, TASK-009, TASK-010
**Blocks**: TASK-027, TASK-028, TASK-058

---

### TASK-012: Consent Withdrawal & Immediate Purge + Banner/Audit (US-003)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement POST `/api/sessions/{sessionId}/consent/revoke`: halt capture, close WebSocket, set consentState CONSENT_REVOKED, purge audio/transcript RAM buffers <1.0 s, Screen 1 confirmation banner citing RODO Art. 17, refuse frames in CONSENT_REVOKED, audit RAM_PURGED_SUCCESS purgeLatencyMs <1.0 with no PII/clinical content.

**Acceptance Criteria**:
- [x] Withdrawal endpoint halts capture, closes WebSocket, session consentState CONSENT_REVOKED
- [x] All audio/transcript buffers purged <1.0 s; Screen 1 returns confirmation banner citing RODO Art. 17
- [x] Audio frames refused in CONSENT_REVOKED; audit.log records RAM_PURGED_SUCCESS with purgeLatencyMs <1.0 and no PII/clinical content

**Blocked by**: TASK-005, TASK-010, TASK-014, TASK-015
**Blocks**: TASK-017, TASK-044, TASK-045

---

### TASK-013: Mic Gain Trim & Room-Noise Calibration (US-004)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement Screen 1 mic preflight gain trim 1.0x–8.0x step 0.5 default 4.0x persisted client-side localStorage applied to capture; automatic room-noise calibration ~10 s transient RAM using sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400, manual override.

**Acceptance Criteria**:
- [x] Gain trim configurable 1.0x–8.0x step 0.5 default 4.0x persisted client-side localStorage and applied to audio capture
- [x] Room-noise calibration runs ~10 s with constants 10/6/40/2.0/400 ms using transient RAM only, released when dialog closes; manual override supported
- [x] Calibration data never buffered, transcribed, persisted or transmitted; consent-before-capture not violated

**Blocked by**: TASK-009
**Blocks**: TASK-014, TASK-058

---

### TASK-014: Browser AudioWorkletNode Float32 48 kHz Capture + Secure WSS Stream (US-005 part 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement browser AudioWorkletNode Float32 48 kHz PCM capture with gain trim applied, streaming binary PCM over secure WebSocket to backend, exposing Start/End/Cancel lifecycle hooks.

**Acceptance Criteria**:
- [x] AudioWorkletNode captures Float32 48 kHz PCM in browser with gain trim applied
- [x] Binary PCM streams over secure WebSocket port 8443
- [x] Capture lifecycle supports Start/End/Cancel hook wiring to backend endpoints

**Blocked by**: TASK-004, TASK-010, TASK-013
**Blocks**: TASK-012, TASK-015, TASK-016

---

### TASK-015: Backend WebSocket PCM Ingestion, Resampling & Per-Room Ring Buffer (US-005 part 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement `/ws/audio` binary PCM handler: downsample Float32 48 kHz PCM to 16 kHz mono PCM16 into isolated per-room volatile ring buffers (30-min cap) and bounded producer-consumer queue; enforce consent-before-capture and recording-state refusal.

**Acceptance Criteria**:
- [x] `/ws/audio` accepts binary Float32 48 kHz PCM frames and downsamples server-side to 16 kHz mono PCM16
- [x] Isolated per-room volatile ring buffer 30-min cap (~57 MB max per room) and producer-consumer queue
- [x] Frames refused without consent with WebSocket close code 4403; ingestion refused outside RECORDING or in CONSENT_REVOKED

**Blocked by**: TASK-004, TASK-006, TASK-010, TASK-014
**Blocks**: TASK-012, TASK-016, TASK-017, TASK-018, TASK-048

---

### TASK-016: Recording Lifecycle UI Controls Start/End/Cancel + Cancel Purge (US-005 lifecycle part)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement Screen 2 recording cockpit controls Start/End/Cancel and recording state badge; Cancel stops capture and purges RAM buffers <1.0 s; End wires backend lifecycle endpoint for race-free drain/flush before stopping capture.

**Acceptance Criteria**:
- [x] Screen 2 recording cockpit controls Start, End Consultation and Cancel with recording state badge; Start enabled after consent registered
- [x] Cancel stops capture and purges audio/transcript/metrics/SOAP RAM buffers <1.0 s; RAM_PURGED_SUCCESS logged
- [x] Frames arriving outside RECORDING or in CONSENT_REVOKED refused; End control wired to backend drain/flush lifecycle endpoint

**Blocked by**: TASK-005, TASK-010, TASK-014, TASK-015
**Blocks**: TASK-025, TASK-044, TASK-058

---

### TASK-017: Clinician-Only Post-Visit Dictation Exception (US-006)
**Priority**: P1 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement POST `/api/sessions/clinician-note` creating a new AWAITING_APPROVAL session with clinicianOnly=true, oralConsent=null, consentState CONSENT_REVOKED, audited CLINICIAN_NOTE_STARTED, `/ws/audio` locked; consent-before-capture remains intact for owner-audio ingestion; clinician-only regeneration no transcript guard and transient RAM dictation lifecycle; UI clinician-only button on revocation banner.

**Acceptance Criteria**:
- [x] POST `/api/sessions/clinician-note` creates new AWAITING_APPROVAL session clinicianOnly=true oralConsent=null consentState CONSENT_REVOKED
- [x] CLINICIAN_NOTE_STARTED audited; `/ws/audio` locked; consent-before-capture enforcement remains intact for owner-audio WebSocket ingestion
- [x] Clinician-only mode supports regeneration rejection 409 CLINICIAN_NOTE_NO_TRANSCRIPT when no transcript; dictation clip processed in transient RAM zero disk persistence; approval/export/purge <1.0 s

**Blocked by**: TASK-005, TASK-010, TASK-012, TASK-015
**Blocks**: TASK-026, TASK-035, TASK-045

---

## Sprint 3: Transcription & SOAP Synthesis

### TASK-018: Silero VAD v5 ONNX Runtime Integration + Spectral Fallback (US-007 part 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Integrate Silero VAD v5 via ONNX Runtime 1.20.0 (`silero_vad.onnx`, 32 ms frames) with spectral fallback; segment speech utterances using pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s from per-room ring buffer queue.

**Acceptance Criteria**:
- [x] Silero VAD v5 via ONNX Runtime 1.20.0 `silero_vad.onnx` with 32 ms frames + spectral fallback
- [x] Utterance segmentation thresholds pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s
- [x] VAD consumes per-room ring buffer queue and emits speech segments for incremental ASR

**Blocked by**: TASK-003, TASK-015
**Blocks**: TASK-019, TASK-020, TASK-025, TASK-046

---

### TASK-019: whisper.cpp Sidecar Orchestration + Prompts/Lexicons (US-007 part 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Orchestrate whisper.cpp ASR sidecar with configurable model variants, threads, compute placement CPU/CUDA/Vulkan, timeouts and `--no-fallback` via `.env`/YAML; apply whisper prompts from terminology asset and ASR correction lexicons for veterinary terminology accuracy; store incremental transcript segments volatile RAM ordered.

**Acceptance Criteria**:
- [x] whisper.cpp sidecar orchestration supports configurable model variants (`ggml-large-v3-turbo`/`ggml-voxmedic-turbo-q8_0`), threads, CPU/CUDA/Vulkan placement, timeouts, `--no-fallback`
- [x] whisper-prompts.yml fed by `assets/Baza Terminologii Weterynaryjnej dla ASR.txt` and `asr-corrections.yml` lexicons improve veterinary terminology transcription
- [x] Incremental ASR converts VAD speech segments to ordered transcript segments stored volatile RAM

**Blocked by**: TASK-003, TASK-008, TASK-018
**Blocks**: TASK-020, TASK-021, TASK-025, TASK-035, TASK-046, TASK-047, TASK-054, TASK-055, TASK-056

---

### TASK-020: AsrConcurrencyLimiter, Bounded Queue & Partial Preemption (US-007 part 3)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Implement AsrConcurrencyLimiter default max concurrent requests 1 and bounded segment queue capacity 16; partial transcript inference skipped/preempted when finalized inference is queued.

**Acceptance Criteria**:
- [x] AsrConcurrencyLimiter default max concurrent requests 1
- [x] Bounded segment queue capacity 16 respected
- [x] Partial transcript inference skipped/preempted when finalized inference queued; queue processing respects bounded capacity

**Blocked by**: TASK-018, TASK-019
**Blocks**: TASK-021, TASK-025, TASK-047

---

### TASK-021: Whisper Confidence Gates, Words-Only Dedup & Fixture Tuning (US-008)
**Priority**: P0 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: Models, audio fixtures, and CUDA sidecars are available. Real calibration still requires the dialogue reference transcript at assets/Gen-Wet_women+men_4_min.wav.txt and confirmation of the phantom fixture role.

**Description**:
Implement Whisper confidence gates (no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4) silently discarding non-speech hypotheses and words-only dedup preserving punctuation/decimals; tune gates/calibration against dialogue fixtures for recall >=99%, phantom 0.0%.

**Acceptance Criteria**:
- [x] Confidence gates no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4 silently discard non-speech hypotheses with no transcript, events, counters, logs or UI state
- [x] Deduplication removes duplicate transcript hypotheses while preserving punctuation and decimal separators (38,6; 14,2)
- [ ] Tuning against `assets/Gen-Wet_women+men_4_min.wav` and `assets/vetscribe-human-voice.wav` yields Dialogue Word Recall >=99% and Phantom Text Rate 0.0%; non-speech handling never pauses/interrupts/delays live transcript or Time-to-SOAP

**Blocked by**: TASK-019, TASK-020
**Blocks**: TASK-022, TASK-023, TASK-025, TASK-027, TASK-028, TASK-029, TASK-035

---

### TASK-022: llama.cpp/Bielik Sidecar Orchestration & Configurable Inference Parameters (US-010 part 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Orchestrate llama.cpp/Bielik OpenAI-compatible sidecar with configurable GGUF models/inference parameters externalized via `.env`/YAML, respecting profile ceilings; synthesis runs strictly after recording ends and stores S/O/A/P draft volatile RAM only.

**Acceptance Criteria**:
- [x] llama.cpp/Bielik OpenAI-compatible sidecar orchestration with configurable GGUF model path/alias, quantization, ctx-size, parallel, n-gpu-layers, load-mode, KV cache types, temperature, max tokens, JSON grammar
- [x] Synthesis runs strictly after recording ends producing S/O/A/P sections stored only in volatile RAM
- [x] Inference parameters respect profile ceilings; raw unverified LLM output never injected into PMS until clinician approval

**Blocked by**: TASK-003, TASK-006, TASK-021
**Blocks**: TASK-023, TASK-024, TASK-025, TASK-029, TASK-046, TASK-054, TASK-055, TASK-056

---

### TASK-023: Role Attribution, Colloquial-to-Clinical Normalization & Zero Hallucination in S/O (US-011)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Resolve role attribution from chaotic triadic single transcript stream (owner narratives->Section S, clinician diagnostic findings->Sections A/P); normalize colloquial owner narratives into concise professional 3rd-person clinical prose grounded only in transcript; enforce Zero-Hallucination Rate in S/O = 0.0%.

**Acceptance Criteria**:
- [x] Role attribution resolves owner narratives to Section S, clinician diagnostic findings to Sections A/P
- [x] Colloquial owner narratives normalized into concise professional 3rd-person clinical prose grounded only transcript content
- [x] No facts invented outside transcript; Zero-Hallucination Rate in S/O = 0.0% fixture tests

**Blocked by**: TASK-021, TASK-022
**Blocks**: TASK-025, TASK-026

---

### TASK-024: FIFO Synthesis Coordination & Solo-Vulkan Swap-Gate Cleanup (US-010 part 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement profile-aware FIFO synthesis coordination: rtx-cuda `--parallel 1` FIFO queue, rtx-hybrid configurable `--parallel 2..3` slots, solo-vulkan sequential Whisper<->Bielik swap gate with guaranteed VRAM cleanup on completion/failure/cancel/revocation; raw draft stored volatile RAM.

**Acceptance Criteria**:
- [x] FIFO synthesis coordination on rtx-cuda `--parallel 1` queue; rtx-hybrid configurable `--parallel 2..3` slots; solo-vulkan sequential Whisper<->Bielik swap gate
- [x] Solo-vulkan swap-gate VRAM cleanup guaranteed on completion, failure, cancellation or consent revocation
- [x] Synthesis respects profile ceilings; draft stored volatile RAM only; raw unverified output not injected PMS before approval

**Blocked by**: TASK-022
**Blocks**: TASK-025, TASK-026, TASK-044, TASK-048, TASK-049, TASK-053, TASK-055, TASK-056

---

### TASK-025: Race-Free End-of-Visit Drain/Trailing-Tail Flush & Recording End Endpoint Integration (US-009)
**Priority**: P0 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: RTX drain/RTF integration validation passes (408 ms drain, 0.0152 RTF). Final unblock depends on TASK-021 calibration and hybrid/solo-vulkan validation.

**Description**:
Implement backend drain/flush of pending queued VAD segments and trailing speech tail race-free before stopping capture at consultation end; integrate POST `/api/sessions/{sessionId}/recording/end` drain then post-recording SOAP synthesis storing draft volatile RAM; wire Screen 2 End control.

**Acceptance Criteria**:
- [x] Backend drains pending queued VAD segments and trailing speech tail race-free before stopping capture
- [ ] Drain completes ≤1.5 s on rtx-cuda and ASR RTF ≤0.35 on rtx-hybrid/solo-vulkan; finalized transcript available for synthesis with no trailing speech loss
- [x] POST `/api/sessions/{sessionId}/recording/end` integrates drain, synthesis orchestration and FIFO coordination and stores S/O/A/P draft in volatile RAM; Screen 2 End control wired

**Blocked by**: TASK-016, TASK-018, TASK-019, TASK-020, TASK-021, TASK-022, TASK-023, TASK-024
**Blocks**: TASK-026, TASK-027, TASK-028, TASK-030, TASK-033, TASK-039, TASK-047, TASK-049

---

### TASK-026: SOAP Regeneration Endpoint with Clinician-Only Guard (US-010/US-006/US-017)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Implement POST `/api/sessions/{sessionId}/soap/regenerate` re-runnable before clinician approval producing updated S/O/A/P draft volatile RAM; enforce clinician-only session no transcript rejection 409 CLINICIAN_NOTE_NO_TRANSCRIPT and approved lock 403 SOAP_APPROVED_LOCKED for edit/dictation/regeneration attempts after approval.

**Acceptance Criteria**:
- [x] POST `/api/sessions/{sessionId}/soap/regenerate` re-runs llama.cpp/Bielik synthesis before approval and stores updated draft volatile RAM; FIFO coordination and solo-vulkan swap cleanup respected
- [x] Clinician-only session with no transcript returns 409 CLINICIAN_NOTE_NO_TRANSCRIPT
- [x] Approved SOAP blocks edit/dictation/regeneration attempts with 403 SOAP_APPROVED_LOCKED

**Blocked by**: TASK-005, TASK-017, TASK-023, TASK-024, TASK-025
**Blocks**: TASK-033

---

## Sprint 4: Fail-Safe Metric Extraction & Verification

### TASK-027: Deterministic Species-Conditioned Row 1 Metric Extraction & Decimal Conservation (US-012 part 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement deterministic species-conditioned extraction of Row 1 Basic metrics from finalized transcript using species norms/parameter synonyms; preserve Polish comma decimals without numeric/decimal shift errors.

**Acceptance Criteria**:
- [x] Row 1 metrics extracted: body weight kg with grams converted, rectal temp °C, HR/pulse bpm, respiration rate /min, systolic BP mmHg for Cat, pain score 0-10 Dog/Cat, behavior BAR/QAR/LAQ
- [x] Species norms from `species-ranges.yml` and `parameter-synonyms.yml` conditioning Dog/Cat; rabbits/exotics under Other use wide conservative review bands; deterministic parsing not LLM guessing
- [x] Decimal separators preserved without numeric or decimal shift errors (38,6; 14,2)

**Blocked by**: TASK-006, TASK-008, TASK-011, TASK-021, TASK-025
**Blocks**: TASK-028, TASK-029, TASK-030

---

### TASK-028: Deterministic Species-Conditioned Row 2 Extended Metric Extraction (US-012 part 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement deterministic species-conditioned extraction of Row 2 Extended metrics always visible in chip verification; condition Dog/Cat norms, use wide conservative bands for rabbits/exotics under Other, exclude SpO2 from crucial chip set.

**Acceptance Criteria**:
- [x] Row 2 extended metrics extracted and always visible: CRT s, mucous membranes, dehydration %, BCS 1-9, MCS 1-9, systolic BP mmHg Dog/Other, lymph nodes, heart auscultation Levine I-VI murmur grade ("Serce"), lung auscultation, abdomen, head & oral cavity, skin & coat
- [x] Species norms Dog/Cat conditioning; rabbits/exotics under Other use wide conservative review bands; deterministic parsing preserves decimal separators without numeric/decimal shift errors
- [x] SpO2 deliberately excluded as crucial chip; available only as custom parameter chip

**Blocked by**: TASK-006, TASK-008, TASK-011, TASK-021, TASK-025, TASK-027
**Blocks**: TASK-029, TASK-030

---

### TASK-029: Fail-Safe Invariants & Edit Protection (US-013)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement Fail-Safe invariant evaluation: missing/impossible/ambiguous values render `--`, out-of-species norms amber `⚠`, manual edits marked `✎` never overwritten by later ASR; prohibit LLM guessing missing vitals and preserve decimal punctuation for extraction.

**Acceptance Criteria**:
- [x] Unspoken, ambiguous or out-of-absolute-bound metric values render as `--`
- [x] Values within absolute bounds but outside species physiological norms render amber review `⚠`
- [x] Clinician manually edited metric is marked `✎` and never overwritten by later ASR speech
- [x] LLM prohibited from guessing/hallucinating missing vitals with zero numerical hallucinations; ASR dedup preserves punctuation and decimal separators (38,6; 14,2) for extraction

**Blocked by**: TASK-006, TASK-021, TASK-022, TASK-027, TASK-028
**Blocks**: TASK-030

---

### TASK-030: Metrics GET/PUT Backend Endpoint & Manual Correction Persistence (US-014 backend)
**Priority**: P0 | **Estimate**: 2h | **Status**: Done

**Description**:
Implement GET `/api/sessions/{sessionId}/metrics` returning Row 1/Row 2 ClinicalMetric chips and PUT `/api/sessions/{sessionId}/metrics/{metricId}` basic manual correction persisted server-side volatile RAM with edit mark protection and approved lock.

**Acceptance Criteria**:
- [x] GET metrics endpoint returns Row 1/Row 2 extracted ClinicalMetric chips with species norm hints, amber warnings and missing/impossible `--` in volatile RAM
- [x] PUT metric edit endpoint applies manual correction `valueText`, persists server-side volatile RAM with manuallyEdited=true, editMark `✎`, source MANUAL; recomputes status and amberWarning; protected from ASR overwrite
- [x] Edited metric appears 1:1 in approved note and clipboard export; chip edits exist volatile RAM and purge <1.0 s on approval/revocation/cancel; approved session returns 403 SOAP_APPROVED_LOCKED

**Blocked by**: TASK-005, TASK-006, TASK-025, TASK-027, TASK-028, TASK-029
**Blocks**: TASK-031, TASK-032, TASK-039, TASK-041

---

### TASK-031: Metric Chip Group UI Row 1/Row 2 Verification & Basic Manual Correction (US-014 UI)
**Priority**: P0 | **Estimate**: 3h | **Status**: Done

**Description**:
Build MetricChipGroup UI components for Row 1 Basic and Row 2 Extended chips always visible with species norm hints, steppers/basic edit controls, amber `⚠` warnings, `--` empty state, edit mark `✎` protection and manual correction posting to metric edit backend.

**Acceptance Criteria**:
- [x] Metric chip groups Row 1 Basic and Row 2 Extended always visible with species norm hints, steppers/basic controls and amber `⚠` warnings
- [x] Basic manual correction UI persists via metric edit backend server-side volatile RAM and appears 1:1 in approved note/clipboard export; edit marked `✎` protected
- [x] Chip edits exist volatile RAM only; purge <1.0 s on approval/revocation/cancel

**Blocked by**: TASK-030
**Blocks**: TASK-032, TASK-034

---

### TASK-032: Vet-Added Custom Parameter API & UI Chip (US-015)
**Priority**: P1 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement POST `/api/sessions/{sessionId}/metrics/custom` accepting vet-added custom parameters (e.g. SpO2) as custom chips with custom=true/source=CUSTOM; UI custom chip displays and persists volatile RAM; content available 1:1 for approved note/clipboard export; zero PII/clinical audit.log/disk.

**Acceptance Criteria**:
- [x] POST `/api/sessions/{sessionId}/metrics/custom` accepts custom parameter chip (e.g. SpO2) with custom=true and source=CUSTOM
- [x] Custom parameter chip UI displays value and persists volatile RAM; content available 1:1 in approved note and clipboard export
- [x] Custom parameter data processed volatile RAM only and purged <1.0 s on approval/revocation/cancel; no PII/clinical content written to audit.log or disk

**Blocked by**: TASK-005, TASK-006, TASK-030, TASK-031
**Blocks**: TASK-034, TASK-039, TASK-041

---

## Sprint 5: Clinician Review, Dictation, Approval, Export & Diagnosis

### TASK-033: SOAP GET/PUT Backend Endpoints & Clinician Edit Persistence (US-016 backend)
**Priority**: P0 | **Estimate**: 2h | **Status**: Blocked
**Blocked reason**: TASK-025 is blocked on hardware drain/sidecar validation; complete the recording-end lifecycle before SOAP edit persistence.

**Description**:
Implement GET `/api/sessions/{sessionId}/soap` returning synthesized draft from volatile RAM and PUT `/api/sessions/{sessionId}/soap` applying clinician edits to S/O/A/P sections with revisionCount/lastModifiedAt persistence and approved lock.

**Acceptance Criteria**:
- [ ] GET soap endpoint returns synthesized S/O/A/P draft from volatile RAM
- [ ] PUT soap edit endpoint applies clinician edits sectionS/O/A/P, persists server-side volatile RAM with revisionCount/lastModifiedAt; edits appear 1:1 in approved export; raw unverified LLM output never injected external clinical software until approval
- [ ] Approved SOAP edit attempt returns 403 SOAP_APPROVED_LOCKED; edits purge <1.0 s on approval/revocation/cancel

**Blocked by**: TASK-005, TASK-006, TASK-025, TASK-026
**Blocks**: TASK-034, TASK-035, TASK-039

---

### TASK-034: Screen 3 S/O/A/P Review Panels & Clinician Editing UI (US-016 UI)
**Priority**: P0 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: TASK-033 is blocked; the review/editing UI requires the SOAP GET/PUT backend first.

**Description**:
Build Screen 3 review UI with S/O/A/P panels and clinician editing controls via HTMX forms backed by soap edit endpoints; integrate metric chip groups/custom chip display; display approved lock state.

**Acceptance Criteria**:
- [ ] Screen 3 displays S/O/A/P review panels and clinician editing controls
- [ ] Clinician edits persist server-side volatile RAM via soap edit backend and appear 1:1 in approved export; raw unverified LLM output never injected external clinical software until approval
- [ ] Screen 3 shows metric chip groups/custom chip and approved lock UI state; edits purge <1.0 s on approval/revocation/cancel

**Blocked by**: TASK-033, TASK-031, TASK-032
**Blocks**: TASK-036, TASK-040, TASK-042, TASK-043, TASK-058

---

### TASK-035: Screen 3 Dictation Backend WebSocket `/ws/dictation` & Transcription (US-017 backend)
**Priority**: P1 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: TASK-021 and TASK-033 are incomplete; Whisper calibration and the SOAP editing lifecycle must be completed first.

**Description**:
Implement secure WebSocket upgrade `/ws/dictation` accepting targeted S/O/A/P dictation clips in transient RAM and transcribing via whisper.cpp; transcript volatile RAM only, zero disk persistence, clinician-only support, approved lock and ASR sidecar error handling.

**Acceptance Criteria**:
- [ ] `/ws/dictation` secure WebSocket upgrade accepts targeted S/O/A/P dictation clip in transient RAM and transcribes via Whisper
- [ ] Zero disk persistence; transcript stored volatile RAM only; works in clinician-only mode
- [ ] Approved SOAP dictation attempt returns 403 SOAP_APPROVED_LOCKED; ASR sidecar errors/timeouts return 503/504 with clear error handling and no data loss

**Blocked by**: TASK-004, TASK-017, TASK-019, TASK-021, TASK-033
**Blocks**: TASK-036

---

### TASK-036: Screen 3 Dictation UI Controls Nagraj + Right-Ctrl Push-to-Talk (US-017 UI)
**Priority**: P1 | **Estimate**: 2h | **Status**: Blocked
**Blocked reason**: TASK-034 and TASK-035 are blocked; dictation controls require the review UI and `/ws/dictation` backend.

**Description**:
Build Screen 3 dictation controls: Nagraj button + Right-Ctrl push-to-talk capture targeted S/O/A/P dictation clip into transient RAM, stream via `/ws/dictation`, display transcript updates and error handling.

**Acceptance Criteria**:
- [ ] Screen 3 Nagraj button + Right-Ctrl push-to-talk capture targeted S/O/A/P dictation clip into transient RAM
- [ ] Clip transcribed via backend Whisper WebSocket `/ws/dictation`; transcript volatile RAM only with zero disk persistence; works clinician-only mode
- [ ] Approved lock dictation attempt shows 403 SOAP_APPROVED_LOCKED; ASR sidecar errors/timeouts show clear 503/504 error handling with no data loss

**Blocked by**: TASK-034, TASK-035
**Blocks**: TASK-058

---

### TASK-037: Diagnosis Catalog Lookup Endpoints (US-020 catalog slice backend)
**Priority**: P1 | **Estimate**: 2h | **Status**: Done

**Description**:
Implement GET `/api/diagnosis/catalog` paginated catalog listing and GET `/api/diagnosis/catalog/{srwCode}` deterministic lookup from ConcurrentHashMap loaded at boot; SRW/VeNom catalog sole diagnosis source, ICD-10 unused, lookup <0.5 ms.

**Acceptance Criteria**:
- [x] GET `/api/diagnosis/catalog` returns paginated SRW/VeNom catalog entries from ConcurrentHashMap loaded at boot (550+ entries, lookup <0.5 ms)
- [x] GET `/api/diagnosis/catalog/{srwCode}` deterministic lookup returns DiagnosisCatalogEntry SRW/VeNom fields; unknown returns NotFound
- [x] SRW/VeNom catalog sole diagnosis source with ICD-10 unused; lookup latency <0.5 ms verified

**Blocked by**: TASK-006, TASK-007
**Blocks**: TASK-038, TASK-043

---

### TASK-038: Diagnosis Code Validation & Grounded Codes Backend (US-020 coding backend)
**Priority**: P1 | **Estimate**: 3h | **Status**: Done

**Description**:
Implement POST `/api/sessions/{sessionId}/diagnosis-codes` validating SRW code against catalog rejecting unknown `DIAGNOSIS_CODE_UNKNOWN`, storing validated DiagnosisCodeEntry derived fields; GET `/api/sessions/{sessionId}/diagnosis-codes` returns grounded codes for 1:1 approved export.

**Acceptance Criteria**:
- [x] POST diagnosis-codes validates srwCode against catalog and creates DiagnosisCodeEntry with derived veNomCode/officialPolishName/latinName/species validated=true
- [x] Unknown diagnosis code rejected with DIAGNOSIS_CODE_UNKNOWN error
- [x] GET diagnosis-codes returns validated grounded diagnosis codes available 1:1 in approved export; approved session edit attempt returns 403 SOAP_APPROVED_LOCKED

**Blocked by**: TASK-006, TASK-007, TASK-037
**Blocks**: TASK-039, TASK-041, TASK-043

---

### TASK-039: Mandatory Clinician Approval Endpoint & Approval Purge (US-018 backend)
**Priority**: P0 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: TASK-025 and TASK-033 are blocked; approval and purge require the completed recording and SOAP edit lifecycles.

**Description**:
Implement POST `/api/sessions/{sessionId}/approve` requiring explicit confirmed approval; logs NOTE_APPROVED audit event, persists approved edits server-side volatile RAM, creates approved export snapshot transient volatile RAM from approved edits and validated diagnosis codes, and purges session RAM buffers audio/transcript/metrics/SOAP draft <1.0 s with RAM_PURGED_SUCCESS audit evidence.

**Acceptance Criteria**:
- [ ] POST approval endpoint requires explicit confirmed approval; logs NOTE_APPROVED audit event; raw unverified LLM output never injected PMS before approval
- [ ] Approved edits persist server-side volatile RAM and create approved export snapshot transient volatile RAM reflecting approved edits and validated SRW/VeNom diagnosis codes
- [ ] Session RAM buffers audio/transcript/metrics/SOAP draft purged <1.0 s; RAM_PURGED_SUCCESS logged with purge latency/status; no persistent export files

**Blocked by**: TASK-005, TASK-006, TASK-025, TASK-030, TASK-032, TASK-033, TASK-038
**Blocks**: TASK-040, TASK-041, TASK-044, TASK-045

---

### TASK-040: ApprovalControls UI & Export Disabled Until Approval (US-018 UI)
**Priority**: P0 | **Estimate**: 2h | **Status**: Blocked
**Blocked reason**: TASK-034 and TASK-039 are blocked; approval controls require the review UI and approval backend.

**Description**:
Build Screen 3 ApprovalControls with explicit clinician approve button and export disabled state until approval; show approved lock UI state and ensure raw unverified LLM output never injected PMS before approval.

**Acceptance Criteria**:
- [ ] Screen 3 explicit clinician approval button enforces mandatory approval
- [ ] Export buttons disabled until clinician explicitly approves; approval action persists approved edits 1:1 in export
- [ ] Approved lock UI state shows edits/dictation locked; raw unverified LLM output never injected PMS before approval

**Blocked by**: TASK-034, TASK-039
**Blocks**: TASK-042, TASK-058

---

### TASK-041: Approved Dual-Format Export Payload Backend Endpoint (US-019 backend)
**Priority**: P0 | **Estimate**: 2h | **Status**: Blocked
**Blocked reason**: TASK-039 is blocked; the approved export snapshot requires the mandatory approval flow.

**Description**:
Implement GET `/api/sessions/{sessionId}/export` returning ExportPayload `html`, `plain` and `sectionPlain` S/O/A/P reflecting approved edits and SRW/VeNom grounded diagnosis codes; approved export snapshot purged after delivery; unapproved export rejected with `EXPORT_NOT_APPROVED`.

**Acceptance Criteria**:
- [ ] GET `/api/sessions/{sessionId}/export` returns ExportPayload with `html`, `plain`, `sectionPlain` reflecting approved edits and SRW/VeNom grounded diagnosis codes
- [ ] Approved export snapshot purged after delivery; no persistent export files written to disk
- [ ] Export attempt for unapproved note rejected with 403 `EXPORT_NOT_APPROVED`; export buttons disabled until clinician approval

**Blocked by**: TASK-005, TASK-030, TASK-032, TASK-038, TASK-039
**Blocks**: TASK-042

---

### TASK-042: ExportControls UI Dual ClipboardItem Export & Per-Section Plain Copy (US-019 UI)
**Priority**: P0 | **Estimate**: 3h | **Status**: Blocked
**Blocked reason**: TASK-034, TASK-040, and TASK-041 are blocked; export UI requires review, approval, and export backend work.

**Description**:
Build Screen 3 ExportControls: one-click dual-format clipboard export populating text/html and text/plain simultaneously via ClipboardItem reflecting approved edits and SRW/VeNom codes; per-section plain-text copy buttons write text/plain only; export disabled until approval.

**Acceptance Criteria**:
- [ ] One-click ExportControls populates clipboard with text/html and text/plain simultaneously via ClipboardItem reflecting approved edits and SRW/VeNom diagnosis codes
- [ ] Per-section plain-text copy buttons write text/plain only for that section without degrading full-note dual-MIME guarantee
- [ ] Export buttons disabled until clinician approval; unapproved export rejected; 100% approved notes produce both formats and permit Ctrl+V paste into clinic PMS

**Blocked by**: TASK-034, TASK-040, TASK-041
**Blocks**: TASK-058

---

### TASK-043: DiagnosisPanel UI Minimal Deterministic Catalog Lookup & Grounded Codes (US-020 UI)
**Priority**: P1 | **Estimate**: 2h | **Status**: Blocked
**Blocked reason**: TASK-034 is blocked; the diagnosis panel requires Screen 3 review UI. TASK-037 and TASK-038 are Done.

**Description**:
Build Screen 3 DiagnosisPanel UI displaying validated grounded SRW/VeNom diagnosis code cards; support minimal deterministic catalog lookup core slice; defer suggestion/adjudication/manual-search UI to v1.1; show DIAGNOSIS_CODE_UNKNOWN errors.

**Acceptance Criteria**:
- [ ] DiagnosisPanel UI displays validated grounded diagnosis code cards with SRW/VeNom codes, official Polish name, Latin name and species
- [ ] Minimal deterministic catalog lookup core slice supported; suggestion/adjudication/manual-search UI deferred v1.1 and not implemented
- [ ] Grounded codes appear 1:1 in approved export; unknown diagnosis code rejected with DIAGNOSIS_CODE_UNKNOWN error shown

**Blocked by**: TASK-034, TASK-037, TASK-038
**Blocks**: TASK-058

---

## Sprint 6: Privacy, Audit, Runtime Safety & Deployment Profiles

### TASK-044: RAM-Only Privacy Lifecycle Integration Tests (US-021)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Verify RAM-only privacy lifecycle across approval, consent withdrawal and cancellation: raw PCM audio/transcripts/metrics/SOAP drafts volatile RAM only, deterministic purge <1.0 s with RAM_PURGED_SUCCESS evidence, solo-vulkan LLM swap-gate cleanup guaranteed, only append-only anonymized audit.log persisted without PII/clinical data.

**Acceptance Criteria**:
- [ ] Integration tests verify raw PCM audio, transcripts, metrics and SOAP drafts exist only in volatile RAM; no persistent audio/transcript files written to disk
- [ ] Approval, consent withdrawal and cancellation purge session buffers <1.0 s with RAM_PURGED_SUCCESS logged and purgeLatencyMs <1.0
- [ ] Solo-vulkan LLM swap-gate cleanup guaranteed on completion, failure, cancellation or revocation; persisted disk output only append-only anonymized audit.log with no PII/clinical content

**Blocked by**: TASK-005, TASK-012, TASK-016, TASK-024, TASK-039
**Blocks**: None

---

### TASK-045: Append-Only Anonymized Audit.log Endpoint GET /api/audit/logs (US-022)
**Priority**: P0 | **Estimate**: 2h | **Status**: Ready

**Description**:
Implement GET `/api/audit/logs` readable append-only anonymized audit evidence with fields eventId timestamp sessionId eventType durationSeconds purgeLatencyMs status consentClauseVersion; consent clause version reference without PII; RAM_PURGED_SUCCESS evidence; exclude owner names, pet names, microchip IDs, transcript text and clinical data.

**Acceptance Criteria**:
- [ ] GET `/api/audit/logs` returns readable anonymized audit evidence fields eventId, timestamp, sessionId, eventType, durationSeconds, purgeLatencyMs, status, consentClauseVersion
- [ ] Consent granted clause version referenced without identity data; consent revoked and RAM_PURGED_SUCCESS evidence available
- [ ] Audit evidence excludes owner names, pet names, microchip IDs, transcript text and clinical content; pagination/query filters supported

**Blocked by**: TASK-005, TASK-006, TASK-012, TASK-017, TASK-039
**Blocks**: None

---

### TASK-046: Operational Health Endpoint GET /api/health (US-023)
**Priority**: P1 | **Estimate**: 2h | **Status**: Ready

**Description**:
Implement GET `/api/health` returning sidecar status/profile visibility and deployment smoke verification; report selected hardware profile (rtx-hybrid, solo-vulkan, rtx-cuda) status.

**Acceptance Criteria**:
- [ ] GET `/api/health` returns sidecar status/profile visibility and deployment smoke verification
- [ ] Selected hardware profile rtx-hybrid/solo-vulkan/rtx-cuda status reported
- [ ] JSON HealthReport fields profile, profileStatus, overallStatus, sidecars whisper/sileroVad/llamaBielik, deploymentSmokePassed; smoke verification tests pass

**Blocked by**: TASK-003, TASK-004, TASK-018, TASK-019, TASK-022
**Blocks**: None

---

### TASK-047: ASR Diagnostics Endpoint GET /api/diagnostics/asr (US-024)
**Priority**: P1 | **Estimate**: 2h | **Status**: Ready

**Description**:
Implement GET `/api/diagnostics/asr` returning ASR inference counters/metrics for SLA/RTF validation with partial inference counters isolated from finalized RTF metrics and status/runtime/profile/hardware visibility.

**Acceptance Criteria**:
- [ ] GET `/api/diagnostics/asr` returns ASR inference counters/metrics for SLA/RTF validation
- [ ] Partial inference counters isolated from finalized RTF metrics via separate partialMetrics and finalizedMetrics objects
- [ ] Metrics reflect status/runtime/profile/hardware (profile enum, runtimeStatus, queueCapacity 16, queuePendingCount, finalizedRTF, drainLatencyMs, timestamp)

**Blocked by**: TASK-003, TASK-019, TASK-020, TASK-025
**Blocks**: None

---

### TASK-048: Multi-Room Isolated Contexts `/rooms/1..3` & Memory Ceilings (US-025 part 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Implement up to 3 concurrent room contexts `/rooms/1..3` with isolated volatile audio buffers and transcript contexts plus FIFO synthesis queue positions; verify memory ceilings: per-room 16 kHz PCM16 ring buffers ~57 MB max each (~173 MB total), Silero VAD state + bounded queues <=15 MB, JVM heap `-Xms256m -Xmx1280m` respected; expose GET `/api/rooms/{roomId}` status.

**Acceptance Criteria**:
- [ ] Up to 3 concurrent room contexts `/rooms/1..3` with isolated audio buffers and transcript contexts and FIFO synthesis coordination queue positions
- [ ] Per-room 16 kHz PCM16 ring buffers ~57 MB max each (~173 MB total for 3 rooms); Silero VAD state + bounded queues <=15 MB
- [ ] JVM heap bounds `-Xms256m -Xmx1280m` respected; GET `/api/rooms/{roomId}` exposes occupancy/tab lease/session state status

**Blocked by**: TASK-003, TASK-006, TASK-010, TASK-015, TASK-024
**Blocks**: TASK-049, TASK-050, TASK-052, TASK-053

---

### TASK-049: FIFO Synthesis Coordination Across Profiles & 3-Room Simultaneous Finish Tests (US-025 part 2)
**Priority**: P0 | **Estimate**: 2h | **Status**: Ready

**Description**:
Validate FIFO synthesis coordination when 3 rooms finish simultaneously: rtx-cuda `--parallel 1` FIFO queue, rtx-hybrid configurable `--parallel 2..3` slots, solo-vulkan sequential Whisper<->Bielik swap cleanup respected across profiles with Time-to-SOAP budgets.

**Acceptance Criteria**:
- [ ] Integration tests when 3 rooms finish simultaneously verify rtx-cuda `--parallel 1` FIFO queue, rtx-hybrid configurable `--parallel 2..3` slots, and solo-vulkan sequential Whisper<->Bielik swap cleanup respected
- [ ] FIFO synthesis queue positions respected across profiles with deterministic profile ceilings
- [ ] Time-to-SOAP budgets respected for queued 3-room FIFO and solo-vulkan swap-gate cleanup

**Blocked by**: TASK-024, TASK-025, TASK-048
**Blocks**: None

---

### TASK-050: Tab Lease Backend Endpoints Acquire/Takeover/Release & Atomic Lease Token Update (US-026 backend)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Implement POST `/api/rooms/{roomId}/lease` acquire volatile per-room single-session tab lease, POST `/api/rooms/{roomId}/lease/takeover` safe takeover atomically updating leaseToken without clobbering active visit data/state, DELETE `/api/rooms/{roomId}/lease` release; block conflicting browser sessions with `ROOM_LOCKED` and lock banner flags; lease tokens volatile only.

**Acceptance Criteria**:
- [ ] POST lease endpoint creates volatile `leaseToken` UUID and anonymous `holderTabToken` for single-session tab lease; 409 ROOM_LOCKED blocks conflicting browser session with lock banner preventing silent overwrite/pause
- [ ] POST takeover endpoint safely updates leaseToken atomically without clobbering active visit data/state
- [ ] DELETE lease endpoint releases volatile lease; lease tokens volatile only with no accounts/auth

**Blocked by**: TASK-006, TASK-010, TASK-048
**Blocks**: TASK-051, TASK-052

---

### TASK-051: TabLeaseLockBanner UI & Safe Takeover Control (US-026 UI)
**Priority**: P0 | **Estimate**: 2h | **Status**: Ready

**Description**:
Build TabLeaseLockBanner UI displaying lock banner blocking conflicting browser sessions from silent overwrite/pause of active visit; provide safe takeover control wiring atomic lease token update without clobbering visit data/state; volatile tokens no accounts/auth.

**Acceptance Criteria**:
- [ ] TabLeaseLockBanner UI displays lock banner preventing silent overwrite/pause and blocks conflicting browser session in active room
- [ ] Safe takeover control requests atomic lease token update without clobbering active visit data/state
- [ ] Lease state volatile only with no accounts/auth; lock banner visibility handled

**Blocked by**: TASK-050
**Blocks**: TASK-052

---

### TASK-052: Room Dashboard Backend + Gabinet 1–3 UI Routes & Collapse State (US-027)
**Priority**: P1 | **Estimate**: 3h | **Status**: Ready

**Description**:
Implement GET `/api/rooms` dashboard endpoint returning Gabinet 1–3 status cards and UI room dashboard displaying occupancy/tab lease/session state, routes to `/rooms/{roomId}` consent->recording->review flow, collapse toggle persisted localStorage `skryba.roomsCollapsed`, zero-auth LAN access with lock banner integration.

**Acceptance Criteria**:
- [ ] GET `/api/rooms` dashboard returns Gabinet 1–3 status (occupancy/tab lease/session state/synthesis queue) and routes to `/rooms/{roomId}`
- [ ] UI room dashboard displays Gabinet 1–3 cards and routes to `/rooms/{roomId}` consent->recording->review flow; collapse toggle persisted localStorage `skryba.roomsCollapsed`
- [ ] Dashboard accessible with zero-auth LAN perimeter no accounts/login; active rooms show occupancy/tab lease/session state and TabLeaseLockBanner lock state

**Blocked by**: TASK-048, TASK-050, TASK-051
**Blocks**: TASK-058

---

### TASK-053: Hardware Profile Orchestration Config & Resource Ceilings Validation (US-029 config/resources)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Configure profile orchestration presets rtx-hybrid/solo-vulkan/rtx-cuda with Whisper compute placement CPU/CUDA/Vulkan, llama.cpp load-mode without host mlock, JVM heap bounds and VRAM ceilings; validate resource ceilings and 3-room audio buffers ~173 MB via `.env`/setup probe selection.

**Acceptance Criteria**:
- [ ] Profile orchestration config presets rtx-hybrid/solo-vulkan/rtx-cuda with Whisper compute placement CPU/CUDA/Vulkan; llama.cpp load-mode configurable without host mlock pinning
- [ ] JVM heap `-Xms256m -Xmx1280m` bounds and VRAM ceilings enforced: rtx-cuda Whisper+LLM resident total <=10.0 GB VRAM + >=2.0 GB safety buffer; rtx-hybrid Whisper AMD iGPU Vulkan `/dev/dri` + LLM RTX VRAM `--parallel 2..3`; solo-vulkan <=1 heavy engine resident
- [ ] Resource verification tests verify host RAM ceilings and 3-room audio buffers ~173 MB; profile selection via `.env`/setup probe works

**Blocked by**: TASK-003, TASK-024, TASK-048
**Blocks**: TASK-054, TASK-055, TASK-056, TASK-057

---

### TASK-054: compose.rtx-hybrid.yml First Profile — Whisper iGPU Vulkan + LLM RTX VRAM (US-029 profile 1)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Create Docker Compose preset `compose.rtx-hybrid.yml` delivered first: Whisper runs on AMD iGPU Vulkan `/dev/dri`, LLM on RTX VRAM with configurable `--parallel 2..3`; configure/document AMD Vulkan driver + NVIDIA RTX CUDA/CDI/SELinux requirements.

**Acceptance Criteria**:
- [ ] `compose.rtx-hybrid.yml` first profile composes Whisper on AMD iGPU Vulkan `/dev/dri` and LLM on RTX VRAM with configurable `--parallel 2..3`
- [ ] Profile setup requirements AMD Vulkan driver + NVIDIA RTX CUDA/CDI/SELinux documented/configured
- [ ] Profile compose configuration validates respecting VRAM/RAM ceilings and delivery order first

**Blocked by**: TASK-004, TASK-019, TASK-022, TASK-053
**Blocks**: TASK-057

---

### TASK-055: compose.yml Solo-Vulkan Profile Second — Sequential Whisper<->Bielik Swap (US-029 profile 2)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Create Docker Compose preset `compose.yml` delivered second for solo-vulkan: AMD Ryzen iGPU sequential Whisper<->Bielik swap supporting <=1 heavy engine resident, guaranteed cleanup and Time-to-SOAP budgets.

**Acceptance Criteria**:
- [ ] `compose.yml` second profile composes AMD Ryzen iGPU solo-vulkan with sequential Whisper<->Bielik swap supporting <=1 heavy engine resident
- [ ] Guaranteed cleanup on completion/failure/cancel/revocation configured; Time-to-SOAP <=70 s typical / <=120 s cap respected
- [ ] Profile compose configuration validates VRAM/RAM ceilings and delivery order second

**Blocked by**: TASK-004, TASK-019, TASK-022, TASK-024, TASK-053
**Blocks**: TASK-057

---

### TASK-056: compose.rtx.yml rtx-cuda Profile Last — Resident Whisper + LLM RTX VRAM (US-029 profile 3)
**Priority**: P0 | **Estimate**: 3h | **Status**: Ready

**Description**:
Create Docker Compose preset `compose.rtx.yml` delivered last for rtx-cuda: Whisper + LLM resident on RTX 12 GB VRAM within total <=10.0 GB VRAM + >=2.0 GB safety buffer, `--parallel 1` FIFO queue for up to 3 simultaneous room finishes.

**Acceptance Criteria**:
- [ ] `compose.rtx.yml` last profile composes Whisper + LLM resident on RTX 12 GB VRAM with total <=10.0 GB VRAM + >=2.0 GB safety buffer
- [ ] `--parallel 1` FIFO queue configured for up to 3 simultaneous room finishes
- [ ] Profile compose configuration validates VRAM/RAM ceilings, JVM heap bounds and delivery order last

**Blocked by**: TASK-004, TASK-019, TASK-022, TASK-024, TASK-053
**Blocks**: TASK-057

---

### TASK-057: Air-Gapped Offline Bundle & Clinic Installability (US-030)
**Priority**: P1 | **Estimate**: 3h | **Status**: Ready

**Description**:
Package prebuilt containers for offline clinic installation via docker save/docker load + `--no-build` production compose and portable USB setup bundle; zero Maven/JDK/git/internet on clinic hosts; operation during internet outages with zero outbound telemetry; TLS keystore bind-mount + SAN generator works without rebuilding app image.

**Acceptance Criteria**:
- [ ] Offline bundle deployment supports docker save/docker load + `--no-build` production compose; zero Maven/JDK/git/internet required on clinic hosts
- [ ] Portable USB setup bundle enables offline installation entirely within clinic LAN even during total internet outage; zero outbound telemetry
- [ ] Bind-mounted TLS `./certs/keystore.p12` + parameterized SAN generator works without rebuilding app image

**Blocked by**: TASK-004, TASK-053, TASK-054, TASK-055, TASK-056
**Blocks**: None

---

### TASK-058: Browser-Only LAN UI Integration & Deferred v1.1 Affordances Absent (US-031)
**Priority**: P1 | **Estimate**: 3h | **Status**: Ready

**Description**:
Integrate browser-only Chrome/Edge LAN UI `/rooms/{roomId}` consent->recording->review three-screen flow: Screen 1 consent/species tiles, Screen 2 recording cockpit Start/End/Cancel gain/mic controls, Screen 3 review/dictation/export panels; UI served at https://vetscribe.lan:8443 or LAN IP; zero software installs/drivers/daemons; zero-auth no accounts/login consent gate independent; verify deferred v1.1 affordances absent while core controls remain present.

**Acceptance Criteria**:
- [ ] Browser-only Chrome/Edge LAN UI served at https://vetscribe.lan:8443 or LAN IP with zero software installs/drivers/daemons; zero-auth no accounts/login consent gate independent
- [ ] `/rooms/{roomId}` three-screen flow consent->recording->review exists with Screen 1 consent/species tiles, Screen 2 recording cockpit controls Start/End/Cancel and gain/mic controls, Screen 3 review/dictation/export panels
- [ ] Deferred v1.1 conveniences (RMS VU-meter/self-test playback, live interim transcript strip, pause/resume controls, tablet chip controls, rich edit popovers) absent in v1.0 UI while core controls remain present; browser UI integration/smoke tests pass

**Blocked by**: TASK-004, TASK-009, TASK-011, TASK-013, TASK-016, TASK-034, TASK-036, TASK-040, TASK-042, TASK-043, TASK-052
**Blocks**: None

---

## Task Summary

| Sprint | Tasks | Total Estimate |
|--------|-------|----------------|
| Sprint 1: Foundation | TASK-001 to TASK-008 | 18h |
| Sprint 2: Consent & Capture | TASK-009 to TASK-017 | 25h |
| Sprint 3: Transcription & SOAP Synthesis | TASK-018 to TASK-026 | 25h |
| Sprint 4: Fail-Safe Metric Extraction & Verification | TASK-027 to TASK-032 | 17h |
| Sprint 5: Clinician Review, Dictation, Approval, Export & Diagnosis | TASK-033 to TASK-043 | 27h |
| Sprint 6: Privacy, Audit, Runtime Safety & Deployment Profiles | TASK-044 to TASK-058 | 40h |
| **Total** | **58 tasks** | **152h** |

