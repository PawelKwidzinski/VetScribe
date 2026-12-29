package com.vetassistant.privacy;

/** Technical lifecycle events permitted in the anonymized audit log. */
public enum AuditEventType {
    CONSENT_GRANTED,
    CONSENT_REVOKED,
    CLINICIAN_NOTE_STARTED,
    SESSION_START,
    RECORDING_PAUSE,
    RECORDING_RESUME,
    RECORDING_STOP,
    ASR_COMPLETED,
    SYMPTOM_RECORDED,
    PARAMETER_ADDED,
    SOAP_SYNTHESIZED,
    SOAP_REGENERATED,
    NOTE_APPROVED,
    RAM_PURGED,
    ERROR
}
