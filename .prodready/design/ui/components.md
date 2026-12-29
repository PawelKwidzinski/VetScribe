# UI Components (v1.0 browser-only LAN UI)

## Primitives
- [ ] Button (primary teal, danger/record red, amber warning/pause, dark finish, ghost/icon, disabled `opacity-40 cursor-not-allowed`, loading spinner)
- [ ] Input (text; metric chip numeric/text correction preserving Polish comma decimals; SOAP section textarea with `field-sizing: content`)
- [ ] Select (mic device ID; gain trim 1.0×–8.0× step 0.5 default 4.0× persisted client-side)
- [ ] Checkbox (consent confirmation checkbox; unchecked disables Start recording)
- [ ] Radio (not required in core flow; species selection uses tiles)
- [ ] Status badge (recording/awaiting consent/synthesizing/end states; rec-dot pulse)
- [ ] Param chip (empty `--`, filled teal surface, amber `⚠` warning, manual edit mark `✎`, basic stepper/edit controls)
- [ ] Icon set (check, pause, play, stop, spinner, warning `⚠`)
- [ ] Banner/Toast (consent revocation confirmation, purge confirmation, errors)
- [ ] Spinner/Skeleton loader (synthesis loading state)

## Composite
- [ ] ConsentClauseCard: Polish clause v1.3 with GDPR/RODO citations (Art. 13, Art. 9(2)(h), Art. 7§3), consent checkbox gate, Start button disabled until consent registered; revocation/purge banner citing RODO Art. 17 with clinician-only note button.
- [ ] SpeciesTileGroup: Polish tiles Pies/Kot/Inne, aspect-ratio 3:2, icon art 58%, active state with aria-pressed and focus outline; species-conditioned norms/prompts.
- [ ] MicPreflightControls: gain trim 1.0×–8.0× step 0.5 default 4.0× persisted client-side; room-noise calibration ~10 s using constants sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400; transient RAM only, released when dialog closes; manual override; mic device selection.
- [ ] RecordingControls: Start, End Consultation, Cancel controls; End drains/flushes pending segments and trailing speech race-free before stopping; Cancel stops capture and purges RAM <1.0 s; pause/resume deferred v1.1.
- [ ] RecordingStateBadge: AWAITING_CONSENT, RECORDING, SYNTHESIZING_SOAP/ENDED, AWAITING_APPROVAL, APPROVED/PURGED variants.
- [ ] MetricChipGroup: Row 1 Basic and Row 2 Extended always visible, chips with species norm hints and amber `⚠` warnings, steppers/basic manual correction controls, edited values marked `✎` protected from ASR overwrite, missing/impossible rendered `--`; SpO₂ excluded as crucial chip and available only as custom parameter chip; vet-added custom parameters accepted.
- [ ] SoapReviewEditor: Screen 3 S/O/A/P review panels and clinician editing controls; edits persist server-side in volatile RAM and appear 1:1 in approved export; approved lock returns 403 SOAP_APPROVED_LOCKED.
- [ ] DictationControls: Nagraj button + Right-Ctrl push-to-talk targeted S/O/A/P clip capture; transient RAM only, transcript volatile RAM only, zero disk persistence, works in clinician-only mode; 403 SOAP_APPROVED_LOCKED / 503/504 ASR sidecar error handling.
- [ ] DiagnosisPanel: deterministic catalog lookup and grounded SRW/VeNom diagnosis code cards included 1:1 in export; unknown code rejected with DIAGNOSIS_CODE_UNKNOWN; suggestion/adjudication/manual-search UI deferred v1.1.
- [ ] ApprovalControls: explicit clinician approval button; export buttons disabled until clinician explicitly approves; approval logs NOTE_APPROVED and purges RAM buffers <1.0 s with RAM_PURGED_SUCCESS.
- [ ] ExportControls: one-click dual-format clipboard export populating text/html and text/plain simultaneously via ClipboardItem; reflects approved edits and SRW/VeNom codes; per-section plain-text copy buttons write text/plain only without degrading full-note dual-MIME guarantee; export disabled/unapproved rejected.
- [ ] RoomDashboard: Gabinet 1–3 status cards showing occupancy/tab lease/session state and synthesis queue; routes to `/rooms/{roomId}` consent→recording→review flow; collapse toggle persisted localStorage `skryba.roomsCollapsed`; zero-auth no accounts/login.
- [ ] TabLeaseLockBanner: volatile per-room lease lock banner blocking conflicting browser sessions from silent overwrite/pause; safe takeover control updates lease token atomically without clobbering active visit data/state.
- [ ] ErrorBanner: consent gate refusal, SOAP_APPROVED_LOCKED, CLINICIAN_NOTE_NO_TRANSCRIPT, DIAGNOSIS_CODE_UNKNOWN, ASR sidecar errors/timeouts 503/504, room locked conflict.
- [ ] Table: AuditLogTable optional read view for `/api/audit/logs` anonymized evidence fields (no PII/clinical data).
- [ ] Modal: full mic modal UX deferred v1.1; v1.0 uses inline MicPreflightControls.
- [ ] Form: consent registration, species selection, SOAP edits via HTMX partial DOM swaps.
- [ ] Card: room status cards, review panels, consent clause card.

## Layout
- [ ] Header/Navbar cluster: timer/species badge cluster; mic modal button deferred v1.1.
- [ ] StepNav: "1. Zgoda" → "2. Nagrywanie" → "3. Akceptacja" active/completed/inactive states; aria-current="step".
- [ ] RoomScreens: `/rooms/{roomId}` three-screen flow — Screen 1 consent/species tiles, Screen 2 recording cockpit controls Start/End/Cancel + gain/mic controls, Screen 3 review/dictation/export panels.
- [ ] Container: responsive desktop Chrome/Edge LAN layout; no sidebar/footer required for browser-only UI.
- [ ] ThemeToggle: dark/light theme toggle persisted localStorage `skryba.theme`.

## Screen Wireframes (v1.0)
### Screen 1 — Consent (Screen 1 Consent Framework)
- Consent clause v1.3 card with GDPR/RODO citations (Art. 13, Art. 9(2)(h), Art. 7§3)
- Species tiles Pies/Kot/Inne with active selection
- Consent checkbox; Start recording disabled until consent registered
- Mic preflight gain trim/calibration controls (transient RAM, client-side gain persistence)
- Revocation/purge confirmation banner citing RODO Art. 17; clinician-only note button

### Screen 2 — Recording Cockpit
- Recording state badge and timer/species badge cluster
- Start, End Consultation, Cancel controls; gain/mic controls
- Synthesis status spinner/skeleton when ending consultation

### Screen 3 — Review / Approval / Export
- S/O/A/P review panels with clinician editing controls
- Metric chip groups Row 1 Basic + Row 2 Extended always visible; custom chip; `--`, amber `⚠`, edit mark `✎`
- Nagraj button + Right-Ctrl push-to-talk dictation controls
- Diagnosis code cards; Approve button; export buttons disabled until approval
- Approved lock banner/error; export dual-format controls and per-section plain-text copy buttons

### Room Dashboard
- Gabinet 1–3 status cards with occupancy, tab lease, session state; routes to `/rooms/{roomId}`; lock banner and safe takeover control

## Deferred v1.1 Affordances Explicitly Absent in v1.0
- Pause/resume controls
- RMS VU-meter/self-test playback
- Live interim transcript strip
- Tablet chip controls and rich edit popovers
- Full mic modal UX
- SRW suggestion/adjudication/manual-search UI
- These appear in `assets/skryba-ui-mockup.html` but US-031 acceptance and PRD scope require them absent in v1.0.
