# User Stories

## Epic 1: Consent & Capture Gate

### US-001: Consent gate before audio capture
**As a** veterinary surgeon
**I want to** see a versioned Polish consent clause and confirm owner consent before recording
**So that** no consultation audio is captured without lawful, informed consent

**Acceptance Criteria**:
- [ ] Given Screen 1 displays clause v1.3 with citations GDPR/RODO Art. 13, Art. 9(2)(h), Art. 7§3 and the consent checkbox is unchecked, when consent is not registered, then the Start recording button is disabled
- [ ] Given informed oral consent is confirmed via the checkbox, when the clinician registers consent, then consent state is stored in volatile session state and Start becomes enabled
- [ ] Given no consent is registered, when audio frames arrive or a transition is attempted out of AWAITING_CONSENT, then the backend refuses frames with close code 4403 and rejects the transition
- [ ] Given consent is registered, then consent timestamp and clause version exist only in volatile session state, and consent audit entry references clause version without PII

**Priority**: P0
**Estimate**: M

---

### US-002: Species-conditioned selection
**As a** veterinary surgeon
**I want to** select Dog/Cat/Other species tiles before capture
**So that** parameter norms and synthesis prompts are conditioned to the patient’s species

**Acceptance Criteria**:
- [ ] Given Screen 1 renders, then Polish species tiles Pies/Kot/Inne are displayed
- [ ] When the clinician selects Dog, Cat, or Other, then species norms from `species-ranges.yml` and species prompt context are applied; rabbits/exotics under Other use wide conservative review bands
- [ ] Given species selection is present, then extraction and synthesis use the selected species boundaries rather than generic ranges

**Priority**: P0
**Estimate**: S

---

### US-003: Consent withdrawal and immediate purge
**As a** clinic owner/consenting party
**I want to** withdraw consent at any time during recording and have all data purged immediately
**So that** the session complies with GDPR/RODO Art. 7§3 and Art. 17 right to erasure

**Acceptance Criteria**:
- [ ] Given consent is registered and session is recording, when withdrawal is triggered, then capture halts, WebSocket closes, and state becomes CONSENT_REVOKED
- [ ] Given withdrawal is triggered, then all audio and transcript buffers are purged in <1.0 s and Screen 1 returns with a confirmation banner citing RODO Art. 17 and RAM cleared in <1 s
- [ ] Given state is CONSENT_REVOKED, when audio frames arrive, then backend refuses ingestion
- [ ] Given purge completes, then audit.log records RAM_PURGED_SUCCESS with purgeLatencyMs <1.0 and no PII/clinical content

**Priority**: P0
**Estimate**: M

---

### US-004: Gain trim and room-noise calibration
**As a** veterinary surgeon/technician
**I want to** configure microphone gain and run automatic room-noise calibration before consent
**So that** dialogue speech is captured reliably without losing quiet speech

**Acceptance Criteria**:
- [ ] Given mic preflight, gain trim is configurable from 1.0×–8.0× in step 0.5 with default 4.0×, persisted client-side in localStorage, and applied to audio capture
- [ ] Given automatic room-noise speech-floor calibration runs ~10 s using sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400, manual override is supported
- [ ] Given calibration occurs before consent, only transient RAM analysis is used — never buffered, transcribed, persisted, or transmitted — and released when dialog closes

**Priority**: P0
**Estimate**: M

---

### US-005: Audio capture pipeline and lifecycle
**As a** veterinary surgeon
**I want to** capture consultation audio through the browser and stream it to a volatile RAM buffer with Start/End/Cancel controls
**So that** speech is captured hands-free while raw audio exists only in RAM

