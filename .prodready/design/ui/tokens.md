# Design Tokens (v1.0 browser-only LAN UI)

## Colors

### Brand
- primary: #14B8A6 (teal accent)
- primary-hover: #0D9488
- primary-dark: #0F766E
- primary-darker: #115E59
- secondary: #10B981 (emerald success accent)
- teal palette: #F0FDFA, #CCFBF1, #99F6E4, #5EEAD4, #2DD4BF, #14B8A6, #0D9488, #0F766E, #115E59, #134E4A, #042F2E

### Semantic
- success: #10B981
- warning: #F59E0B
- warning-dark: #D97706
- error: #EF4444
- info: #14B8A6

### Neutral (light theme)
- background: #FFFFFF
- surface: #F1F5F9
- surface-alt: #F9FAFB
- text-primary: #1E293B
- text-secondary: #64748B
- border: #E2E8F0
- muted-text: #475569

### Neutral (dark theme, class-based `dark`)
- dark-background: #0F172A
- dark-surface: #1E293B
- dark-border: #334155
- dark-text-primary: #F8FAFC
- dark-text-secondary: #94A3B8
- dark-teal-accent-text: teal-400 (#2DD4BF)

## Typography
- font-family: `-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif` (offline system stack, no web fonts/Node runtime)
- font-size-xs: 0.75rem
- font-size-sm: 0.875rem
- font-size-base: 1rem
- font-size-lg: 1.125rem
- font-size-xl: 1.25rem
- font-size-2xl: 1.5rem
- font-weight-normal: 400
- font-weight-medium: 500
- font-weight-semibold: 600
- font-weight-bold: 700
- tile-label-size: 0.75rem, tile-label-weight: 700, tile-label-letter-spacing: 0.02em

## Spacing
- spacing-1: 0.25rem
- spacing-2: 0.5rem
- spacing-3: 0.75rem
- spacing-4: 1rem
- spacing-6: 1.5rem
- spacing-8: 2rem
- tile-gap: 2px; tile-art-width: 58%; tile-aspect-ratio: 3 / 2

## Border Radius
- radius-sm: 0.25rem
- radius-md: 0.375rem
- radius-lg: 0.5rem
- radius-xl: 0.75rem
- radius-2xl: 1rem (species tiles)
- radius-full: 9999px (pill badges, VU-meter if v1.1 deferred)

## Shadows
- shadow-sm: 0 1px 2px rgba(15, 23, 42, 0.06)
- shadow-md: 0 4px 6px rgba(0, 0, 0, 0.10)
- shadow-lg: 0 10px 22px -6px rgba(15, 23, 42, 0.25)
- active-tile-shadow: 0 0 0 3px rgba(13, 148, 136, 0.28), 0 6px 16px -6px rgba(13, 148, 136, 0.45)
- chip-glow: pulse via teal ring/glow for vital chip update

## Focus & Interaction States
- focus-outline-primary: 2px solid #0D9488 with 2px offset
- species-tile-active-border: #0D9488
- disabled-opacity: 0.40, disabled cursor: not-allowed
- transition-fast: 150ms ease (transform, box-shadow, border-color, background)
- reduced-motion: disable species tile/VU transitions and hover translate under `prefers-reduced-motion: reduce`

## Motion Tokens
- rec-dot-pulse: 1.6s ease-in-out infinite (recording status dot)
- wave-bar: 1.1s ease-in-out infinite (live wave animation, deferred v1.1 if absent)
- wave-bar delays: 0.15s, 0.30s, 0.45s, 0.20s, 0.50s
- shimmer-skeleton: 1.8s linear infinite (synthesis loading skeleton)
- vital-glow-pulse: 1.2s ease-out on chip update

## Theme & Persistence Tokens
- dark-mode-selector: `.dark` class on `<html>` (Tailwind darkMode: 'class')
- localStorage theme key: `skryba.theme` (values `light` | `dark`)
- localStorage room collapse key: `skryba.roomsCollapsed`
- mic gain default: 4.0×; range: 1.0×–8.0×; step: 0.5×; persisted client-side in localStorage
- mic calibration constants: sample-seconds 10, min-floor-rms 6, max-floor-rms 40, activity-margin 2.0, hysteresis-ms 400 (approx 10 s transient RAM calibration)
- CSS build: Tailwind CSS 4 build-time standalone CLI, static minified `app.css`, zero Node/npm runtime
- SOAP section textareas: `field-sizing: content` (Chromium/Edge)
