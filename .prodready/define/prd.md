# Product Requirements Document (PRD)

## 1. Executive Summary

**Product**: VetAssistant
**Problem**: Companion-animal clinicians work with hands busy examining/restraining animals, making keyboard transcription impractical. Manual PMS transcription consumes 25–35% of clinicians’ hours, causing backlogs, after-hours overtime, and burnout.
**Solution**: VetAssistant is a 100% on-premise offline clinic LAN appliance that captures consent-gated spoken triadic dialogue, transcribes locally (whisper.cpp + Silero VAD v5), deterministically extracts species-conditioned clinical metrics with Fail-Safe guards, synthesizes a concise SOAP draft via llama.cpp/Bielik, requires clinician approval, and exports dual-format clipboard text ready to paste into clinic PMS. It is an administrative scribe, not a clinical decision-maker.
**Target Users**: Veterinary surgeons (primary authors/approvers), veterinary technicians/nurses (support), owners (consent-givers, not app users).
**Success Metric**: ≥75% notes approved with zero edits; ≥99.5% critical metric accuracy; zero S/O hallucinations; Dialogue Word Recall ≥99%; Phantom Text Rate 0.0%; 100% consent-before-capture; Time-to-Chart ≤90 s; RAM-only privacy.

## 2. Goals & Non-Goals

### Goals
- Consent-gated hands-free spoken-to-SOAP documentation in <10 seconds; Time-to-Chart ≤90 s
- Deterministic species-conditioned metrics with Fail-Safe invariants and zero numerical hallucinations
- Mandatory clinician approval then one-click dual-format clipboard export
- 100% offline sovereignty and RAM-only zero-persistence privacy
- Multi-room support (3 rooms), per-room tab lease, audit/health/diagnostics endpoints, clinician-only dictation exception, Screen 3 dictation controls, and all three hardware profiles in v1.0

### Non-Goals
- No cloud/VPS/sync, outbound telemetry, recurring API fees; clipboard-only PMS integration, no PMS API/write-back
- No autonomous clinical decision-making/treatment recommendations
- No patient/owner identity fields or local patient database/history archive
- No animal-sound/non-speech classification
- No billing, scheduling, accounts/admin auth, native mobile app, ghost autocomplete, voice biometrics, OCR/lab analysis
- No persistent clinical export files; v1.0 excludes dictaphone upload, cooperative multi-device co-editing, foot pedal, multi-language UI, specialized worksheets

## 3. User Personas

### Persona 1: Veterinary Surgeon
- **Context**: Sole practitioner or rotating surgical team member; hands busy examining/restraining animals; dictates findings aloud, reviews/approves SOAP, exports via clipboard (Ctrl+V) into PMS (Klinika XP/Wet-System/Vetlink).
- **Pain Point**: Keyboard typing impractical during consultations; manual transcription consumes 25–35% of hours and creates after-hours administrative overhead.
- **Desired Outcome**: Deterministic accurate SOAP draft in <10 seconds, approved without edits, paste-ready into patient chart.

### Persona 2: Veterinary Technician/Nurse
- **Context**: Exam-table support; initiates sessions, speaks vital signs aloud, adjusts clinical chips on auxiliary tablet/screen, double-checks handwritten notes.
- **Pain Point**: Manual transcription/note double-checking slows consultations.
- **Desired Outcome**: Reliable mic calibration, consent/revocation controls, Fail-Safe chip verification, tab lease safety.

_Owners are consent-givers, not app users; oral consent gates capture and withdrawal triggers immediate RAM purge._

## 4. Functional Requirements

### FR-1: Consent & Capture Gate
- Screen 1 versioned Polish consent clause v1.3 with GDPR/RODO citations (Art. 13, Art. 9(2)(h), Art. 7§3); checkbox locks Start until consent registered; backend refuses capture without consent (close code 4403, rejects transition out of AWAITING_CONSENT); withdrawal anytime halts capture, closes WS, purges RAM <1.0 s, banner cites Art. 17, CONSENT_REVOKED refuses ingestion
- Species tiles Pies/Kot/Inne condition norms/prompts (rabbits/exotics wide conservative bands); browser AudioWorkletNode Float32 48 kHz PCM → secure WebSocket → 16 kHz mono volatile ring buffer (30-min cap); gain trim 1.0×–8.0× default 4.0× persisted client-side; room-noise calibration transient RAM pre-consent; Start/End/Cancel lifecycle with race-free drain/trailing-tail flush
- Clinician-only post-visit dictation exception after consent declined/revoked: AWAITING_APPROVAL clinicianOnly=true, oralConsent=null, audited CLINICIAN_NOTE_STARTED, /ws/audio locked, regeneration 409 CLINICIAN_NOTE_NO_TRANSCRIPT, dictation/approval/export/purge
**Acceptance**: consent enforcement 100%, purge <1.0 s, capture refused without consent, recall ≥99%.