**Acceptance Criteria**:
- [ ] Given consent is registered and state is RECORDING, AudioWorkletNode captures Float32 48 kHz PCM; binary PCM streams over secure WebSocket and server downsamples to 16 kHz mono into isolated per-room volatile ring buffers (30-min cap) and producer-consumer queue
- [ ] Given Start/End Consultation/Cancel controls, End or Cancel stops capture and purges RAM buffers in <1.0 s; consent withdrawal uses US-003 purge behavior
- [ ] Given consultation ends, backend drains and flushes pending queued VAD segments and trailing speech tail race-free before stopping capture (end-of-visit drain ≤1.5 s on rtx-cuda)
- [ ] Given PCM frames arrive outside RECORDING or in CONSENT_REVOKED, backend refuses ingestion

**Priority**: P0
**Estimate**: L

---

### US-006: Clinician-only post-visit dictation exception
**As a** veterinary surgeon
**I want to** dictate my own note after consent was declined/revoked via a clinician-only mode
**So that** note documentation remains possible while respecting consent boundaries and privacy

**Acceptance Criteria**:
- [ ] Given consent declined/revoked, clinician-only post-visit dictation starts a new AWAITING_APPROVAL session with clinicianOnly=true, oralConsent=null, audited CLINICIAN_NOTE_STARTED, and /ws/audio locked
- [ ] Given clinician-only session has no transcript, when regeneration is attempted, backend returns 409 CLINICIAN_NOTE_NO_TRANSCRIPT
- [ ] Given clinician-only dictation clip is captured, it is processed in transient RAM only, with zero disk persistence, and supports approval/export/purge in <1.0 s
- [ ] Given clinician-only mode is active, consent-before-capture enforcement remains intact for owner-audio WebSocket ingestion

**Priority**: P1
**Estimate**: M

---

## Epic 2: Transcription & SOAP Synthesis

### US-007: Live incremental ASR pipeline with VAD segmentation
**As a** veterinary surgeon
**I want to** have spoken speech segmented and transcribed incrementally using local whisper.cpp and Silero VAD
**So that** human dialogue is captured as text without non-speech interference

**Acceptance Criteria**:
- [ ] Given 16 kHz mono PCM audio in a per-room RAM ring buffer during RECORDING, Silero VAD v5 segments utterances with pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s, and spectral fallback
- [ ] Given speech segments, whisper.cpp runs incremental ASR with configurable model variants, threads, compute placement (CPU/CUDA/Vulkan), timeouts, and --no-fallback from .env/YAML
- [ ] Given AsrConcurrencyLimiter default max concurrent 1 and bounded segment queue capacity 16, partial transcript inference is skipped/preempted when finalized inference is queued
- [ ] Given whisper-prompts.yml is fed by assets/Baza Terminologii Weterynaryjnej dla ASR.txt and asr-corrections.yml lexicons, veterinary terminology is transcribed accurately

**Priority**: P0
**Estimate**: L

---

### US-008: Confidence gates and words-only deduplication
**As a** veterinary surgeon
**I want to** discard non-speech hypotheses silently and deduplicate transcript segments preserving punctuation/decimals
**So that** ASR never emits phantom text or corrupts clinical numbers

**Acceptance Criteria**:
- [ ] Given Whisper hypotheses, confidence gates (no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4) silently discard non-speech hypotheses and emit no transcript segment
- [ ] Given non-speech audio — barking, doors, HVAC, silence — no transcript, events, counters, logs, or UI state are produced
- [ ] Given duplicate transcript hypotheses, deduplication removes duplicates while preserving punctuation and decimal separators (38,6; 14,2)
- [ ] Given gates and calibration are tuned against dialogue-recall ≥99% and phantom-text 0.0% fixtures, non-speech handling never pauses, interrupts, or delays live transcript or Time-to-SOAP

**Priority**: P0
**Estimate**: M

---

### US-009: Race-free end-of-visit drain and trailing-tail flush
**As a** veterinary surgeon
**I want to** ensure pending queued segments and trailing speech are flushed before capture stops
**So that** the final spoken findings are not lost at the end of the consultation

