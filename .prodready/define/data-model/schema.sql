-- Reference DDL contract only.
-- Database = NONE and ORM = NONE.
-- Runtime entities are volatile in-memory Java 25 Records/DTOs; these tables are NOT instantiated at runtime.
-- Only persisted disk output is the append-only anonymized audit.log.

CREATE TABLE diagnosis_catalog_entry (
    srw_code VARCHAR(32) PRIMARY KEY,
    category VARCHAR(255) NOT NULL,
    official_polish_name VARCHAR(255) NOT NULL,
    latin_name VARCHAR(255) NOT NULL,
    ve_nom_code VARCHAR(255) NOT NULL,
    species VARCHAR(100) NOT NULL,
    diagnostic_status VARCHAR(100) NOT NULL,
    estimated_prevalence VARCHAR(100) NOT NULL
);

CREATE TABLE room_context (
    room_id INTEGER PRIMARY KEY CHECK (room_id BETWEEN 1 AND 3),
    active_session_id UUID NULL REFERENCES session(session_id),
    synthesis_queue_position INTEGER NULL,
    tab_lease_token UUID NULL,
    tab_locked BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE session (
    session_id UUID PRIMARY KEY,
    room_id INTEGER NOT NULL REFERENCES room_context(room_id),
    species VARCHAR(10) NOT NULL CHECK (species IN ('Dog', 'Cat', 'Other')),
    consent_state VARCHAR(20) NOT NULL CHECK (consent_state IN ('AWAITING_CONSENT', 'CONSENT_GRANTED', 'CONSENT_REVOKED')),
    consent_clause_version VARCHAR(20) NULL CHECK (consent_clause_version IN ('v1.3')),
    consent_timestamp TIMESTAMP NULL,
    clinician_only BOOLEAN NOT NULL DEFAULT FALSE,
    oral_consent BOOLEAN NULL,
    recording_state VARCHAR(20) NOT NULL CHECK (recording_state IN ('RECORDING', 'ENDED', 'CANCELLED', 'AWAITING_APPROVAL', 'APPROVED', 'PURGED')),
    lease_token UUID NULL,
    started_at TIMESTAMP NULL,
    ended_at TIMESTAMP NULL,
    is_approved BOOLEAN NOT NULL DEFAULT FALSE
);



CREATE TABLE audio_ring_buffer (
    buffer_id UUID PRIMARY KEY,
    room_id INTEGER NOT NULL REFERENCES room_context(room_id),
    sample_rate INTEGER NOT NULL DEFAULT 16000,
    max_duration_seconds INTEGER NOT NULL DEFAULT 1800,
    capacity_bytes INTEGER NOT NULL,
    frames BLOB NULL,
    is_purged BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE tab_lease (
    lease_id UUID PRIMARY KEY,
    room_id INTEGER NOT NULL REFERENCES room_context(room_id),
    lease_token UUID NOT NULL UNIQUE,
    holder_tab_token UUID NOT NULL,
    locked BOOLEAN NOT NULL DEFAULT TRUE,
    lock_banner_visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE transcript_segment (
    segment_id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES session(session_id),
    room_id INTEGER NOT NULL,
    sequence_order INTEGER NOT NULL,
    text TEXT NOT NULL,
    utterance_start_ms INTEGER NOT NULL,
    utterance_end_ms INTEGER NOT NULL,
    speaker_role VARCHAR(20) NULL CHECK (speaker_role IN ('OWNER', 'CLINICIAN', 'TECHNICIAN', 'UNKNOWN')),
    confidence_accepted BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE clinical_metric (
    metric_id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES session(session_id),
    canonical_name VARCHAR(100) NOT NULL,
    row INTEGER NULL CHECK (row IS NULL OR row IN (1, 2)),
    value_text VARCHAR(50) NOT NULL,
    numeric_value DECIMAL(10, 3) NULL,
    unit VARCHAR(20) NULL,
    status VARCHAR(50) NOT NULL CHECK (status IN ('VALID', 'MISSING', 'IMPOSSIBLE', 'OUT_OF_SPECIES_NORM')),
    amber_warning BOOLEAN NOT NULL DEFAULT FALSE,
    manually_edited BOOLEAN NOT NULL DEFAULT FALSE,
    edit_mark VARCHAR(10) NULL CHECK (edit_mark IS NULL OR edit_mark = '✎'),
    source VARCHAR(20) NOT NULL CHECK (source IN ('SPOKEN', 'MANUAL', 'CUSTOM')),
    is_crucial BOOLEAN NOT NULL DEFAULT TRUE,
    custom BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE soap_draft (
    draft_id UUID PRIMARY KEY,
    session_id UUID NOT NULL UNIQUE REFERENCES session(session_id),
    section_s TEXT NULL,
    section_o TEXT NULL,
    section_a TEXT NULL,
    section_p TEXT NULL,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    approved_timestamp TIMESTAMP NULL,
    revision_count INTEGER NOT NULL DEFAULT 0,
    last_modified_at TIMESTAMP NULL
);

CREATE TABLE diagnosis_code_entry (
    diagnosis_entry_id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES session(session_id),
    srw_code VARCHAR(32) NOT NULL REFERENCES diagnosis_catalog_entry(srw_code),
    ve_nom_code VARCHAR(255) NOT NULL,
    official_polish_name VARCHAR(255) NOT NULL,
    latin_name VARCHAR(255) NOT NULL,
    species VARCHAR(100) NOT NULL,
    validated BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE audit_event (
    event_id UUID PRIMARY KEY,
    timestamp TIMESTAMP NOT NULL,
    session_id UUID NOT NULL REFERENCES session(session_id),
    event_type VARCHAR(50) NOT NULL CHECK (
        event_type IN (
            'CONSENT_GRANTED',
            'CONSENT_REVOKED',
            'CLINICIAN_NOTE_STARTED',
            'SESSION_START',
            'RECORDING_PAUSE',
            'RECORDING_RESUME',
            'RECORDING_STOP',
            'ASR_COMPLETED',
            'SYMPTOM_RECORDED',
            'PARAMETER_ADDED',
            'SOAP_SYNTHESIZED',
            'SOAP_REGENERATED',
            'NOTE_APPROVED',
            'RAM_PURGED',
            'ERROR'
        )
    ),
    duration_seconds INTEGER NULL,
    purge_latency_ms DECIMAL(6, 2) NULL,
    status VARCHAR(50) NOT NULL,
    consent_clause_version VARCHAR(20) NULL CHECK (consent_clause_version IS NULL OR consent_clause_version = 'v1.3')
);

CREATE INDEX idx_session_session_id ON session (session_id);
CREATE INDEX idx_room_context_room_id ON room_context (room_id);
CREATE INDEX idx_tab_lease_lease_token ON tab_lease (lease_token);
CREATE INDEX idx_tab_lease_room_id ON tab_lease (room_id);
CREATE INDEX idx_transcript_session_order ON transcript_segment (session_id, sequence_order);
CREATE INDEX idx_clinical_metric_session_name ON clinical_metric (session_id, canonical_name);
CREATE INDEX idx_soap_draft_session_id ON soap_draft (session_id);
CREATE INDEX idx_diagnosis_catalog_srw_code ON diagnosis_catalog_entry (srw_code);
CREATE INDEX idx_diagnosis_code_session_srw ON diagnosis_code_entry (session_id, srw_code);
CREATE INDEX idx_audit_event_id ON audit_event (event_id);
CREATE INDEX idx_audit_event_timestamp ON audit_event (timestamp);
CREATE INDEX idx_audit_event_session ON audit_event (session_id);
CREATE INDEX idx_audit_event_type ON audit_event (event_type);
CREATE INDEX idx_audio_buffer_room_id ON audio_ring_buffer (room_id);
