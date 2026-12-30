# Sprint 6 Acceptance-Criteria Test Mapping

This mapping was recorded before Sprint 6 implementation code. Tests use the project's existing JUnit Jupiter, AssertJ, Mockito, Spring MockMvc, JTE, and Node test conventions. Each acceptance criterion has at least one explicit assertion; error cases and valid/invalid configuration cases are covered separately where applicable.

## TASK-044 — RAM-only privacy lifecycle

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 044-1 | integration | Volatile PCM, transcript, metric and SOAP lifecycle | All repositories/buffers are volatile and no audio/transcript file is created |
| 044-2 | integration | Approval, withdrawal and cancellation purge | Each purge completes in `<1000 ms`, returns/records `RAM_PURGED_SUCCESS`, and records measured `purgeLatencyMs < 1000` |
| 044-3 | integration | Swap cleanup and disk sanitization for completion/failure/cancel/revocation | Cleanup runs for every trigger; only sanitized append-only audit output remains |

## TASK-045 — Audit evidence endpoint

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 045-1 | integration | `GET /api/audit/logs` response schema | Every event contains `eventId`, `timestamp`, `sessionId`, `eventType`, `durationSeconds`, `purgeLatencyMs`, `status`, `consentClauseVersion` |
| 045-2 | integration | Consent and purge evidence | Granted/revoked clause `v1.3` and `RAM_PURGED_SUCCESS` events are readable |
| 045-3 | integration | Sanitization and pagination/filtering | Serialized response contains no forbidden clinical/identity payload; invalid pagination returns 400; page/limit/sessionId filters work |

## TASK-046 — Operational health

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 046-1 | integration | Health response and deployment smoke | Sidecar object and `deploymentSmokePassed` are returned; smoke result matches actual checks |
| 046-2 | unit + integration | Profile selection and status | Each of `rtx-hybrid`, `solo-vulkan`, `rtx-cuda` is reported with `READY`, `DEGRADED`, or `UNAVAILABLE` |
| 046-3 | unit + integration | Health schema and degraded cases | `profile`, `profileStatus`, `overallStatus`, three sidecar statuses and smoke flag are present; unavailable sidecars degrade status |

## TASK-047 — ASR diagnostics

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 047-1 | integration | ASR counter snapshot | Partial/finalized counters and RTF/drain values are returned |
| 047-2 | unit + integration | Metric isolation | Updating partial counters does not alter finalized RTF object; separate JSON objects are present |
| 047-3 | integration | Runtime/profile/queue fields | Profile enum, runtime status, `queueCapacity == 16`, pending count, finalized RTF, drain latency and timestamp are present |

## TASK-048 — Isolated room contexts

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 048-1 | integration | Three concurrent rooms | Rooms 1–3 have distinct audio/transcript state and deterministic FIFO queue positions |
| 048-2 | unit | Memory ceilings | Each PCM capacity is `57_600_000` bytes, three total `172_800_000`; VAD/bounded queue budget is `<= 15 MiB` per room |
| 048-3 | integration + config | Heap and room status | JVM args contain `-Xms256m -Xmx1280m`; `GET /api/rooms/{roomId}` returns occupancy, lease and session state; invalid room returns 404 |

## TASK-049 — FIFO across profiles

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 049-1 | integration | Three simultaneous finishes | `rtx-cuda` runs one FIFO slot, hybrid runs configured 2–3 slots, solo-Vulkan swaps sequentially and cleans up |
| 049-2 | unit + integration | Queue ordering and profile ceilings | Queue positions are deterministic and profile parallel settings match 1 or 2–3 |
| 049-3 | integration | Time-to-SOAP budgets | Queued/solo scenarios assert the configured typical `70 s` target and hard `120 s` cap with cleanup on failure |

## TASK-050 — Tab lease backend

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 050-1 | integration | Acquire and conflict | Acquire returns UUID `leaseToken`/`holderTabToken`; conflicting holder receives 409 `ROOM_LOCKED` and banner flag |
| 050-2 | integration | Atomic takeover | Concurrent takeover changes only lease token/state and preserves active session, transcript and queue state |
| 050-3 | integration | Release and volatility | Authorized release returns 204/removes lease; wrong token cannot release; no account/auth or persistent lease storage is introduced |