**Acceptance Criteria**:
- [ ] Given the consultation ends, backend drains pending queued VAD segments and the trailing speech tail race-free before stopping capture
- [ ] Given pending inference, final drain completes within SLA (rtx-cuda ≤1.5 s; rtx-hybrid/solo-vulkan ASR RTF ≤0.35)
- [ ] Given capture stops after drain, finalized transcript is available for SOAP synthesis with no trailing speech loss

**Priority**: P0
**Estimate**: M

---

### US-010: Post-recording SOAP synthesis
**As a** veterinary surgeon
**I want to** synthesize a SOAP draft after recording ends using local llama.cpp/Bielik inference
**So that** I receive a concise S/O/A/P draft grounded in the transcript without cloud dependency

**Acceptance Criteria**:
- [ ] Given recording ends and transcript is finalized, llama.cpp/Bielik synthesis runs strictly after recording ends and produces S/O/A/P sections
- [ ] Given configurable inference parameters (model path/alias, quantization, ctx-size, parallel, n-gpu-layers, load-mode, KV cache types, temperature, max tokens, JSON grammar) from .env/YAML, synthesis respects profile ceilings
- [ ] Given FIFO synthesis coordination — --parallel 1 on rtx-cuda, --parallel 2..3 on rtx-hybrid, sequential Whisper↔Bielik swap gate on solo-vulkan with cleanup on completion/failure/cancel — synthesis is re-runnable before approval
- [ ] Given raw unverified LLM output, the draft is stored only in volatile RAM and is never injected into PMS until clinician approval

**Priority**: P0
**Estimate**: L

---

### US-011: Role attribution and colloquial-to-clinical normalization
**As a** veterinary surgeon
**I want to** have owner narratives, clinician findings, and technician vitals resolved from the transcript into professional clinical prose
**So that** Section S is concise third-person prose and Sections A/P reflect clinician diagnostic evaluation

**Acceptance Criteria**:
- [ ] Given a single transcript stream from chaotic triadic dialogue, role attribution resolves owner narratives → Section S, clinician diagnostic findings → Sections A/P
- [ ] Given colloquial, emotionally charged owner narratives, synthesis converts them into concise professional 3rd-person clinical prose grounded only in transcript content
- [ ] Given synthesized S/O/A/P content, no facts are invented outside transcript (Zero-Hallucination Rate in S/O = 0.0%)

**Priority**: P0
**Estimate**: M

---

## Epic 3: Fail-Safe Metric Extraction & Verification

### US-012: Species-conditioned crucial parameter extraction
**As a** veterinary surgeon
**I want to** have deterministic species-conditioned extraction of Row 1 and Row 2 clinical metrics from the transcript
**So that** Objective Section O is grounded in spoken clinical values without numeric hallucination

**Acceptance Criteria**:
- [ ] Given transcript and selected species, Row 1 metrics are extracted: body weight (kg, grams converted), rectal temp (°C), HR/pulse (bpm), respiration rate (/min), systolic BP (mmHg for Cat), pain score (0–10 Dog/Cat), behavior (BAR/QAR/LAQ)
- [ ] Given transcript and selected species, Row 2 extended metrics are extracted and always visible: CRT (s), mucous membranes, dehydration %, BCS (1–9), MCS (1–9), systolic BP (Dog/Other), lymph nodes, unified heart auscultation (“Serce” synced Levine I–VI murmur grade), lung auscultation, abdomen, head & oral cavity, skin & coat
- [ ] Given species norms from species-ranges.yml and parameter-synonyms.yml, extracted thresholds respect Dog/Cat conditioning; rabbits/exotics under Other use wide conservative review bands
- [ ] Given SpO₂, it is deliberately excluded as a crucial chip (available only as custom parameter); extraction uses deterministic parsing of transcript values rather than LLM guessing

**Priority**: P0
**Estimate**: L

---

### US-013: Fail-Safe invariants and edit protection
**As a** veterinary surgeon
**I want to** have missing/impossible values marked `--`, out-of-species values amber `⚠`, and manual edits protected
**So that** numerical integrity is maintained and ASR cannot overwrite clinician corrections

