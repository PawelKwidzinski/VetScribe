# Vision

## Problem Statement
Companion-animal veterinary clinicians examine and restrain patients with hands busy, making keyboard transcription impractical. Manual transcribing consultations into clinic PMS systems consumes 25–35% of clinicians’ working hours, leading to consultation backlogs, after-hours administrative overtime, and burnout. During each visit, a chaotic triadic interaction occurs: owners give unstructured, colloquial, emotionally charged narratives about symptoms; patients communicate non-verbally; clinicians/technicians verbalize anatomical findings, clinical metrics, and assessments aloud. VetAssistant must capture that spoken dialogue, extract species-specific clinical parameters accurately, and distill it into a concise professional veterinary SOAP record ready to paste into the patient chart in under 10 seconds without touching the keyboard. Consent-before-capture, Fail-Safe numerical integrity, 100% on-premise offline sovereignty, and zero-persistence RAM-only privacy are essential.

## Target Users
- **Veterinary Surgeon**: primary decision-maker and author; dictates findings aloud, reviews/approves the SOAP note, exports via clipboard (Ctrl+V) into clinic PMS systems such as Klinika XP, Wet-System, or Vetlink; holds legal responsibility for approved note.
- **Veterinary Technician/Nurse**: supporting user; initiates sessions, speaks vital signs aloud, adjusts clinical chips via auxiliary tablet/screen, double-checks handwritten notes.
- Owners are consent-givers, not app users: oral consent gates audio capture and can be withdrawn at any time.
- Launch audience: solo practices and small companion clinics (2–4 rotating surgeons, 1–3 exam rooms), companion-animal medicine dogs/cats/exotics under Other species tile, booked and walk-in appointments, browser-only Chrome/Edge LAN access (`https://vetscribe.lan:8443`), zero accounts/login, offline air-gapped appliance, zero-ops UX.

## Core Value Proposition
Turn chaotic spoken triadic veterinary dialogue into a concise professional veterinary SOAP record with flawlessly extracted species-specific clinical metrics — ready to paste into the patient chart in <10 seconds without touching the keyboard. Pillars:
1. Colloquial → clinical SOAP synthesis: owner narratives (colloquial, emotional, unstructured) distilled into concise professional 3rd-person prose in Section S; clinician diagnostic evaluation becomes Sections A and P; role attribution resolved from a single acoustic stream.
2. Flawlessly extracted species-conditioned metrics (Objective O): deterministic extraction of critical metrics with Fail-Safe invariants — zero numerical hallucinations, missing/impossible values rendered `--`, amber review warnings for values outside species norms, manual edits protected from ASR overwrites.
3. Instant PMS-ready export: one-click dual-format clipboard export (text/html + text/plain) after mandatory clinician approval, enabling Ctrl+V into clinic PMS.
Administrative documentation scribe, not clinical decision-maker; accountability stays with the licensed veterinarian.

## Success Metrics
- Critical Metrics Accuracy ≥99.5%; zero numerical/decimal shift errors
- Zero-Hallucination Rate in Sections S/O: 0.0%; all facts grounded in transcript
- Fail-Safe compliance: missing/impossible/out-of-species values handled as `--` or amber `⚠`; manual edits protected
- Dialogue Word Recall ≥99% (2 speakers, quiet room 1 m); Phantom Text Rate 0.0%
- Time-to-SOAP: solo-vulkan ≤70 s typical / ≤120 s cap; RTX/hybrid ≤30 s single-room / ≤45 s queued 3-room FIFO; measured RTX ≈10.5–12.3 s, solo median ≈68 s for 4.5-min consult
- ASR RTF: rtx-cuda ≤0.10, end-of-visit drain ≤1.5 s; rtx-hybrid/solo-vulkan ≤0.35; dictionary lookup 550+ SRW entries queried <0.5 ms
- Consent-before-capture enforcement 100%; consent revocation purge latency <1.0 s; RAM purge latency <1.0 s; append-only audit.log technical timestamps only, 0 PII/clinical data
- Edit Distance Ratio ≤10% characters edited; One-Click Acceptance Rate ≥75% notes approved with zero edits; mandatory HITL export disabled until clinician approval
- Daily Practice Coverage ≥80% routine consultations documented; throughput 15–30 consultations/day/room; Time-to-Chart ≤90 s (6–8 min reduction); after-hours charting reduction ≥75%
- Dual-format clipboard export 100% approved notes produce text/html + text/plain simultaneously; per-section plain-text copy works; unknown diagnosis codes rejected DIAGNOSIS_CODE_UNKNOWN
- Runtime stability: 3-room audio RAM ≈173 MB, VAD/queue ≤15 MB; JVM heap -Xms256m -Xmx1280m; VRAM ceilings rtx-cuda ≤10 GB + ≥2 GB buffer
- Privacy sovereignty: 100% RAM-only processing; no persistent audio/transcript files on disk

## MVP Scope

