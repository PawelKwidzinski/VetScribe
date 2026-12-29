# ADR-003: Authentication Strategy

## Status
Accepted

## Date
2026-12-23

## Context
VetAssistant requires zero-auth LAN/WLAN perimeter isolation with no accounts, passwords, JWT, OAuth, roles, or identity fields. Consent gate is independent and server-enforced; no PII/identity storage; TLS HTTPS/WSS on port 8443 with PKCS12 keystore bind-mount and SAN generator; HTTP :8080 redirects to HTTPS. Multiple LAN browsers may access up to 3 concurrent rooms; volatile per-room single-session tab lease with lock banner and safe takeover prevents concurrent browsers silently overwriting/pausing active visits.

## Decision
We will use **zero-auth LAN/WLAN perimeter isolation + volatile per-room single-session tab lease**. No accounts/password/JWT/OAuth/HTTP Basic/admin; no identity fields. TLS/WSS on port 8443 secures transport and enables Chrome/Edge `getUserMedia` microphone capture. Consent-before-capture remains server-enforced independently of auth: backend refuses frames with WebSocket close code 4403 without consent and rejects transitions out of `AWAITING_CONSENT`. Per-room volatile `TabLease` holds UUID `leaseToken`, anonymous `holderTabToken`, `locked`/`lockBannerVisible` flags; safe takeover atomically updates lease token without clobbering active visit data/state. Lease tokens are volatile only.

Why:
- Constitution explicitly forbids accounts/auth/JWT/OAuth/admin and requires zero identity fields.
- Zero-auth keeps clinic appliance zero-ops, browser-only, offline, and privacy sovereign.
- Tab lease is a volatile concurrency guard, not an auth system; prevents silent overwrite/pause across concurrent LAN browsers.
- TLS 8443 perimeter isolation supports microphone capture and secure WSS PCM streaming.

## Consequences

### Positive
- No accounts, passwords, identity fields, PII storage, or admin management overhead.
- Zero-ops browser-only LAN UI access at https://vetscribe.lan:8443 or LAN IP; no installs/drivers/daemons on clinic Windows PMS workstation.
- Consent gate remains independent and server-enforced; privacy sovereignty preserved.
- Tab lease prevents concurrent LAN browser silent overwrite/pause and blocks conflicting browser sessions with lock banner.

### Negative
- Security relies on LAN/WLAN perimeter isolation and TLS configuration; perimeter compromise/misconfiguration could expose appliance.
- Tab lease is volatile and best-effort concurrency guard; race conditions during takeover must be handled atomically.
- No credential revocation/account management; consent withdrawal exceptions (clinician-only mode) need explicit audit flags rather than auth roles.

### Risks
- LAN exposure/misconfiguration without auth: mitigate via TLS HTTPS/WSS port 8443, HTTP 8080 redirect, PKCS12 keystore bind-mount + SAN generator, and LAN/WLAN perimeter isolation rules.
- Concurrent browser collision/takeover clobbering active visit: mitigate via atomic lease token update, lock banner, safe takeover control, and volatile-only lease storage.
- Consent gate enforcement bypass: mitigate via backend server-enforced consent state transitions and WebSocket close code 4403 refusal for frames without consent or in `CONSENT_REVOKED`; `/ws/audio` locked in clinician-only mode.

## Alternatives Considered
1. **Session-cookie auth**: Rejected because it requires accounts/identity storage and violates zero-auth/no-PII constraints.
2. **JWT/OAuth**: Rejected because cloud/account infrastructure conflicts with offline sovereignty, zero-auth constitution, and no identity fields.
3. **HTTP Basic/role-based auth**: Rejected because accounts, credentials, roles, and admin management are explicitly forbidden; clinician-only exception is consent flag, not auth role.
