# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Serious strength athletes, powerlifters, bodybuilders, and dedicated lifters tracking progressive overload, RPE/RIR, estimated 1RM progression, and mesocycle volume.

## Product Purpose
IronLog is an offline-first, high-precision strength training tracker designed for the gym floor. It exists to provide instant, zero-latency workout logging with heavy-duty ergonomics, robust data integrity, and evidence-based strength progression insights.

## Positioning
Unlike generic fitness apps that force cloud lock-in, slow web views, and superficial gamification, IronLog is a lightning-fast, local-first industrial tool built specifically for high-intensity lifting environments (sweaty hands, 180 bpm heart rate, chalk, spotty cellular signal) with native Jetpack Compose performance.

## Operating Context
- **Physical environment:** Gym floor, between heavy sets, noisy/chalky conditions, single-hand phone operation.
- **Workflows:** 
  - Fast set logging via custom numeric keypad with automatic auto-advance and back-gesture safety.
  - Active rest timer countdowns with background recovery.
  - Mesocycle planning and volume landmark tracking (hard sets per muscle group per rotation).
  - Post-session fatigue/RPE surveys and historical strength analytics.

## Capabilities and Constraints
- **Platform:** Native Android (Jetpack Compose, Room SQLite, Hilt, Kotlin Coroutines/Flow).
- **Offline-first:** All data resides in local SQLite; zero network dependency for core workout logging.
- **Data Protection:** SAF JSON backup & restore; zero data loss on background app kills or accidental back gestures.
- **Typography & Design System:** Industrial design system with strict type scale (`K13`), tabular figures (`tnum`) for all weights/reps, and high-contrast semantic palettes (`signalPalette`).

## Brand Commitments
- **Aesthetic:** Clean, utilitarian industrial design. High contrast, sharp hierarchy, data-dense layouts without decorative clutter.
- **Voice:** Direct, athletic, precise, non-condescending (e.g. "REGRESSING — trend down" rather than alarming red alerts).

## Product Principles
1. **Gym-Floor Speed:** Zero latency. Every tap, numpad press, and set completion must respond instantaneously.
2. **Local-First & Data Sovereignty:** The athlete's training data belongs strictly to them. Fast local SQLite Room database with robust SAF export/import.
3. **Evidence-Based Coaching:** Precision metrics grounded in exercise science (RPE, RIR, e1RM, rotation-based volume targets, readiness trends).
4. **Radical Clarity:** Eliminate decorative fluff. High contrast, large legible numbers, and zero cognitive load under heavy exertion.

## Accessibility & Inclusion
- Adherence to 48×48dp touch targets on primary interactive controls.
- TalkBack content descriptions and semantic headings on analytical cards.
- Support for system font scaling (`1.3f`) without text clipping or layout breaks.
