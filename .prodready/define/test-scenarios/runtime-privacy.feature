Feature: Privacy, Audit & Runtime Safety
  As a veterinary surgeon/clinic operator
  I want RAM-only privacy, audit endpoints, multi-room support, tab lease, TLS, hardware profiles, offline bundle, and browser-only LAN UI
  So that compliance, safety, and runtime reliability hold across clinic hardware profiles

  Background:
    Given VetAssistant runs as an offline clinic LAN appliance

  Scenario: US-021 - RAM-only privacy lifecycle
    Given an active session
    Then raw PCM audio, transcripts, metrics, and SOAP drafts exist only in volatile RAM
    And no persistent audio or transcript files are written to disk
    And persisted disk output is only append-only anonymized audit.log with no PII or clinical content

  Scenario: US-021 - Purge on approval, withdrawal, or cancellation
    Given approval, consent withdrawal, or cancellation occurs
    Then session buffers purge in <1.0 s
    And RAM_PURGED_SUCCESS is logged with purgeLatencyMs <1.0
    And solo-vulkan LLM swap-gate cleanup is guaranteed on completion, failure, cancellation, or revocation

  Scenario: US-022 - Append-only anonymized audit.log
    Given lifecycle events consent granted/revoked, session start/stop, duration, purge verification, error occur
    Then append-only audit.log records eventId, timestamp, sessionId, eventType, durationSeconds, purgeLatencyMs, status
    And consent clause version is referenced without identity data
    And RAM_PURGED_SUCCESS evidence is available
    And no owner names, pet names, microchip IDs, transcript text, or clinical data appear

  Scenario: US-022 - Audit evidence readable via /api/audit/logs
    Given GET /api/audit/logs is requested
    Then endpoint returns readable anonymized audit evidence

  Scenario: US-023 - /api/health operational endpoint
    Given GET /api/health is requested
    Then response returns sidecar status/profile visibility and deployment smoke verification
    And selected hardware profile status is reported

  Scenario: US-024 - /api/diagnostics/asr endpoint
    Given GET /api/diagnostics/asr is requested
    Then response returns ASR inference counters/metrics for SLA/RTF validation
    And partial inference counters are isolated from finalized RTF metrics
    And metrics reflect status/runtime for profile/hardware

  Scenario: US-025 - Up to 3 concurrent rooms with isolated contexts
    Given host supports up to 3 concurrent room contexts /rooms/1..3
    Then each room has isolated audio buffers and transcript contexts and FIFO synthesis coordination
    And per-room 16 kHz PCM16 ring buffers are ≈57 MB max each (~173 MB total for 3 rooms)
    And Silero VAD state + bounded queues are ≤15 MB
    And JVM heap -Xms256m -Xmx1280m is respected

  Scenario: US-025 - FIFO synthesis coordination when 3 rooms finish simultaneously
    Given 3 rooms finish simultaneously
    When synthesis is queued
    Then rtx-cuda respects --parallel 1 FIFO queue, rtx-hybrid respects configurable --parallel 2..3 slots, and solo-vulkan sequential swap cleanup is respected

  Scenario: US-026 - Per-room single-session tab lease blocks silent overwrite
    Given an active visit room has volatile leaseToken for single-session tab lease
    When concurrent LAN browser attempts the same room
    Then lock banner prevents silent overwrite/pause and blocks conflicting browser session

  Scenario: US-026 - Safe takeover updates lease without clobber
    Given safe takeover behavior is requested for active room
    When lease is updated
    Then leaseToken changes safely without clobbering active visit data/state
    And lease tokens remain volatile only without accounts/auth

  Scenario: US-027 - Room dashboard and Gabinet 1–3 status
    Given LAN browser UI
    Then room dashboard displays Gabinet 1–3 status and routes to /rooms/{roomId} consent→recording→review flow
    And active rooms show occupancy/tab lease/session state
    And dashboard access requires no accounts/login

  Scenario: US-028 - TLS HTTPS/WSS 8443 with keystore SAN generator
    Given deployment configuration
    Then HTTPS/WSS on port 8443 uses PKCS12 keystore bind-mounted ./certs/keystore.p12 with embedded classpath fallback
    And parameterized $SAN generator updates SAN without rebuilding app image
    And HTTP :8080 redirects to HTTPS :8443
    When Chrome/Edge LAN browser access occurs
    Then getUserMedia microphone permission and encrypted WSS audio streaming work

  Scenario: US-029 - Docker hardware profiles in v1.0 delivery order
    Given Docker Compose presets run in delivery order rtx-hybrid → solo-vulkan → rtx-cuda
    Then rtx-hybrid first runs Whisper AMD iGPU Vulkan /dev/dri and LLM RTX VRAM with --parallel 2..3; requires AMD Vulkan driver + NVIDIA RTX CUDA/CDI/SELinux
    And solo-vulkan second runs AMD Ryzen iGPU sequential Whisper↔Bielik swap with ≤1 heavy engine resident, guaranteed cleanup, Time-to-SOAP ≤70 s typical / ≤120 s cap
    And rtx-cuda last runs Whisper + LLM resident RTX 12 GB VRAM ≤10.0 GB total + ≥2.0 GB safety buffer, --parallel 1 FIFO queue for up to 3 simultaneous room finishes
    And host RAM constraints respect JVM heap -Xms256m -Xmx1280m, llama.cpp load-mode without host mlock, and 3-room audio buffers ≈173 MB

  Scenario: US-030 - Air-gapped offline bundle and clinic installability
    Given clinic hosts with no Maven/JDK/internet
    When prebuilt containers are deployed via docker save/docker load and --no-build production compose
    Then installation works within clinic LAN even during total internet outage
    And portable USB/setup bundle enables offline install
    And zero outbound telemetry occurs
    And bind-mounted TLS ./certs/keystore.p12 with SAN generator works without rebuilding app image

  Scenario: US-031 - Browser-only zero-ops LAN UI and consultation screens
    Given clinic Windows PMS workstation
    When accessed via Chrome/Edge LAN browser
    Then zero software installs, drivers, or background daemons are needed
    And UI is served at https://vetscribe.lan:8443 or LAN IP
    When /rooms/{roomId} is accessed
    Then three-screen flow consent→recording→review exists
    And Screen 1 consent/species tiles, Screen 2 recording cockpit controls Start/End/Cancel and gain/mic controls, Screen 3 review/dictation/export panels exist
    And no accounts/login are required; consent gate remains independent
    And deferred v1.1 conveniences (RMS VU-meter/self-test playback, live interim transcript strip, pause/resume controls, tablet chip controls, rich edit popovers) are absent while core controls remain present