### FR-2: Transcription & SOAP Synthesis
- Live incremental whisper.cpp ASR + Silero VAD v5 segmentation (pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s, spectral fallback)
- Words-only confidence gates (no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4) silently discard non-speech; dedup preserves punctuation/decimals; bounded queue/concurrency limiter; partial inference skipped/preempted when finalized inference queued
- Post-recording llama.cpp/Bielik synthesis strictly after recording ends with configurable inference parameters; FIFO coordination across profiles; solo-vulkan swap cleanup; re-runnable before approval; role attribution maps owner narratives to professional 3rd-person S and clinician findings to A/P; zero hallucination in S/O
**Acceptance**: Dialogue Word Recall ≥99%, Phantom Text 0.0%, Time-to-SOAP ≤30 s RTX/hybrid single-room / ≤45 s queued 3-room FIFO; solo-vulkan ≤70 s typical / ≤120 s cap.

### FR-3: Fail-Safe Metric Extraction
- Deterministic species-conditioned Row 1 metrics (weight kg/grams converted, rectal temp °C, HR/pulse bpm, respiration /min, systolic BP mmHg Cat, pain 0–10 Dog/Cat, behavior BAR/QAR/LAQ)
- Row 2 extended metrics always visible (CRT, mucous membranes, dehydration %, BCS/MCS 1–9, systolic BP Dog/Other, lymph nodes, heart auscultation synced Levine I–VI murmur grade, lungs, abdomen, head/oral, skin/coat); SpO₂ excluded as crucial chip; vet-added custom parameters
- Fail-Safe invariants: missing/impossible `--`, out-of-species amber `⚠`, manual edits marked `✎` never overwritten; LLM prohibited from guessing missing vitals; decimals preserved; interactive chips verify, basic edits persist 1:1, custom params RAM-only
**Acceptance**: critical metrics accuracy ≥99.5%, zero numeric/decimal shift errors, Fail-Safe compliance.

### FR-4: Clinician Review, Dictation, Approval & Export
- Screen 3 S/O/A/P review panels; edits persist volatile server-side 1:1 in export; Screen 3 dictation controls Nagraj + Right Ctrl push-to-talk targeted clips; approved lock 403 SOAP_APPROVED_LOCKED; sidecar errors 503/504; zero disk persistence
- Mandatory clinician approval locks export; approval logs NOTE_APPROVED and purges RAM <1.0 s; raw unverified LLM never injected into PMS; one-click dual-format clipboard export text/html + text/plain reflecting approved edits and SRW/VeNom codes; per-section plain-text copy
- Diagnosis coding core slice: srw-vet-pl.csv loaded in ConcurrentHashMap (550+ entries, <0.5 ms), grounded codes in export, unknown rejected DIAGNOSIS_CODE_UNKNOWN, ICD-10 unused; suggestion/adjudication/search UI deferred
**Acceptance**: ≥75% zero-edit approval, ≤10% edit distance, 100% dual export, HITL enforcement.

### FR-5: Privacy, Audit & Runtime
- 100% RAM-only clinical data; purge on approval/revocation/cancel; solo-vulkan swap-gate cleanup; append-only anonymized audit.log technical fields only; /api/audit/logs (P0), /api/health (P1), /api/diagnostics/asr (P1)
- Multi-room up to 3 concurrent rooms `/rooms/1..3` with isolated buffers/transcripts and FIFO synthesis; room dashboard Gabinet 1–3; volatile per-room tab lease lock banner/safe takeover; zero-auth LAN perimeter
- TLS HTTPS/WSS 8443 PKCS12 keystore bind-mounted `./certs/keystore.p12` + fallback + parameterized SAN generator; HTTP 8080 redirect; getUserMedia microphone permission; Docker profiles all ship v1.0 delivery order rtx-hybrid → solo-vulkan → rtx-cuda respecting VRAM/RAM ceilings; air-gapped offline bundle docker save/load + `--no-build` compose zero Maven/JDK/internet; browser-only Chrome/Edge LAN UI consent→recording→review with zero installs/drivers/daemons
**Acceptance**: privacy 100%, audit evidence readable, 3-room audio RAM ≈173 MB, tab lease prevents silent overwrite.

## 5. Non-Functional Requirements

- **Performance**: 1–3 exam rooms/appliance, up to 3 concurrent browser clients, 15–30 consultations/day/room (~45–90/day per 3-room host); audio buffers ~173 MB total; VAD/queue ≤15 MB; JVM heap -Xms256m -Xmx1280m; ASR RTF rtx-cuda ≤0.10/drain ≤1.5 s; rtx-hybrid/solo-vulkan ≤0.35; dictionary lookup <0.5 ms; RAM purge <1.0 s; VRAM rtx-cuda ≤10 GB + ≥2 GB buffer
- **Security**: EU GDPR/RODO (Poland) Art. 13, Art. 9(2)(h), Art. 7§3, Art. 17; consent-before-capture server-enforced; zero-auth LAN perimeter + tab lease; TLS 8443; anonymized audit zero PII/clinical data; RAM-only zero-persistence; no telemetry/cloud
- **Availability**: on-premise clinic LAN appliance; full operation during internet outages; all three hardware profiles in v1.0 delivery order
- **Budget**: $0/month recurring cloud/API/SaaS/telemetry costs; $0 proprietary licensing (MIT/Apache-2.0/BSD only, AGPL-3.0 forbidden); one-time hardware purchase ~$400–$650 per clinic appliance; dev workstation GMKtec K12 32 GB + RTX 4070 Ti Super 16 GB