## TASK-051 — Lease lock UI

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 051-1 | template + integration | Lock banner | Banner is visible for locked room and conflicts cannot silently overwrite/pause |
| 051-2 | template + integration | Safe takeover control | Control posts takeover with holder token and explicit confirmation |
| 051-3 | template test | Visibility and zero-auth state | Banner visibility follows lease state; no account/login control is required |

## TASK-052 — Room dashboard

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 052-1 | integration | Dashboard API and routes | `/api/rooms` returns exactly Gabinet 1–3 statuses and each route is `/rooms/{roomId}` |
| 052-2 | template + browser test | Cards and collapse persistence | Cards show occupancy/lease/session/synthesis state; collapse toggle writes `skryba.roomsCollapsed` |
| 052-3 | integration | Zero-auth active-room behavior | No login/account is required; active state and lock banner are rendered |

## TASK-053 — Hardware profile/resource configuration

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 053-1 | unit | Profile presets | Whisper placements are CPU/CUDA/Vulkan as specified and llama load mode is configurable without host `mlock` |
| 053-2 | unit + config | Heap/VRAM/heavy-engine ceilings | Heap args are exact; RTX CUDA total is `<=10 GiB` with `>=2 GiB` headroom; hybrid placement/parallel and solo one-engine rules validate |
| 053-3 | integration | RAM and selection probe | Three-room PCM total is approximately 173 MB; `.env`/setup probe selects each valid profile and rejects invalid values |

## TASK-054 — RTX hybrid Compose preset

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 054-1 | config | Hybrid Compose profile | `/dev/dri` reaches Whisper, LLM uses RTX, parallel is configurable in 2–3 |
| 054-2 | documentation test | Driver requirements | AMD Vulkan and NVIDIA CUDA/CDI/SELinux setup is documented |
| 054-3 | config | Compose validation and delivery order | `docker compose config` succeeds and profile is marked first with resource ceilings |

## TASK-055 — Solo-Vulkan Compose preset

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 055-1 | config | Solo Compose profile | `compose.yml` selects solo-vulkan and configures sequential one-heavy-engine swap |
| 055-2 | config + test | Cleanup and Time-to-SOAP | Cleanup hooks cover all termination triggers and budgets are `70 s` typical/`120 s` cap |
| 055-3 | config | Compose validation and delivery order | Configuration validates and profile is marked second with RAM/VRAM ceilings |

## TASK-056 — RTX CUDA Compose preset

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 056-1 | config | Resident RTX profile | Whisper and LLM use RTX and declared VRAM total is `<=10 GiB` on a 12 GB device |
| 056-2 | config | FIFO concurrency | ASR/synthesis parallel setting is `1` for three-room queueing |
| 056-3 | config | Compose validation, heap and order | Configuration validates, JVM heap bounds are present, and profile is marked last |

## TASK-057 — Offline bundle

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 057-1 | script + config test | Save/load and no-build deployment | Bundle contains image archives/load instructions and production compose uses `pull_policy: never`/`--no-build`; no host Maven/JDK/Git step |
| 057-2 | script + documentation test | Portable USB/offline/telemetry | Setup works from USB without network and no telemetry endpoint/agent is configured |
| 057-3 | script test | TLS bind mount and SAN regeneration | `./certs/keystore.p12` is mounted and parameterized SAN generator runs without image rebuild |

## TASK-058 — Browser-only LAN flow

| AC | Test type | Test description | Key assertion |
|----|-----------|------------------|---------------|
| 058-1 | template + integration | LAN zero-auth entry | Room route is served without accounts/login and deployment uses HTTPS 8443/LAN address |
| 058-2 | template + browser test | Three-screen core flow | Consent/species, recording Start/End/Cancel plus gain/mic, and review/dictation/export controls are present in order |
| 058-3 | template + smoke test | Deferred features absent/core present | RMS VU/self-test, interim transcript strip, pause/resume, tablet chips and rich edit popovers are absent; core controls and smoke assertions pass |
