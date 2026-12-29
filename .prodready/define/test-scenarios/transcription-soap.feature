Feature: Transcription and SOAP Synthesis
  As a veterinary surgeon
  I want live ASR/VAD, confidence gates, deduplication, race-free drain, and post-recording SOAP synthesis
  So that spoken dialogue becomes a grounded clinical SOAP draft without cloud dependency or non-speech noise

  Background:
    Given VetAssistant runs as an offline clinic LAN appliance
    And session audio is stored in a volatile per-room RAM ring buffer

  Scenario: US-007 - Live incremental ASR with Silero VAD segmentation
    Given session state is RECORDING and audio is 16 kHz mono PCM in the per-room RAM ring buffer
    When Silero VAD v5 detects speech utterances with pre-roll 250 ms, min-speech 300 ms, silence-flush 900 ms, max-segment 10 s
    Then whisper.cpp runs incremental ASR using configured model variants, threads, compute placement (CPU/CUDA/Vulkan), timeouts, and --no-fallback
    And spectral fallback remains available
    And whisper-prompts.yml fed by assets/Baza Terminologii Weterynaryjnej dla ASR.txt and asr-corrections.yml lexicons improve veterinary terminology transcription

  Scenario: US-007 - AsrConcurrencyLimiter and partial inference preemption
    Given AsrConcurrencyLimiter default max concurrent requests is 1 and bounded segment queue capacity is 16
    When partial transcript inference is queued while finalized inference is queued
    Then partial transcript inference is skipped/preempted
    And queue processing respects bounded capacity

  Scenario: US-008 - Non-speech hypotheses silently discarded
    Given audio contains barking, doors, HVAC, or silence
    When Whisper hypotheses arrive with confidence gates no-speech-prob 0.6, logprob -1.0, compression-ratio 2.4
    Then non-speech hypotheses are silently discarded
    And no transcript segment, events, counters, logs, or UI state are produced
    And non-speech handling never pauses, interrupts, or delays live transcript or Time-to-SOAP

  Scenario: US-008 - Deduplication preserves punctuation and decimals
    Given duplicate transcript hypotheses contain decimal values 38,6 and 14,2
    When deduplication runs
    Then duplicate segments are removed
    And punctuation and decimal separators are preserved

  Scenario: US-008 - Recall and phantom-text fixtures
    Given dialogue fixtures assets/Gen-Wet_women+men_4_min.wav and assets/vetscribe-human-voice.wav
    When confidence gates and calibration are tuned against fixtures
    Then Dialogue Word Recall is ≥99% and Phantom Text Rate is 0.0%

  Scenario: US-009 - Race-free end-of-visit drain and trailing-tail flush
    Given consultation ends with pending queued VAD segments and trailing speech tail
    When backend drains/flushes before stopping capture
    Then drain/flush completes race-free
    And final drain completes ≤1.5 s on rtx-cuda and ASR RTF ≤0.35 on rtx-hybrid/solo-vulkan
    And finalized transcript is available for SOAP synthesis with no trailing speech loss

  Scenario: US-010 - Post-recording SOAP synthesis
    Given recording ends and the transcript is finalized
    When llama.cpp/Bielik synthesis runs strictly after recording ends
    Then a draft with S/O/A/P sections is produced and stored only in volatile RAM
    And configurable inference parameters respect profile ceilings
    And raw unverified LLM output is never injected into PMS until clinician approval

  Scenario: US-010 - Synthesis is re-runnable before approval
    Given draft existing in RAM and not approved
    When clinician requests regeneration
    Then synthesis runs again and updated draft is stored in volatile RAM

  Scenario: US-010 - FIFO synthesis coordination and solo-vulkan swap cleanup
    Given rtx-cuda --parallel 1 FIFO queue, rtx-hybrid configurable --parallel 2..3 slots, and solo-vulkan sequential Whisper↔Bielik swap
    When synthesis runs, fails, or is cancelled
    Then FIFO coordination is respected and solo-vulkan swap-gate cleanup is guaranteed

  Scenario: US-011 - Role attribution from single transcript stream
    Given a single transcript stream contains owner narratives, clinician diagnostic findings, and technician vital speech
    When synthesis resolves role attribution
    Then owner narratives map to Section S and clinician diagnostic findings map to Sections A/P

  Scenario: US-011 - Colloquial owner narrative becomes professional clinical prose
    Given colloquial, emotionally charged owner narrative about symptoms
    When synthesis normalizes tone
    Then Section S appears as concise professional 3rd-person prose grounded only in transcript

  Scenario: US-011 - Zero hallucination in S/O
    Given synthesized S/O/A/P content
    Then no facts are invented outside transcript and Zero-Hallucination Rate in S/O is 0.0%