**Acceptance Criteria**:
- [ ] Given unspoken, ambiguous, or out-of-absolute-bound metric values, they render as `--`
- [ ] Given values within absolute bounds but outside species physiological norms, they render amber review `⚠`
- [ ] Given a clinician manually edits a metric, it is marked `✎` and never overwritten by later ASR speech
- [ ] Given LLM extraction/synthesis encounters missing vitals, it is prohibited from guessing or hallucinating numeric values (zero numerical hallucinations)
- [ ] Given ASR deduplication, punctuation and decimal separators (38,6; 14,2) are preserved for extraction

**Priority**: P0
**Estimate**: M

---

### US-014: Interactive chip verification and basic manual correction
**As a** veterinary surgeon/technician
**I want to** see extracted metrics as chips with species norm hints and warnings, and make basic manual corrections
**So that** I can verify accuracy before approving the SOAP note

**Acceptance Criteria**:
- [ ] Given extracted metrics, chips are displayed for verification with species norm hints, steppers/controls, and amber `⚠` warnings where applicable
- [ ] Given a basic manual correction, edited value persists server-side and appears 1:1 in the approved note and clipboard export
- [ ] Given a clinician manually corrects an impossible/missing value, correction is marked `✎` and protected from ASR overwrite
- [ ] Given chip edits, values exist only in volatile RAM and are purged <1.0 s on approval/revocation/cancel

**Priority**: P0
**Estimate**: M

---

### US-015: Vet-added custom parameters
**As a** veterinary surgeon
**I want to** add custom clinical parameters when needed
**So that** flexible clinical documentation is supported without compromising Fail-Safe behavior

**Acceptance Criteria**:
- [ ] Given a clinician adds a custom parameter (e.g., SpO₂), it is accepted as a custom parameter chip
- [ ] Given custom parameter content, it is reflected 1:1 in the approved note and clipboard export
- [ ] Given custom parameter data, it is processed in volatile RAM only and purged <1.0 s on approval/revocation/cancel
- [ ] Given custom parameter addition, no PII/clinical content is written to audit.log or disk

**Priority**: P1
**Estimate**: M

---

## Epic 4: Clinician Review, Dictation, Approval & Export

### US-016: Screen 3 S/O/A/P review and editing
**As a** veterinary surgeon
**I want to** review the synthesized SOAP draft on Screen 3 and edit S/O/A/P sections before approval
**So that** the approved note reflects my clinical judgment and remains professionally accurate

**Acceptance Criteria**:
- [ ] Given synthesized draft, Screen 3 displays S/O/A/P review panels and clinician editing controls
- [ ] Given clinician edits to S/O/A/P sections, edits persist server-side in volatile RAM and appear 1:1 in the approved export
- [ ] Given raw unverified LLM output, it is never injected into external clinical software until clinician approval
- [ ] Given clinician edits, values exist only for the current session and are purged <1.0 s on approval/revocation/cancel

**Priority**: P0
**Estimate**: M

---

### US-017: Screen 3 dictation controls
**As a** veterinary surgeon
**I want to** dictate targeted S/O/A/P clips via Nagraj button and Right Ctrl push-to-talk
**So that** I can supplement the note with voice without touching the keyboard

**Acceptance Criteria**:
- [ ] Given Screen 3, Nagraj button + Right Ctrl push-to-talk capture targeted S/O/A/P dictation clip into transient RAM and transcribe via Whisper
- [ ] Given SOAP is approved, dictation controls are locked; an edit/dictation attempt returns 403 SOAP_APPROVED_LOCKED
- [ ] Given ASR sidecar errors/timeouts, backend returns 503/504 with clear error handling and no data loss
- [ ] Given dictation clip captured, zero disk persistence occurs; transcript is stored volatile RAM only and works in clinician-only mode

**Priority**: P1
**Estimate**: M

---

### US-018: Mandatory clinician approval and approval purge
**As a** veterinary surgeon
**I want to** explicitly approve the SOAP record before export and purge session RAM upon approval
**So that** unverified AI output never enters the PMS and privacy obligations are met

