# ADR-002: Database Choice

## Status
Accepted

## Date
2026-12-23

## Context
VetAssistant mandates GDPR/RODO compliance with RAM-only clinical data, zero persisted clinical files, purge latency <1.0 s on approval/revocation/cancellation, no patient/owner identity fields, and only append-only anonymized `audit.log` persisted. Runtime entities are volatile Java 25 Records/DTOs; `schema.sql` is a reference DDL contract only, not instantiated at runtime. Scale is bounded LAN appliance: up to 3 rooms, ~173 MB audio ring buffers, JVM heap bounds, dictionary lookup <0.5 ms in ConcurrentHashMap.

## Decision
We will use **Database = NONE and ORM = NONE**. Runtime state lives only in volatile in-memory Java 25 Records/DTOs within bounded per-room structures; `srw-vet-pl.csv` catalog loads into ConcurrentHashMap; `schema.sql` remains reference DDL contract only; only persisted disk output is append-only anonymized `audit.log` via Logback/SLF4J async appenders with technical fields only (no PII/clinical data). RAM buffers purge deterministically on approval, consent withdrawal, and cancellation with `RAM_PURGED_SUCCESS` audit evidence.

Why:
- Enforces RAM-only privacy and GDPR/RODO Art. 17 erasure obligations; zero clinical data persisted.
- Supports purge <1.0 s with no DB latency and deterministic in-memory lifecycle.
- Fits offline clinic LAN appliance ergonomics, zero recurring cloud/DB costs, and air-gapped Docker bundle.
- Dictionary ConcurrentHashMap lookup <0.5 ms satisfies ASR/metric extraction SLA.

## Consequences

### Positive
- Strong privacy sovereignty; zero clinical persistence to disk besides anonymized `audit.log`.
- Purge latency <1.0 s on approval/revocation/cancel with deterministic RAM clear.
- No DB ops overhead, migrations, container infrastructure, or recurring costs.
- Offline appliance install via docker save/docker load + `--no-build` compose simpler without DB service.

### Negative
- No durable recovery/replay of session clinical state; transient RAM state must be carefully bounded.
- Memory ceilings matter: 3-room audio ring buffers ~173 MB and JVM heap `-Xms256m -Xmx1280m`; bounded segment queue capacity 16 and FIFO synthesis coordination required.
- Purge lifecycle correctness must be enforced across privacy/consent modules and audited; concurrent rooms require isolated buffers and contexts.

### Risks
- Memory pressure/OOM under 3 concurrent rooms: mitigate with bounded per-room ring buffer (30-min cap, ~57 MB max each), bounded ASR queue capacity 16, FIFO synthesis coordination, and heap bounds.
- Purge completeness/race conditions during consent withdrawal/cancel/approval: mitigate with centralized privacy module, deterministic purge verification, `purgeLatencyMs` reporting, and `RAM_PURGED_SUCCESS` audit evidence.
- Audit.log append-only anonymized technical fields correctness: mitigate with strict exclusion of PII/clinical fields (owner names, pet names, microchip IDs, transcript text) and sanitized audit schema.

## Alternatives Considered
1. **PostgreSQL**: Rejected because persistent clinical database violates RAM-only privacy, GDPR/RODO, zero-database architecture, and offline zero-ops appliance constraints.
2. **SQLite/H2**: Rejected because local persisted/in-memory relational storage conflicts with volatile Records/DTOs; schema DDL is reference contract only and not instantiated at runtime.
3. **Redis**: Rejected because extra process/persistence/ops overhead conflicts with offline appliance simplicity and RAM-only clinical state; JVM in-memory ConcurrentHashMap and bounded buffers already satisfy requirements.