## 6. Data Model Summary

### Entities
- **Session**: volatile UUID, roomId 1–3, species Dog/Cat/Other, consent state/clause v1.3, clinicianOnly/oralConsent null, recordingState, leaseToken, approval status
- **TranscriptSegment**: session ref, ordered text preserving punctuation/decimals, utterance times, speakerRole, confidenceAccepted
- **ClinicalMetric**: session ref, canonicalName, row, valueText/status (VALID, MISSING, IMPOSSIBLE, OUT_OF_SPECIES_NORM), amber warning, editMark ✎, source, crucial/custom flags
- **SoapDraft**: session ref unique, S/O/A/P strings, approved flag/timestamp, revisionCount
- **DiagnosisCatalogEntry + DiagnosisCodeEntry**: static srw-vet-pl.csv catalog fields (550+ entries), grounded code entries, validated flag
- **AuditEvent**: append-only technical fields eventId, timestamp, sessionId, eventType, durationSeconds, purgeLatencyMs, status, consent clause version; no PII/clinical data
- **RoomContext / AudioRingBuffer / TabLease**: volatile runtime per-room structures for isolated buffers (~57 MB max each), FIFO synthesis queue, leaseToken/lock banner

### Key Relationships
- Session 1:1 SoapDraft; Session 1:N TranscriptSegment, ClinicalMetric, DiagnosisCodeEntry, AuditEvent
- DiagnosisCodeEntry N:1 DiagnosisCatalogEntry
- RoomContext 1:0..1 Session, 1:1 AudioRingBuffer, 1:1 TabLease
- Database=NONE, ORM=NONE; runtime state volatile Java 25 Records/DTOs; schema.sql reference DDL only; only append-only audit.log persisted; no patient/owner identity entity

## 7. Scope & Timeline

- **MVP Features**: consent gate/species tiles/withdrawal purge; browser audio capture/gain/calibration; live whisper.cpp/Silero VAD ASR with gates/dedup/drain; llama.cpp/Bielik SOAP synthesis/role attribution; Fail-Safe metrics; Screen 3 review/edit/dictation controls; clinician-only dictation exception; mandatory approval + dual clipboard export; diagnosis coding core slice; RAM-only privacy/audit endpoints; multi-room 3 rooms + tab lease/room dashboard; TLS 8443; Docker profiles rtx-hybrid→solo-vulkan→rtx-cuda; air-gapped offline bundle; browser-only LAN UI
- **Future Features**: RMS VU-meter/self-test playback/full mic modal UX; tablet chip controls/popovers; SRW suggestion/adjudication/search UI; symptom chips specialty tags; live transcript strip/pause/resume; dictaphone upload; cooperative multi-device co-editing; foot pedal; EN/UKR locales; Triadan dental/echo worksheets
- **Timeline**: no fixed deadline; phased ProdReady gates with 5–6 focused hours/day; 18-phase/20-sprint roadmap; milestones from gate completion/hardware/clinic validation
- **Team**: solo Fullstack/AI Engineer + Google Antigravity agents; no separate ops/UI/clinical validation team

## 8. Open Questions & Risks

- Diagnosis coding core slice is conditional pending confirmation whether professional SOAP requires grounded codes; suggestion/adjudication/search UI deferred to v1.1
- Clinic pilot schedule/access undocumented; pilot timing depends on clinic hardware, microphone acoustics, and local PMS clipboard verification
- Hardware profile validation complexity: rtx-hybrid requires AMD Vulkan driver (`/dev/dri`) plus NVIDIA RTX CUDA/CDI/SELinux setup; benchmark/time-to-SOAP budgets depend on RTX/CUDA and AMD/Vulkan environments
- ONNX Runtime native compatibility with glibc Eclipse Temurin 25 JRE; Alpine/musl variants may lack JNI support
- ASR gate thresholds/calibration must be tuned against recall/phantom fixtures for ≥99% recall and 0.0% phantom text
- Solo engineer capacity with broad scope; CI gaps (lint + unit/integration only, no E2E/Docker build lane, no deploy workflow, `.prodready/verify/` absent)

## 9. References

- Vision: `vision.md`
- Constitution: `constitution.md`
- Detailed user stories: `requirements/user-stories.md`
- Data model details: `data-model/entities.md`
- Reference schema: `data-model/schema.sql`
- Test scenarios: `test-scenarios/*.feature`
- Constraints: `constraints.md`
- Assets: `assets/srw-vet-pl.csv`, `assets/Baza Terminologii Weterynaryjnej dla ASR.txt`, `assets/Gen-Wet_women+men_4_min.wav`, `assets/vetscribe-human-voice.wav`, `assets/skryba-ui-mockup.html`