**Acceptance Criteria**:
- [ ] Given review draft, export buttons are disabled until clinician explicitly approves
- [ ] Given approval, NOTE_APPROVED audit event is logged, approved edits persist server-side, and appear 1:1 in export
- [ ] Given approval, session RAM buffers (audio/transcript/metrics/SOAP draft) are purged in <1.0 s and RAM_PURGED_SUCCESS is logged with purge latency/status
- [ ] Given raw unverified LLM output, it is never injected into PMS before approval

**Priority**: P0
**Estimate**: M

---

### US-019: Dual-format clipboard export and per-section copy
**As a** veterinary surgeon
**I want to** export the approved note to clipboard in both text/html and text/plain, with per-section plain-text copy
**So that** I can paste the SOAP record directly into clinic PMS with Ctrl+V

**Acceptance Criteria**:
- [ ] Given approved note, one-click export populates clipboard with text/html and text/plain simultaneously, reflecting approved S/O/A/P edits and SRW/VeNom codes
- [ ] Given per-section plain-text copy buttons, copy writes text/plain only and never degrades the full-note dual-MIME guarantee
- [ ] Given unapproved note, export buttons disabled and export attempt rejected
- [ ] Given approved export, 100% of approved notes produce both formats and permit Ctrl+V paste into PMS

**Priority**: P0
**Estimate**: M

---

### US-020: Diagnosis coding core slice
**As a** veterinary surgeon
**I want to** load the SRW/VeNom catalog in memory and include grounded diagnosis codes in export
**So that** approved notes carry validated veterinary coding without substituting unapproved codes

**Acceptance Criteria**:
- [ ] Given boot, srw-vet-pl.csv is loaded into ConcurrentHashMap; 550+ entries offered with lookup <0.5 ms; SRW/VeNom catalog is sole diagnosis source and ICD-10 is unused
- [ ] Given approved SOAP, grounded diagnosis codes from the catalog appear in export 1:1
- [ ] Given an unknown code, server rejects it with DIAGNOSIS_CODE_UNKNOWN
- [ ] Given suggestion/adjudication/manual-search UI deferred to v1.1, core slice supports minimal deterministic catalog lookup and grounded codes in export

**Priority**: P1
**Estimate**: M

---

## Epic 5: Privacy, Audit & Runtime Safety

### US-021: RAM-only privacy lifecycle
**As a** clinic owner/clinician
**I want to** keep raw audio, transcripts, metrics, and SOAP drafts only in volatile RAM and purge them on approval, withdrawal, or cancellation
**So that** privacy sovereignty and GDPR/RODO Art. 17 erasure obligations are met

**Acceptance Criteria**:
- [ ] Given an active session, raw PCM audio, transcripts, metrics, and SOAP drafts exist only in volatile RAM; no persistent audio/transcript files are written to disk
- [ ] Given approval, consent withdrawal, or cancellation, session buffers are purged <1.0 s and RAM_PURGED_SUCCESS is logged with purgeLatencyMs <1.0
- [ ] Given solo-vulkan, LLM swap-gate VRAM cleanup is guaranteed on completion, failure, cancellation, or revocation
- [ ] Given persisted disk output, only append-only anonymized audit.log exists; no PII or clinical content is stored

**Priority**: P0
**Estimate**: M

---

### US-022: Append-only anonymized audit.log and /api/audit/logs
**As a** clinic owner/compliance operator
**I want to** have append-only anonymized audit evidence readable via an endpoint
**So that** consent and purge compliance can be verified without exposing clinical content

**Acceptance Criteria**:
- [ ] Given lifecycle events (consent granted/revoked, session start/stop, duration, purge verification, error), append-only audit.log records fields eventId, timestamp, sessionId, eventType, durationSeconds, purgeLatencyMs, status; no PII/clinical content
- [ ] Given consent granted, clause version is referenced in the audit entry without identity data; consent revoked and RAM_PURGED_SUCCESS evidence is available
- [ ] Given GET /api/audit/logs, endpoint returns readable anonymized audit evidence
- [ ] Given no clinical content allowed, owner names, pet names, microchip IDs, and transcript text are excluded from audit.log

