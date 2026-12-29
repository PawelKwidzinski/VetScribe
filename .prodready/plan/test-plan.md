# Test Plan

## Testing Strategy

### Test Pyramid

```
        /\
       /  \  E2E (10%)
      /----\
     /      \  Integration (30%)
    /--------\
   /          \  Unit (60%)
  /-----------\
```

## Unit Tests

**Coverage Target**: 80%+
**Framework**: JUnit Jupiter + AssertJ + Mockito
**Location**: `tests/unit/`

| Module | What to Test |
|--------|--------------|
| consent | consent clause v1.3 gate, registration validation, withdrawal purge <1.0 s, clinician-only exception flags |
| audioingest | WebSocket PCM resampling 48 kHz -> 16 kHz mono PCM16, ring buffer 30-min cap, frames refusal close code 4403 |
| asrorchestration | Silero VAD thresholds 250/300/900/10s, whisper orchestration, confidence gates 0.6/-1.0/2.4, dedup punctuation/decimals, queue cap 16 preemption, race-free drain |
| notegeneration | llama.cpp/Bielik orchestration, role attribution owner->S clinician->A/P, colloquial normalization, zero hallucination S/O, FIFO coordination, solo-vulkan swap-gate cleanup |
| metrics | deterministic species-conditioned Row1/Row2 extraction, Fail-Safe `--` / amber `⚠` / `✎` invariants, edit protection, custom params, decimal conservation 38,6/14,2 |
| dictionary | srw-vet-pl.csv ConcurrentHashMap loader ~550+ entries lookup <0.5 ms, DIAGNOSIS_CODE_UNKNOWN validation, ICD-10 unused |
| session/rooms | volatile session records species Dog/Cat/Other, room contexts `/rooms/1..3`, tab lease atomic takeover |
| privacy | RAM purge helper, purgeLatencyMs <1.0, append-only anonymized audit.log writer, RAM_PURGED_SUCCESS evidence, no PII/clinical fields |
| config/tls | `.env`/YAML profile presets, PKCS12 keystore bind-mount fallback, SAN generator, HTTPS/WSS 8443 + HTTP :8080 redirect |

## Integration Tests

**Framework**: Spring Boot integration tests (Testcontainers where applicable)
**Location**: `tests/integration/`

**What to Test**:
- OpenAPI REST endpoints request -> response per `api/openapi.yaml`
- WebSocket `/ws/audio` and `/ws/dictation` contracts, consent gate close code 4403, approved lock 403, sidecar errors 503/504
- SSE multiplexed `/api/events` stream updates
- RAM-only privacy lifecycle purge <1.0 s on approval/revocation/cancel, audit.log sanitized evidence
- Room contexts `/rooms/1..3`, tab lease atomic takeover without clobbering active visit state
- Profile FIFO synthesis coordination rtx-cuda `--parallel 1`, rtx-hybrid `2..3`, solo-vulkan sequential swap cleanup
- Database operations: N/A (`Database=NONE`, `ORM=NONE`, volatile RAM records only)
- Authentication flow: N/A (zero-auth LAN perimeter; consent gate independent, tab lease concurrency guard)

### API Test Cases

### Consent & Session Endpoints
- [ ] GET `/api/consent/clause` - consent clause v1.3 with GDPR/RODO citations
- [ ] POST `/api/sessions` - create AWAITING_CONSENT session; invalid payload 400
- [ ] PUT `/api/sessions/{sessionId}/species` - Dog/Cat/Other conditioning; Other wide conservative bands
- [ ] POST `/api/sessions/{sessionId}/consent` - clause v1.3 success; invalid clause 400 CONSENT_CLAUSE_INVALID; transition refused without consent
- [ ] POST `/api/sessions/{sessionId}/consent/revoke` - CONSENT_REVOKED, purge <1.0 s, banner RODO Art. 17, RAM_PURGED_SUCCESS audit; frames refused after revocation
- [ ] POST `/api/sessions/clinician-note` - clinicianOnly=true oralConsent=null AWAITING_APPROVAL, CLINICIAN_NOTE_STARTED audit, `/ws/audio` locked
- [ ] GET `/api/sessions/{sessionId}` - session found; not found 404

