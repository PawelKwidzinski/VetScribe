# Data Model

**Storage boundary**: Database = NONE, ORM = NONE. All clinical entities are volatile in-memory Java 25 Records/DTOs; only append-only anonymized `audit.log` is persisted on disk. No patient/owner identity fields exist.

## Entities

### Session
- sessionId: UUID (volatile primary key; technical session identifier only)
- roomId: Integer (1–3 active room context)
- species: Enum (Dog / Cat / Other; Polish UI tiles Pies / Kot / Inne)
- consentState: Enum (AWAITING_CONSENT, CONSENT_GRANTED, CONSENT_REVOKED)
- consentClauseVersion: String nullable (versioned Polish clause v1.3)
- consentTimestamp: DateTime nullable (volatile)
- clinicianOnly: Boolean (post-visit clinician-only dictation exception)
- oralConsent: Boolean nullable (`null` in clinician-only mode)
- recordingState: Enum (RECORDING, ENDED, CANCELLED, AWAITING_APPROVAL, APPROVED, PURGED)
- leaseToken: UUID nullable (volatile per-room tab lease reference)
- startedAt: DateTime nullable (volatile)
- endedAt: DateTime nullable (volatile)
- isApproved: Boolean (HITL approval status)

### TranscriptSegment
- segmentId: UUID (volatile)
- sessionId: UUID (FK Session.sessionId)
- roomId: Integer
- sequenceOrder: Integer
- text: String (ASR transcript preserving punctuation and decimal separators; volatile)
- utteranceStartMs: Integer (Silero VAD segment start)
- utteranceEndMs: Integer (Silero VAD segment end)
- speakerRole: Enum nullable (OWNER, CLINICIAN, TECHNICIAN, UNKNOWN; resolved during synthesis)
- confidenceAccepted: Boolean (Whisper confidence gates accepted the segment)

### ClinicalMetric
- metricId: UUID (volatile)
- sessionId: UUID (FK Session.sessionId)
- canonicalName: String (weight, rectal temp, HR/pulse, respiration rate, systolic BP, pain score, behavior, CRT, mucous membranes, dehydration %, BCS, MCS, lymph nodes, heart auscultation, murmur grade, lung auscultation, abdomen, head & oral cavity, skin & coat, custom)
- row: Integer nullable (1 = Basic, 2 = Extended; null/1 for custom)
- valueText: String (rendered value, e.g. `38,6`; `--` for missing/impossible)
- numericValue: Decimal nullable
- unit: String (kg, °C, bpm, /min, mmHg, 0–10, s, %, 1–9, Levine I–VI)
- status: Enum (VALID, MISSING, IMPOSSIBLE, OUT_OF_SPECIES_NORM)
- amberWarning: Boolean (true when within absolute bounds but outside species norms)
- manuallyEdited: Boolean
- editMark: String nullable (`✎` for manually edited values protected from ASR overwrite)
- source: Enum (SPOKEN, MANUAL, CUSTOM)
- isCrucial: Boolean (SpO₂ excluded as crucial chip)
- custom: Boolean

### SoapDraft
- draftId: UUID (volatile)
- sessionId: UUID (FK Session.sessionId; unique per session)
- sectionS: String
- sectionO: String
- sectionA: String
- sectionP: String
- approved: Boolean
- approvedTimestamp: DateTime nullable
- revisionCount: Integer
- lastModifiedAt: DateTime (volatile)

### DiagnosisCatalogEntry (static in-memory catalog from `srw-vet-pl.csv`)
- srwCode: String (`Kod_SRW`; primary key)
- category: String (`Kategoria_Narządowa`)
- officialPolishName: String (`Oficjalne_Rozpoznanie_Polskie`)
- latinName: String (`Miano_Łacińskie`)
- veNomCode: String (`Odpowiednik_VeNom_Code`)
- species: String (`Gatunek`)
- diagnosticStatus: String (`Status_Diagnostyczny`)
- estimatedPrevalence: String (`Szacowana_Prewalencja`)
Loaded into `ConcurrentHashMap` keyed by `srwCode`; ~550+ entries; lookup <0.5 ms; static non-PII catalog; ICD-10 unused.