### Must Have (MVP)
- Consent gate (Screen 1): versioned Polish consent clause v1.3 with GDPR/RODO legal citations, confirmation checkbox locking Start until consent registered, zero identity fields
- Species selector tiles (Pies/Kot/Inne): species-conditioned norms and prompt context; rabbits/exotics under Other with wide conservative review bands
- Consent withdrawal control throughout recording: immediate RAM purge <1.0 s, WebSocket close, return to Screen 1 with confirmation banner; server state refuses ingestion
- Browser audio capture: AudioWorkletNode 48 kHz Float32 PCM → secure WebSocket → volatile per-room RAM ring buffer (30-min cap); gain trim 1.0×–8.0× step 0.5 default 4.0× persisted client-side; automatic room-noise speech-floor calibration (~10 s); Start/End/Cancel lifecycle
- Live incremental ASR: whisper.cpp configurable models fed 16 kHz mono audio through Silero VAD v5 utterance segmentation (pre-roll 250 ms, silence-flush ~900 ms, max-segment 10 s); words-only confidence gates silently discard non-speech hypotheses; dedup preserves punctuation/decimals; race-free end-of-visit drain/trailing-tail flush; bounded queue/concurrency limiter
- Post-recording SOAP synthesis: llama.cpp + configurable Bielik model (Bielik-11B-Q4 RTX or minitron-Bielik-7B-Q5 iGPU), FIFO queue, synthesis strictly after recording ends, re-runnable before approval; role attribution from single transcript stream; colloquial owner narratives → professional 3rd-person clinical prose
- Deterministic species-conditioned crucial parameter extraction:
  - Row 1 (Basic): body weight (kg, grams converted), rectal temp (°C), HR/pulse (bpm), respiration rate (/min), systolic BP (mmHg for Cat), pain score (0–10 Dog/Cat), behavior (BAR/QAR/LAQ)
  - Row 2 (Extended, always visible): CRT (s), mucous membranes, dehydration %, BCS (1–9), MCS (1–9), systolic BP (Dog/Other), lymph nodes, unified heart auscultation (“Serce” synced Levine I–VI murmur grade), lung auscultation, abdomen, head & oral cavity, skin & coat
  - Fail-Safe invariants: missing/impossible/out-of-absolute values `--`; within absolute but outside species norms amber review `⚠`; manual edits marked `✎` never overwritten by ASR; SpO₂ deliberately excluded as crucial chip; vet-added custom parameters
- Interactive chips displayed for verification with species norm hints; owner-reported symptom capture feeding Section S
- Screen 3 dictation controls: Nagraj button + Right Ctrl push-to-talk targeted S/O/A/P dictation clip capture/transcribe; approved lock 403 SOAP_APPROVED_LOCKED; sidecar errors 503/504; zero disk persistence
- Clinician-only post-visit dictation exception after consent declined/revoked consent: new AWAITING_APPROVAL session clinicianOnly=true, oralConsent=null, audited CLINICIAN_NOTE_STARTED, `/ws/audio` locked, regeneration disabled 409 CLINICIAN_NOTE_NO_TRANSCRIPT, dictation/approval/export/purge
- Clinical coding core slice (conditional): in-memory SRW/VeNom dictionary loaded at boot from `srw-vet-pl.csv` into ConcurrentHashMap (<0.5 ms), grounded diagnosis codes in export, server validating unknown codes rejected DIAGNOSIS_CODE_UNKNOWN; suggestion/adjudication/search UI deferred
- Mandatory clinician approval (Human-in-the-Loop) before export; export buttons disabled until approved; all manual/dictated edits persist server-side and appear 1:1 in approved export
- One-click dual-format clipboard export: simultaneous text/html + text/plain reflecting approved S/O/A/P edits and SRW/VeNom codes; per-section plain-text copy buttons
- 100% RAM-only processing; zero persistent audio/transcript files; instant purge <1.0 s on approval, consent withdrawal, cancellation; guaranteed LLM swap-gate VRAM cleanup on solo-vulkan
- Browser-only Chrome/Edge LAN UI: JTE/HTMX/Alpine/Tailwind; `https://vetscribe.lan:8443` or LAN IP; TLS HTTPS/WSS 8443 PKCS12 keystore bind-mounted `./certs/keystore.p12` with embedded fallback + parameterized SAN generator; HTTP 8080 redirect
- Multi-room support up to 3 concurrent rooms (`/rooms/1..3`, isolated audio buffers/transcript contexts, FIFO synthesis coordination); room dashboard/Gabinet 1–3 status; volatile per-room single-session tab lease with lock banner and safe takeover
- Hardware profiles all ship in v1.0: rtx-hybrid first (Whisper AMD iGPU Vulkan + LLM RTX VRAM, `--parallel 2..3`), solo-vulkan second (AMD Ryzen iGPU sequential Whisper↔Bielik swap with cleanup), rtx-cuda last (RTX 12 GB Whisper+LLM ≤10 GB VRAM + ≥2 GB buffer, `--parallel 1` FIFO); air-gapped offline bundle docker save/load + `--no-build` compose, zero Maven/JDK/internet on clinic hosts; 8 GB host RAM safety envelope, JVM heap -Xms256m -Xmx1280m, llama.cpp load-mode no host mlock
- Append-only anonymized audit.log with technical timestamps only (consent granted/revoked, session start/stop, pause/resume, ASR completed, symptom/parameter added, SOAP synthesized/regenerated, note approved, RAM purged, error), zero PII/clinical data; `/api/audit/logs` (P0), `/api/health` (P1), `/api/diagnostics/asr` (P1)
- Zero-auth LAN perimeter isolation; no accounts/password/JWT/admin user management; consent gate independent of auth

### Nice to Have (Future)
- RMS VU-meter; 3-second local self-test playback; full MicConfigModal/MicCalibrationModal UX controls
- Tablet chip controls and rich quick-edit popovers
- SRW/VeNom suggestion UI, adjudication workflow, manual search
- Reported symptom chips with specialty tags
- Live interim transcript strip; pause/resume controls
- Dictaphone audio upload (M4A/MP3/WAV)
- Cooperative multi-device co-editing
- Wireless foot pedal integration (F8/Space/F9)
- Multi-language interface (EN/UKR locales)
- Specialized clinical worksheets (Triadan dental charting, echocardiography forms)
