Feature: Fail-Safe Metric Extraction & Verification
  As a veterinary surgeon/technician
  I want species-conditioned extraction and fail-safe validation of clinical metrics
  So that clinical parameters remain accurate, protected, and ready for the SOAP record

  Background:
    Given transcript and selected species are stored in volatile session state
    And species norms are loaded from species-ranges.yml

  Scenario: US-012 - Species-conditioned Row 1 and Row 2 extraction
    Given transcript contains spoken clinical metrics and selected species is Dog/Cat/Other
    When deterministic extraction runs
    Then Row 1 basic metrics are extracted: body weight (kg, grams converted), rectal temp (°C), HR/pulse (bpm), respiration rate (/min), systolic BP (mmHg for Cat), pain score (0–10 Dog/Cat), behavior (BAR/QAR/LAQ)
    And Row 2 extended metrics are extracted and always visible: CRT (s), mucous membranes, dehydration %, BCS (1–9), MCS (1–9), systolic BP (Dog/Other), lymph nodes, heart auscultation with Levine I–VI murmur grade, lung auscultation, abdomen, head & oral cavity, skin & coat
    And rabbits/exotics under Other use wide conservative review bands
    And SpO₂ is deliberately excluded as a crucial chip

  Scenario: US-012 - Decimal conservation in metric extraction
    Given transcript contains values 38,6 and 14,2
    When deterministic extraction parses values
    Then decimal separators are preserved without numerical or decimal shift errors

  Scenario: US-013 - Missing, ambiguous, or impossible values render --
    Given a metric is unspoken, ambiguous, or out-of-absolute-bound
    When Fail-Safe extraction evaluates it
    Then its rendered value is --

  Scenario: US-013 - Out-of-species value gets amber warning
    Given a metric value is within absolute bounds but outside species physiological norms
    When Fail-Safe extraction evaluates it
    Then value is shown with amber review warning ⚠

  Scenario: US-013 - Manual edit protected from later ASR overwrite
    Given clinician manually edits a metric
    When later ASR speech produces a conflicting value for the same metric
    Then edited metric is marked ✎ and is never overwritten

  Scenario: US-013 - LLM cannot guess missing vitals
    Given LLM extraction/synthesis encounters a missing vital
    When synthesis attempts to fill Objective data
    Then LLM is prohibited from guessing/hallucinating the missing value and no numeric hallucination occurs

  Scenario: US-014 - Chip verification and basic manual correction
    Given extracted metrics exist in volatile RAM
    Then chips are displayed for verification with species norm hints, steppers/controls, and amber ⚠ warnings where applicable
    When clinician makes a basic manual correction
    Then edited value persists server-side and appears 1:1 in approved note and clipboard export
    And correction is marked ✎ and protected from ASR overwrite
    And chip edits exist only in volatile RAM and purge <1.0 s on approval/revocation/cancel

  Scenario: US-015 - Vet-added custom parameter
    Given clinician adds custom parameter SpO₂
    Then it is accepted as a custom parameter chip
    And custom parameter content appears 1:1 in approved note and clipboard export
    And custom parameter data exists only in volatile RAM and purges <1.0 s on approval/revocation/cancel
    And no PII/clinical content is written to audit.log or disk
