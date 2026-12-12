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
  - Fast set logging via custom numeric keypad (adaptive portrait/landscape side-dock), plate calculator, warm-up ramp, automatic auto-advance, and back-gesture safety.
  - Active rest timer countdowns with background recovery, API 36 `ProgressStyle` live updates, and one-tap lockscreen set completion (`✓ Log Set`).
  - Mesocycle planning, inline slot editing, automatic post-Peak Straight Sets weight drop, and volume landmark tracking (hard sets per muscle group per rotation).
  - Three-lens strength analytics (*Overview · Volume · Body & Recovery*), post-session fatigue/RPE surveys, and local PR share cards.
  - AI Coach: clipboard/prompt-eksport og valideret JSON-patch-import inkl. Android Sharesheet-modtagelse (0 netværkskald).

## Capabilities and Constraints
- **Platform & Architecture:** Native Android (Jetpack Compose Material 3, Adaptive `NavigationRail` `≥ 600dp` & 2-pane layouts `≥ 720dp`, offline AppWidgets, Room SQLite, Hilt). Se [PROJEKTKORT.md](docs/arkitektur/PROJEKTKORT.md).
- **Offline-first & Data Sovereignty:** Alt data bor i lokal SQLite; 0 netværkskald (`android.permission.INTERNET` fraværende). SAF JSON backup & restore med pre-restore snapshot, D2D-overførsel (cloud-backup blokeret) og valgfri lokal Health Connect-synkronisering.
- **Design System & Typography:** C1 Fundament, M3-roller, variabel Roboto Flex (`tnum`, `GRAD -25` i mørkt tema) og navngivne tokens. Se [DESIGN.md](DESIGN.md).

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
- TalkBack content descriptions og semantiske overskrifter på analytiske kort.
- Support for system font scaling (`1.3f–2.0f`) med skaleringsuafhængige gulve (`ironLogScaleIndependentFloor`) uden tekstafskæring eller layoutfejl.