### DiagnosisCodeEntry
- diagnosisEntryId: UUID (volatile)
- sessionId: UUID (FK Session.sessionId)
- srwCode: String (FK DiagnosisCatalogEntry.srwCode)
- veNomCode: String (derived)
- officialPolishName: String (derived)
- latinName: String (derived)
- species: String (derived)
- validated: Boolean (grounded in catalog; unknown codes rejected DIAGNOSIS_CODE_UNKNOWN)

### AuditEvent (persisted append-only anonymized log)
- eventId: UUID (technical event key)
- timestamp: DateTime (technical/compliance timestamp)
- sessionId: UUID (technical session UUID; no patient identity)
- eventType: Enum (CONSENT_GRANTED, CONSENT_REVOKED, CLINICIAN_NOTE_STARTED, SESSION_START, RECORDING_PAUSE, RECORDING_RESUME, RECORDING_STOP, ASR_COMPLETED, SYMPTOM_RECORDED, PARAMETER_ADDED, SOAP_SYNTHESIZED, SOAP_REGENERATED, NOTE_APPROVED, RAM_PURGED, ERROR)
- durationSeconds: Integer nullable
- purgeLatencyMs: Decimal nullable
- status: String (e.g. `SUCCESS`, `RAM_PURGED_SUCCESS`)
- consentClauseVersion: String nullable (consent audit entry reference without PII)
- No PII/clinical fields

### RoomContext (volatile runtime per room)
- roomId: Integer (1–3, volatile primary key)
- activeSessionId: UUID nullable (FK Session.sessionId)
- synthesisQueuePosition: Integer nullable (FIFO synthesis coordination)
- tabLeaseToken: UUID nullable
- tabLocked: Boolean

### AudioRingBuffer (volatile memory structure)
- bufferId: UUID (volatile)
- roomId: Integer (FK RoomContext.roomId)
- sampleRate: Integer (16 kHz mono PCM16 after server downsampling)
- maxDurationSeconds: Integer (1800 s / 30-min cap per room)
- capacityBytes: Integer (~57 MB max per room; ~173 MB total for 3 rooms)
- frames: PCM16 frames (volatile, producer-consumer queue reference)
- isPurged: Boolean

### TabLease (volatile per-room tab lease)
- leaseId: UUID (volatile)
- roomId: Integer (FK RoomContext.roomId)
- leaseToken: UUID (volatile)
- holderTabToken: UUID (anonymous browser tab identifier; volatile)
- locked: Boolean
- lockBannerVisible: Boolean
- createdAt: DateTime volatile

## Relationships
- RoomContext 1:0..1 Session (active visit)
- RoomContext 1:1 AudioRingBuffer
- RoomContext 1:1 TabLease
- Session 1:1 SoapDraft
- Session 1:N TranscriptSegment
- Session 1:N ClinicalMetric
- Session 1:N DiagnosisCodeEntry
- Session 1:N AuditEvent (technical session UUID; audit persisted separately append-only)
- DiagnosisCodeEntry N:1 DiagnosisCatalogEntry
- Session 0..1 TabLease (active session references volatile leaseToken)
- No persisted User/Patient/Owner entity — identity fields deliberately excluded

## Indexes
- Session.sessionId (volatile unique key)
- RoomContext.roomId (volatile unique key, 1–3)
- TabLease.leaseToken / TabLease.roomId (volatile tab lock lookup)
- TranscriptSegment.sessionId + sequenceOrder (ordered transcript assembly)
- ClinicalMetric.sessionId + canonicalName (chip verification lookup)
- SoapDraft.sessionId (unique per session)
- DiagnosisCatalogEntry.srwCode (ConcurrentHashMap key; lookup <0.5 ms) and veNomCode mapping
- DiagnosisCodeEntry.sessionId / srwCode (validated catalog references)
- AuditEvent.eventId, timestamp, sessionId, eventType (append-only log viewer query keys)
- AudioRingBuffer.roomId (per-room buffer lookup)