**Priority**: P0
**Estimate**: M

---

### US-023: /api/health operational endpoint
**As a** clinic operator/deployment validator
**I want to** query /api/health to see sidecar status and hardware profile visibility
**So that** deployment smoke verification is possible

**Acceptance Criteria**:
- [ ] Given GET /api/health, response returns sidecar status/profile visibility and deployment smoke verification
- [ ] Given hardware profile selected (rtx-hybrid, solo-vulkan, rtx-cuda), response reports profile status

**Priority**: P1
**Estimate**: S

---

### US-024: /api/diagnostics/asr endpoint
**As a** clinic operator/SLA validator
**I want to** query /api/diagnostics/asr for ASR inference counters/metrics
**So that** ASR RTF and SLA validation can be performed

**Acceptance Criteria**:
- [ ] Given GET /api/diagnostics/asr, response returns ASR inference counters/metrics for SLA/RTF validation, with partial inference counters isolated from finalized RTF metrics
- [ ] Given profile/hardware, metrics reflect status/runtime

**Priority**: P1
**Estimate**: S

---

### US-025: Multi-room support up to 3 concurrent rooms
**As a** clinic operator/veterinary surgeon
**I want to** support up to 3 concurrent examination rooms on one host with isolated contexts and FIFO synthesis coordination
**So that** multiple consultations can run safely within hardware and memory ceilings

**Acceptance Criteria**:
- [ ] Given a host, up to 3 concurrent room contexts (`/rooms/1..3`) exist with isolated audio buffers and transcript contexts and FIFO synthesis coordination
- [ ] Given 3 rooms finish simultaneously, FIFO synthesis coordination respects `--parallel 1` queue on rtx-cuda, configurable slots `--parallel 2..3` on rtx-hybrid, and sequential swap cleanup on solo-vulkan
- [ ] Given 3 concurrent rooms, per-room 16 kHz PCM16 ring buffers are ≈57 MB max each (~173 MB total); Silero VAD state + bounded queues ≤15 MB; JVM heap -Xms256m -Xmx1280m

**Priority**: P0
**Estimate**: L

---

### US-026: Per-room single-session tab lease
**As a** clinic operator/veterinary surgeon
**I want to** have a volatile per-room single-session tab lease with lock banner and safe takeover
**So that** concurrent LAN browsers cannot silently overwrite or pause an active visit

**Acceptance Criteria**:
- [ ] Given an active visit room, volatile leaseToken is created for single-session tab lease
- [ ] Given concurrent LAN browser attempts on the same room, lock banner prevents silent overwrite/pause and blocks the conflicting browser session
- [ ] Given safe takeover behavior requested, lease token is updated safely without clobbering active visit data/state
- [ ] Given lease state, lease tokens are volatile only and require no accounts/auth

**Priority**: P0
**Estimate**: M

---

### US-027: Room dashboard and Gabinet 1–3 status
**As a** clinic operator/veterinary surgeon
**I want to** see the room dashboard and Gabinet 1–3 status with routes to per-room consultation screens
**So that** I can access each room's consent→recording→review flow

**Acceptance Criteria**:
- [ ] Given LAN browser UI, room dashboard displays Gabinet 1–3 status and routes to `/rooms/{roomId}` consent→recording→review flow
- [ ] Given active rooms, status shows occupancy/tab lease/session state
- [ ] Given zero-auth LAN perimeter, dashboard access requires no accounts/login

**Priority**: P1
**Estimate**: M

---

### US-028: TLS HTTPS/WSS 8443 with keystore SAN generator
**As a** clinic operator/veterinary surgeon
**I want to** serve the browser-only LAN UI over HTTPS/WSS on port 8443 with a PKCS12 keystore and parameterized SAN generator
**So that** microphone capture via getUserMedia works securely over clinic LAN

