Feature: Clinician Review, Dictation, Approval & Export
  As a veterinary surgeon
  I want to review and edit the SOAP draft, dictate targeted clips, approve the note, export dual-format clipboard data, and validate diagnosis codes
  So that the approved note is accurate, verified, and PMS-ready

  Background:
    Given SOAP draft exists in volatile RAM for session at /rooms/1
    And Screen 3 review flow is active

  Scenario: US-016 - Screen 3 displays S/O/A/P review panels and clinician edits
    Given synthesized draft exists
    When Screen 3 displays S/O/A/P panels and clinician edits sections
    Then edits persist server-side in volatile RAM
    And edits appear 1:1 in approved export
    And raw unverified LLM output is never injected into external clinical software until clinician approval

  Scenario: US-016 - Clinician edits purge on approval/revocation/cancel
    Given clinician edits exist in volatile RAM
    When approval, consent withdrawal, or cancellation occurs
    Then session data is purged in <1.0 s

  Scenario: US-017 - Screen 3 dictation controls capture targeted clips
    Given Screen 3 is active
    When clinician presses Nagraj button or Right Ctrl push-to-talk for a targeted S/O/A/P clip
    Then clip is captured in transient RAM and transcribed via Whisper
    And zero disk persistence occurs and transcript remains in volatile RAM

  Scenario: US-017 - Dictation controls work in clinician-only mode
    Given clinician-only post-visit session is active
    When clinician uses Nagraj button or Right Ctrl push-to-talk
    Then dictation clip is captured and transcribed in transient RAM with zero disk persistence

  Scenario: US-017 - Dictation locked after approval
    Given SOAP is approved
    When an edit or dictation attempt occurs
    Then backend returns 403 SOAP_APPROVED_LOCKED

  Scenario: US-017 - Sidecar errors handled gracefully
    Given ASR sidecar error or timeout occurs
    When dictation clip is transcribed
    Then backend returns 503 or 504 with clear error handling and no data loss

  Scenario: US-018 - Export disabled until clinician approval
    Given review draft is not approved
    When clinician attempts export
    Then export buttons are disabled and export attempt is rejected

  Scenario: US-018 - Clinician approval logs event and purges RAM
    Given clinician explicitly approves the draft
    Then NOTE_APPROVED audit event is logged
    And approved edits persist server-side and appear 1:1 in export
    And session RAM buffers (audio, transcript, metrics, SOAP draft) purge in <1.0 s
    And RAM_PURGED_SUCCESS is logged with purge latency/status
    And raw unverified LLM output is never injected into PMS before approval

  Scenario: US-019 - Dual-format clipboard export
    Given approved note
    When clinician performs one-click export
    Then clipboard receives text/html and text/plain simultaneously
    And content reflects approved S/O/A/P edits and SRW/VeNom codes
    And Ctrl+V paste into PMS works for all approved notes at 100%

  Scenario: US-019 - Per-section plain-text copy
    Given approved note
    When clinician uses a per-section copy button
    Then clipboard receives text/plain only for that section
    And full-note dual-MIME guarantee remains unchanged

  Scenario: US-020 - Diagnosis coding catalog lookup and grounded export
    Given boot loads srw-vet-pl.csv into ConcurrentHashMap
    Then 550+ entries are available with lookup <0.5 ms
    And SRW/VeNom catalog is sole diagnosis source with ICD-10 unused
    When approved SOAP includes grounded diagnosis codes
    Then codes appear 1:1 in export

  Scenario: US-020 - Unknown diagnosis code rejected
    Given an unknown code is submitted to server validation
    Then server rejects it with DIAGNOSIS_CODE_UNKNOWN