### Recording & Audio Endpoints
- [ ] POST `/api/sessions/{sessionId}/recording/start` - consent required 403 CONSENT_REQUIRED; success RECORDING
- [ ] POST `/api/sessions/{sessionId}/recording/end` - race-free drain ≤1.5 s rtx-cuda RTF≤0.35 hybrid/solo; synthesis draft/metrics volatile RAM; FIFO coordination; sidecar 503/504
- [ ] POST `/api/sessions/{sessionId}/recording/cancel` - purge <1.0 s RAM_PURGED_SUCCESS
- [ ] GET `/api/sessions/{sessionId}/transcript` - ordered transcript segments preserving punctuation/decimals; no phantom text
- [ ] WebSocket `/ws/audio` - consent absent close code 4403; frames refused outside RECORDING/CONSENT_REVOKED; encrypted WSS 8443
- [ ] WebSocket `/ws/dictation` - targeted clip transient RAM zero disk clinician-only; 403 SOAP_APPROVED_LOCKED; 503/504 ASR sidecar errors
- [ ] SSE `/api/events` - multiplexed SSE stream updates

### Metrics Endpoints
- [ ] GET `/api/sessions/{sessionId}/metrics` - Row1/Row2 always visible species norm hints amber warnings `--`
- [ ] PUT `/api/sessions/{sessionId}/metrics/{metricId}` - manual correction persists volatile RAM editMark `✎` source MANUAL 1:1 export; approved lock 403 SOAP_APPROVED_LOCKED
- [ ] POST `/api/sessions/{sessionId}/metrics/custom` - SpO2 custom chip accepted RAM-only purge no audit.log/disk clinical content

### SOAP, Approval & Export Endpoints
- [ ] GET `/api/sessions/{sessionId}/soap` - synthesized draft found; 404 not found
- [ ] PUT `/api/sessions/{sessionId}/soap` - clinician edits persist volatile RAM revisionCount/lastModifiedAt 1:1 export; approved lock 403 SOAP_APPROVED_LOCKED
- [ ] POST `/api/sessions/{sessionId}/soap/regenerate` - re-runnable before approval; clinician-only no transcript 409 CLINICIAN_NOTE_NO_TRANSCRIPT; approved lock 403; sidecar 503/504
- [ ] POST `/api/sessions/{sessionId}/approve` - explicit confirmed approval NOTE_APPROVED; approved export snapshot transient RAM; buffers purged <1.0 s RAM_PURGED_SUCCESS
- [ ] GET `/api/sessions/{sessionId}/export` - approved payload `html`, `plain`, `sectionPlain` reflecting approved edits and SRW/VeNom codes; snapshot purged after delivery; unapproved 403 EXPORT_NOT_APPROVED

### Diagnosis Endpoints
- [ ] GET `/api/diagnosis/catalog` - paginated catalog entries 550+, lookup <0.5 ms, ICD-10 unused
- [ ] GET `/api/diagnosis/catalog/{srwCode}` - found catalog entry; unknown 404 NotFound
- [ ] POST `/api/sessions/{sessionId}/diagnosis-codes` - valid code derived fields validated=true; unknown 400 DIAGNOSIS_CODE_UNKNOWN; approved lock 403
- [ ] GET `/api/sessions/{sessionId}/diagnosis-codes` - validated grounded codes 1:1 approved export

### Audit & Diagnostics Endpoints
- [ ] GET `/api/audit/logs` - readable anonymized audit fields eventId timestamp sessionId eventType durationSeconds purgeLatencyMs status consentClauseVersion; no PII/clinical content; consent clause ref; RAM_PURGED_SUCCESS evidence; pagination/query filter
- [ ] GET `/api/health` - profile status rtx-hybrid/solo-vulkan/rtx-cuda, sidecar statuses, deployment smoke verification
- [ ] GET `/api/diagnostics/asr` - partial inference counters isolated from finalized RTF metrics; profile/runtime status, queue capacity 16 pending count, finalizedRTF drainLatencyMs

### Rooms & Tab Lease Endpoints
- [ ] GET `/api/rooms` - Gabinet 1-3 dashboard status occupancy/tab lease/session state; zero-auth no accounts/login
- [ ] GET `/api/rooms/{roomId}` - room status found; not found 404
- [ ] POST `/api/rooms/{roomId}/lease` - volatile leaseToken created; conflicting browser 409 ROOM_LOCKED lock banner blocks silent overwrite/pause
- [ ] POST `/api/rooms/{roomId}/lease/takeover` - atomic leaseToken update without clobbering active visit data/state
- [ ] DELETE `/api/rooms/{roomId}/lease` - volatile lease released; lease tokens volatile only

## E2E Tests

**Framework**: Playwright Java
**Location**: `tests/e2e/`

**What to Test**:
- Critical user flows and happy paths from `.prodready/define/test-scenarios/*.feature`