**Acceptance Criteria**:
- [ ] Given deployment, HTTPS/WSS on port 8443 uses PKCS12 keystore bind-mounted `./certs/keystore.p12` with embedded classpath fallback
- [ ] Given clinic IPs/hostnames, parameterized `$SAN` generator updates SAN without rebuilding app image; HTTP :8080 redirects to HTTPS :8443
- [ ] Given Chrome/Edge LAN browser access, TLS enables `getUserMedia` microphone permission and encrypted WSS audio streaming

**Priority**: P0
**Estimate**: M

---

### US-029: Docker hardware profiles in v1.0 delivery order
**As a** clinic operator
**I want to** run VetAssistant on Docker Compose hardware profiles rtx-hybrid, solo-vulkan, and rtx-cuda in delivery order
**So that** clinic hardware profiles respect VRAM/RAM ceilings and inference requirements

**Acceptance Criteria**:
- [ ] Given rtx-hybrid first (`compose.rtx-hybrid.yml`), Whisper runs on AMD iGPU Vulkan `/dev/dri` and LLM on RTX VRAM with configurable `--parallel 2..3`; requires AMD Vulkan driver + NVIDIA RTX CUDA/CDI/SELinux
- [ ] Given solo-vulkan second (`compose.yml`), AMD Ryzen iGPU sequential Whisper↔Bielik swap supports ≤1 heavy engine resident, guaranteed cleanup, Time-to-SOAP ≤70 s typical / ≤120 s cap
- [ ] Given rtx-cuda last (`compose.rtx.yml`), Whisper + LLM resident RTX 12 GB VRAM total ≤10.0 GB + ≥2.0 GB safety buffer, `--parallel 1` FIFO queue for up to 3 simultaneous room finishes
- [ ] Given host RAM constraints, JVM heap -Xms256m -Xmx1280m and llama.cpp load-mode configurable without host mlock; 3-room audio buffers ≈173 MB

**Priority**: P0
**Estimate**: L

---

### US-030: Air-gapped offline bundle and clinic installability
**As a** clinic operator
**I want to** deploy VetAssistant using an air-gapped offline installation bundle with no Maven/JDK/internet on clinic hosts
**So that** the appliance runs locally inside clinic LAN even during total internet outages

**Acceptance Criteria**:
- [ ] Given clinic hosts, prebuilt containers are deployed via docker save/docker load and `--no-build` production compose; zero Maven/JDK/git/internet is required
- [ ] Given portable USB/setup bundle, offline installation operates entirely within clinic LAN even during total internet outage; zero outbound telemetry
- [ ] Given bind-mounted TLS `./certs/keystore.p12` with parameterized SAN generator, deployment works without rebuilding app image

**Priority**: P1
**Estimate**: M

---

### US-031: Browser-only zero-ops LAN UI and consultation screens
**As a** veterinary surgeon/technician
**I want to** use the browser-only Chrome/Edge LAN UI with a consent→recording→review flow per room
**So that** no software install/driver/daemon is needed on the clinic Windows PMS workstation

**Acceptance Criteria**:
- [ ] Given clinic Windows PMS workstation, browser-only Chrome/Edge LAN access runs with zero software installs, drivers, or background daemons; UI served at `https://vetscribe.lan:8443` or LAN IP
- [ ] Given `/rooms/{roomId}`, the three-screen flow consent→recording→review exists; Screen 1 consent/species tiles, Screen 2 recording cockpit controls Start/End/Cancel and gain/mic controls, Screen 3 review/dictation/export panels
- [ ] Given zero-auth LAN perimeter, no accounts/login are required; consent gate remains independent
- [ ] Given deferred v1.1 conveniences, RMS VU-meter/self-test playback, live interim transcript strip, pause/resume controls, tablet chip controls, and rich edit popovers are not included in v1.0 UI; core controls remain present

**Priority**: P1
**Estimate**: M
