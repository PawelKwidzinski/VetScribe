Feature: Consent and Capture Gate
  As a veterinary surgeon
  I want consent-gated capture with species conditioning and microphone calibration
  So that lawful, hands-free documentation works on an offline clinic LAN

  Background:
    Given VetAssistant runs as an offline clinic LAN appliance
    And Screen 1 is displayed at https://vetscribe.lan:8443/rooms/1
    And consent clause v1.3 is displayed with GDPR/RODO Art. 13, Art. 9(2)(h), Art. 7 §3 citations

  Scenario: US-001 - Consent gate blocks start until consent confirmed
    Given the consent checkbox is unchecked and consent is not registered
    When the clinician attempts to start recording
    Then the Start recording button is disabled
    And the backend refuses a transition out of AWAITING_CONSENT

  Scenario: US-001 - Consent registered enables capture
    Given informed oral consent is confirmed via the checkbox
    When the clinician registers consent
    Then consent state is stored in volatile session state
    And Start becomes enabled
    And consent timestamp and clause version exist only in volatile session state
    And consent audit entry references clause version without PII

  Scenario: US-001 - Capture refused without consent
    Given consent is not registered and session state is AWAITING_CONSENT
    When audio frames arrive over the WebSocket
    Then backend refuses frames with close code 4403

  Scenario: US-002 - Species selection conditions norms
    Given the clinician selects the Kot tile
    When species conditioning is applied
    Then species norms from species-ranges.yml and species prompt context are used
    And extraction and synthesis use species boundaries rather than generic ranges

  Scenario: US-002 - Other species uses wide conservative bands
    Given the clinician selects the Inne tile
    When extraction applies species norms
    Then rabbits/exotics use wide conservative review bands

  Scenario: US-003 - Consent withdrawal purges audio and transcripts
    Given consent is registered and session state is RECORDING
    When consent withdrawal is triggered
    Then capture halts and WebSocket closes
    And session state becomes CONSENT_REVOKED
    And all audio and transcript buffers are purged in <1.0 s
    And Screen 1 returns with confirmation banner citing RODO Art. 17
    And audit.log records RAM_PURGED_SUCCESS with purgeLatencyMs <1.0 and no PII/clinical content

  Scenario: US-003 - Audio ingestion refused in CONSENT_REVOKED
    Given session state is CONSENT_REVOKED
    When audio frames arrive
    Then backend refuses ingestion

  Scenario: US-004 - Gain trim and room-noise calibration
    Given mic preflight before consent
    When gain trim is configured between 1.0× and 8.0× in step 0.5 with default 4.0×
    Then gain is persisted client-side in localStorage and applied to audio capture
    And automatic room-noise speech-floor calibration runs ~10 s with sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400
    And transient RAM analysis is never buffered, transcribed, persisted, or transmitted
    And calibration data is released when dialog closes

  Scenario: US-004 - Calibration manual override
    Given automatic room-noise calibration produced a speech-floor value
    When clinician applies a manual override
    Then override is accepted using transient RAM only without consent-before-capture violation

  Scenario: US-005 - Browser audio capture streams to volatile RAM ring buffer
    Given consent is registered and session state is RECORDING
    When AudioWorkletNode captures Float32 48 kHz PCM
    Then binary PCM streams over secure WebSocket
    And backend downsamples to 16 kHz mono into isolated per-room volatile ring buffer with 30-min cap
    And frames arriving outside RECORDING or in CONSENT_REVOKED are refused

  Scenario: US-005 - End/Cancel lifecycle and race-free drain
    Given an active consultation with pending queued VAD segments and trailing speech
    When clinician selects End Consultation or Cancel
    Then capture drains/flushes pending segments and trailing speech race-free before stopping
    And capture stops and RAM buffers are purged <1.0 s
    And end-of-visit drain completes ≤1.5 s on rtx-cuda

  Scenario: US-006 - Clinician-only post-visit dictation exception
    Given consent is declined or revoked
    When clinician-only post-visit dictation starts
    Then a new AWAITING_APPROVAL session starts with clinicianOnly=true and oralConsent=null
    And CLINICIAN_NOTE_STARTED is audited
    And /ws/audio is locked
    And consent-before-capture enforcement remains intact for owner-audio ingestion

  Scenario: US-006 - Regeneration disabled for clinician-only session
    Given clinician-only session has no transcript
    When regeneration is attempted
    Then backend returns 409 CLINICIAN_NOTE_NO_TRANSCRIPT

  Scenario: US-006 - Clinician-only dictation clip persists no disk data
    Given clinician-only dictation clip is captured
    When dictation processing completes
    Then clip is processed in transient RAM only
    And zero disk persistence occurs
    And approval/export/purge completes in <1.0 s