### E2E Scenarios
- [ ] Consent flow: Screen 1 clause v1.3 GDPR/RODO citations, checkbox gate Start disabled, consent registered, revocation banner RODO Art. 17, clinician-only exception
- [ ] Audio capture flow: Screen 2 gain trim/calibration mic preflight, AudioWorklet PCM WSS 8443, Start/End/Cancel purge <1.0 s, consent refusal close code 4403
- [ ] Transcription/SOAP flow: VAD segmentation thresholds, whisper gates dedup, race-free drain, Bielik synthesis role attribution normalization, FIFO coordination/swap cleanup
- [ ] Metrics flow: Row1/Row2 chips species norm hints amber `⚠` warnings `--` edit mark `✎` protection, manual correction, custom SpO2 chip
- [ ] Screen 3 review flow: S/O/A/P edits, Nagraj/Right-Ctrl dictation controls, approval purge, dual ClipboardItem export, per-section plain copy, diagnosis code panel
- [ ] Runtime/privacy flow: RAM-only purge approval/revocation/cancel, audit logs, health/diagnostics endpoints, `/rooms/1..3` rooms dashboard, tab lease lock banner/safe takeover, TLS 8443, profiles offline bundle, browser-only LAN UI deferred affordances absent

## Test Data

### Fixtures
- Dialogue fixtures: `assets/Gen-Wet_women+men_4_min.wav`, `assets/vetscribe-human-voice.wav` tuned for Dialogue Word Recall >=99%, Phantom Text Rate 0.0%
- Catalog fixture: `assets/srw-vet-pl.csv` in-memory ConcurrentHashMap ~550+ entries lookup <0.5 ms
- ASR prompt fixture: `assets/Baza Terminologii Weterynaryjnej dla ASR.txt`
- In-memory fixtures for consent clause v1.3 citations, decimal transcript values (`38,6`, `14,2`), metric norms Dog/Cat/Other, and audit sanitized fields

### Seed Data
Database=NONE/ORM=NONE; no DB seed required. Use fixture loaders for assets CSV/WAV and volatile in-memory records prepared in test setup.

## CI Integration

Tests run on every PR:
1. Lint check: Spotless/Checkstyle
2. Compile/type check: Maven Java compile `mvn compile`
3. Unit tests: JUnit Jupiter + AssertJ + Mockito
4. ArchUnit module boundaries/no cycles check
5. Integration tests: Spring Boot integration tests + Testcontainers where applicable
6. E2E tests: Playwright Java when test environment available (Build phase extends CI with E2E and Docker build lanes per design `tech-stack.md`)

## Traceability

| User Story | Feature File | E2E Test |
|------------|--------------|----------|
| US-001 | consent-capture.feature | consent-capture.java |
| US-002 | consent-capture.feature | consent-capture.java |
| US-003 | consent-capture.feature | consent-capture.java |
| US-004 | consent-capture.feature | consent-capture.java |
| US-005 | consent-capture.feature | consent-capture.java |
| US-006 | consent-capture.feature | consent-capture.java |
| US-007 | transcription-soap.feature | transcription-soap.java |
| US-008 | transcription-soap.feature | transcription-soap.java |
| US-009 | transcription-soap.feature | transcription-soap.java |
| US-010 | transcription-soap.feature | transcription-soap.java |
| US-011 | transcription-soap.feature | transcription-soap.java |
| US-012 | metric-extraction.feature | metric-extraction.java |
| US-013 | metric-extraction.feature | metric-extraction.java |
| US-014 | metric-extraction.feature | metric-extraction.java |
| US-015 | metric-extraction.feature | metric-extraction.java |

| US-016 | review-export.feature | review-export.java |
| US-017 | review-export.feature | review-export.java |
| US-018 | review-export.feature | review-export.java |
| US-019 | review-export.feature | review-export.java |
| US-020 | review-export.feature | review-export.java |
| US-021 | runtime-privacy.feature | runtime-privacy.java |
| US-022 | runtime-privacy.feature | runtime-privacy.java |
| US-023 | runtime-privacy.feature | runtime-privacy.java |
| US-024 | runtime-privacy.feature | runtime-privacy.java |
| US-025 | runtime-privacy.feature | runtime-privacy.java |
| US-026 | runtime-privacy.feature | runtime-privacy.java |
| US-027 | runtime-privacy.feature | runtime-privacy.java |
| US-028 | runtime-privacy.feature | runtime-privacy.java |
| US-029 | runtime-privacy.feature | runtime-privacy.java |
| US-030 | runtime-privacy.feature | runtime-privacy.java |
| US-031 | runtime-privacy.feature | runtime-privacy.java |

