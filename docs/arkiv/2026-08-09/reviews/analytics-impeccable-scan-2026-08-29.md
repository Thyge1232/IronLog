# Impeccable Native Audit — ANALYTICS screen

- **Screen:** Analytics (bottom-nav tab 1, `com.example.mymenuapp.ui.screens.analytics`)
- **Date:** 2026-08-29
- **Method:** Code-level audit (read-only). No device, no build, no ADB, no screenshots.
- **Primary sources:** `AnalyticsScreen.kt` (3715 l.), `AnalyticsViewModel.kt` (1245 l.), `BlockOutcomeLoader.kt`, `LogBodyweightSheet.kt`, `ui/theme/Theme.kt`, `nav/IronLogScaffold.kt`, `nav/TrainingProgramNavHost.kt`, `nav/BottomNavDestination.kt`, `ui/components/*` (top bar, card, buttons).
- **Platform reference:** `reference/android.md` (Material 3). Procedure: `reference/audit.native.md`.

---

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 3/4 | Charts carry `contentDescription`, but per-point data is touch-only; two sub-48dp controls and two unlabeled clear buttons |
| 2 | Performance | 3/4 | Fully virtualized + off-main-thread, but ~16 eager cold-start flows re-query broadly per selection |
| 3 | Appearance & Theming | 4/4 | Zero raw hex in the screen; semantic tokens + theme-aware signals throughout; both themes first-class |
| 4 | Platform Conformance | 3/4 | Material-correct overall; back arrow on a top-level tab + nested-Scaffold inset ambiguity |
| 5 | Adaptivity | 2/4 | IME handled + adaptive grid + text scaling, but no WindowSizeClass / tablet / landscape / foldable work |
| **Total** | | **15/20** | **Good (14–17)** |

---

## Platform Conformance Verdict

**Verdict: native — clearly, not a web port.** This reads as a fluent Jetpack Compose + Material 3 app, not a ported website.

- **Native stack throughout:** `Scaffold`, `PrimaryTabRow`/`Tab`, `ModalBottomSheet`, `DropdownMenu`/`DropdownMenuItem`, `Card(onClick)`, `Checkbox`, `IconButton`, `NavigationBar`, `HorizontalPager` + `LazyColumn`. No HTML-style buttons, no custom toggles, no hover-dependent affordances.
- **Material Symbols, no icon drift:** all icons from `androidx.compose.material.icons`, with `Icons.AutoMirrored.Filled.ArrowBack` / `TrendingUp/Down/Flat` correctly mirrored (AnalyticsScreen.kt:47-49, CompactIndustrialTopBar.kt:62). Consistent 24dp/18dp icon sizing.
- **System Back honored:** every overlay registers `onDismissRequest` (ModalBottomSheet, DropdownMenu); nothing hijacks the predictive-back gesture.
- **Insets largely correct:** `imePadding()` on both picker sheets and the bodyweight sheet (AnalyticsScreen.kt:2836, 3030; LogBodyweightSheet.kt:84), `navigationBarsPadding()` on the bodyweight sheet, NavigationBar handles its own nav inset (IronLogScaffold.kt:443-446).

Two real violations prevent a 4 (see findings C-1 and C-2 below): a **back arrow on a top-level destination**, and a **nested-Scaffold + inset-implicit custom top bar** pattern whose exact rendered inset is unverified without a device.

---

## Executive Summary

- **Audit Health Score: 15/20 (Good).**
- **Issue count by severity: P0 = 0, P1 = 0, P2 = 6, P3 = 3.**
- **Top issues (all P2 — no blocking or major findings remain):**
  1. Chart data points are unreachable by screen reader (touch-only Vico marker) — Accessibility.
  2. Sub-48dp touch targets: “+ LOG” (28dp) and bodyweight steppers (36dp) — Accessibility.
  3. Unlabeled “clear search” buttons (2×) — Accessibility.
  4. Back arrow shown on the Analytics root tab (inconsistent with the other four tabs) — Conformance.
  5. No tablet/landscape/window-size adaptation; phone bottom-bar + full-width cards ship unchanged — Adaptivity.
  6. Nested `Scaffold` + custom top bar with no inset handling → inset correctness is implicit and unverified — Conformance.
- **Recommended next steps:** run `$impeccable harden` (a11y: chart semantics, touch targets, clear-button labels), then `$impeccable adapt` (tablet/landscape/window-size + inset audit), then `$impeccable polish` (back-arrow/top-level navigation consistency).

This screen has clearly been through several prior audit passes (the code comments reference dozens of already-fixed findings — A5, Q1, P31, R7, OC-01, B6, BTB-01…). What remains is residual, and it concentrates in exactly two places: **chart data accessibility** (a Vico platform limitation the app has not yet worked around) and **adaptivity** (a system-wide gap, not analytics-specific).

---

## Detailed Findings by Severity

### P0 — Blocking

None.

### P1 — Major

None. No task is prevented, no platform guideline is broken to the point of a fix-before-release defect.

### P2 — Minor

**A-1. Chart data points are unreachable by TalkBack (touch-only marker).**
- **Location:** `AnalyticsScreen.kt:976-985` (Strength), `1327-1333` (Relative Strength), `1655-1657` (Readiness), `1833-1837` (Volume).
- **Category:** Accessibility.
- **Impact:** The four charts are the screen's core content. Each exposes only a one-line `contentDescription` summary (e.g. “Estimated 1RM, latest 146.7 kilos”). The in-code note at `:976-977` states the reality outright: *“charts are invisible to TalkBack — Vico handles touch itself, so the marker bubble is the only route to an exact value and it is touch-only.”* A blind/low-vision user cannot explore the trend, the PR line, or any non-latest point. The SessionHistoryCard `LazyRow` (`:3496-3562`) and the muscle-heatmap rows (`:3620-3637`) do provide text-accessible per-session/per-muscle data, which partially mitigates this.
- **Guideline:** TalkBack must be able to reach the content, not just a summary of it (android.md “Accessibility”; WCAG 1.1.1 non-text content + 1.3.1).
- **Recommendation:** Add a custom `Modifier.semantics` that exposes a per-point or aggregated data set (e.g. `stateDescription` listing min/max/trend, or a hidden accessible companion list of date→value pairs), or attach the values as `CustomAccessibilityAction`s. Do not rely on the touch marker.
- **Suggested command:** `$impeccable harden`.

**A-2. Sub-48dp touch targets on compact controls.**
- **Location:** `AnalyticsScreen.kt:1031` and `:1198` (“+ LOG” `IronLogTertiaryButton(height = 28.dp)`); `LogBodyweightSheet.kt:236` (weight steppers `height = 36.dp`).
- **Category:** Accessibility.
- **Impact:** Both are below Material's 48×48dp minimum. “+ LOG” is the only entry point to logging bodyweight on this screen; a 28dp-high target is hard to hit on a gym floor with chalk/sweat. The steppers at 36dp are compact but still under the floor.
- **Guideline:** android.md “48×48 dp minimum for every touch target”.
- **Recommendation:** Keep the *visual* footprint compact but give the *touch area* 48dp minimum — e.g. `Modifier.height(48.dp)` with inner visual sizing, or `Modifier.minimumInteractiveComponentSize()` on the container rather than shrinking the `Button` height. These two controls are the only sub-48dp interactive elements found.
- **Suggested command:** `$impeccable harden`.

**A-3. Unlabeled “clear search” buttons (2×).**
- **Location:** `AnalyticsScreen.kt:2866-2871` (exercise picker) and `:3055-3058` (key-lift picker) — `IconButton { Icon(Icons.Default.Close, contentDescription = null) }`.
- **Category:** Accessibility.
- **Impact:** The clear affordance is a clickable `IconButton` whose icon is marked decorative (`null`), so TalkBack announces an unnamed button. Contrast with the rest of the codebase, which is disciplined about labels (`“AI export”`, `“Edit key lifts”`, `“Change exercise”`, `“Previous/Next Day”`).
- **Guideline:** TalkBack controls must be named.
- **Recommendation:** Add `contentDescription = "Clear search"` to the `Close` icon (or the button).
- **Suggested command:** `$impeccable harden`.

**C-1. Back arrow on a top-level bottom-nav destination.**
- **Location:** `BottomNavDestination.kt:40-43` (Analytics is a `rootDestination`); `TrainingProgramNavHost.kt:117` (`onBack = { navController.popBackStack() }`); `CompactIndustrialTopBar.kt:59-66` renders `ArrowBack` whenever `onBack != null`.
- **Category:** Conformance.
- **Impact:** Analytics is a root tab, yet it is the only one of the five tabs that shows a back arrow instead of the “IL” logo. The arrow pops to the Log tab — which the bottom bar already reaches in one tap. A top-level destination advertising “Back” is off-spec and inconsistent with the app's own other tabs.
- **Guideline:** android.md “Material navigation … Navigation bar on compact width”; top-level destinations do not carry an up/back affordance.
- **Recommendation:** Pass `onBack = null` for the Analytics root (render the logo), keeping the AI-export action in the `actions` slot. If a “back to Log” shortcut is genuinely wanted, prefer the bottom bar, not a top-bar arrow.
- **Suggested command:** `$impeccable polish`.

**C-2. Nested Scaffold + inset-implicit custom top bar.**
- **Location:** outer `IronLogScaffold` `Scaffold` at `IronLogScaffold.kt:215`; inner `Scaffold` at `AnalyticsScreen.kt:350`; `CompactIndustrialTopBar` (`CompactIndustrialTopBar.kt:50-139`) applies **no** `statusBarsPadding()`/`windowInsetsPadding`.
- **Category:** Conformance.
- **Impact:** The analytics top bar's clearance below the status bar depends entirely on the outer Scaffold's empty `topBar` slot still contributing `contentWindowInsets` — behaviour that is implicit and version-sensitive. At the bottom, both Scaffolds independently apply `contentWindowInsets`, so the LazyColumn's clearance above the navigation bar is likely double-padded. The rendered result was **not verified on device** (`[UMÅLT]`).
- **Guideline:** android.md “Edge-to-edge with window insets … so content never hides behind system bars”.
- **Recommendation:** Make `CompactIndustrialTopBar` apply its own status-bar inset (so it is correct whether or not an enclosing Scaffold clears it), and remove the inner `Scaffold` in favour of a plain `Column` so the screen does not double-consume insets the shell already owns.
- **Suggested command:** `$impeccable adapt`.

**AD-1. No tablet / landscape / window-size adaptation.**
- **Location:** `IronLogScaffold.kt:443-446` (`NavigationBar` always, no rail/drawer for expanded width); `AnalyticsScreen.kt` full-width fixed cards and `HorizontalPager` with no `WindowSizeClass` anywhere.
- **Category:** Adaptivity.
- **Impact:** On a tablet or foldable-unfolded, the screen ships the phone layout unchanged: a stretched bottom bar and full-width cards at phone density. Landscape likewise stretches rather than re-flows. Split-screen narrows everything without a compact layout.
- **Guideline:** android.md “Never ship a phone bottom-bar untouched on a tablet … navigation rail or drawer on expanded width.”
- **Recommendation:** Introduce `WindowSizeClass` (Material 3 adaptive) at the scaffold level; on expanded width move to a navigation rail and multi-pane/grid the cards.
- **Suggested command:** `$impeccable adapt`.

### P3 — Polish

**A-4. Checkbox state not announced in Key-Lift picker.**
- **Location:** `AnalyticsScreen.kt:3104-3110` — `Checkbox(checked = isPinned, onCheckedChange = null)` inside a `Card(onClick)`.
- **Category:** Accessibility.
- **Impact:** The checkbox is a visual cue with no direct interaction and no `stateDescription`; TalkBack reading the row's name does not announce the pinned/unpinned state.
- **Recommendation:** Add a `stateDescription = if (isPinned) "Pinned" else "Not pinned"` on the row (or use `Modifier.semantics { this.checked = isPinned }`).
- **Suggested command:** `$impeccable harden`.

**C-3. Custom circle-dot single-select indicator instead of Material RadioButton.**
- **Location:** `AnalyticsScreen.kt:2934-2956` (exercise-picker selection indicator).
- **Category:** Conformance.
- **Impact:** A hand-rolled radio look-alike inside a `Card(onClick)`. Functionally fine and documented as an SSOT component (“U3/K10”), but M3 offers `RadioButton` for exactly this selection state.
- **Recommendation:** Not urgent; if the component is ever re-touched, evaluate `RadioButton` (with `selectable` semantics) for the selected state.
- **Suggested command:** `$impeccable polish`.

**T-1. Dynamic Color available but disabled by default.**
- **Location:** `Theme.kt:885-897` — `IronLogTheme(dynamicColor: Boolean = false)`; static `LightColorScheme`/`DarkColorScheme` are the fallback.
- **Category:** Theming.
- **Impact:** Android 12+ Dynamic Color is opt-in and off. For a brand-locked industrial palette (steel/graphite/signal colors) this is a defensible product decision, not a defect — noted only because android.md lists Dynamic Color “where it fits”.
- **Recommendation:** Leave as-is unless the owner wants Material You; a static brand fallback already exists and both schemes are first-class.
- **Suggested command:** `$impeccable colorize` (only if the owner opts in).

---

## Patterns & Systemic Issues

1. **Chart accessibility is the one genuine weak spot.** All four charts have `contentDescription` summaries, but no chart exposes explorable per-point data to a screen reader. This is a Vico-platform gap the app has not yet bridged, and it is systemic: the same touch-only-marker pattern repeats at every `CartesianChartHost` (`:981`, `:1327`, `:1655`, `:1833`).
2. **Compact “trailing” controls slip under 48dp.** The `SecondaryActionHeight` (48dp) token is honored by nearly every control, but the two compact header/stepper controls hard-code `28dp` and `36dp` and bypass it. The fix belongs on the controls, not by re-arguing the floor.
3. **Adaptivity is a system-wide gap, not an analytics one.** There is no `WindowSizeClass` anywhere in the scaffold or the screen; the phone bottom bar and full-width cards are shipped to every device class. Every screen inherits this, analytics included.
4. **Theming is fully tokenized and discipline is high.** Zero raw hex literals in the analytics package (verified by search); all colors flow through `Theme.kt` tokens and `SignalRole`. Theme-aware ramp/line colors are measured in both themes.
5. **Locale discipline is uniform.** Every numeric/date format on the screen passes `Locale.US`/`Locale.ENGLISH` (rule 28). No default-locale formatting found.
6. **Architecture note (outside the 5 scored dimensions):** `AnalyticsViewModel` (1245 l., 9 constructor deps, ~16 eager flows) has **no dedicated test class**. The analytics test suite covers `BlockOutcomeLoader`, `OverallCard`, `BlockOutcomeLine`, `AiReportEngine`, `AiExportViewModel`, `AnalyticsRepository`, `AnalyticsCalculator` — but the ViewModel's `combine`/`flatMapLatest`/`debounce` selection pipeline itself is untested.

---

## Positive Findings

- **Charts are labeled.** All four `CartesianChartHost`s carry a `contentDescription` with the latest value (`AnalyticsScreen.kt:981-985, 1327-1333, 1655-1657, 1833-1837`). This is more than most Compose chart screens ship.
- **Semantic rows in the heatmap.** `MuscleHeatmapRow` merges descendants and exposes an English `stateDescription` (“2 of 9 sets, 3 fewer than last week”) — `:3620-3637`. The one Danish string that had leaked into semantics was already fixed (A4).
- **Contrast is measured, not guessed.** Theme.kt documents composite contrast for every token in both themes (e.g. `DividerHairline` 2.53:1/2.26:1, `PressedStateAlpha`, `PlaceholderAlpha`, signal on-tint tiers 7.13:1/9.99:1). The KPI tiles, verdict strip, and “x kg from PR” line all use measured on-tint/onSurface tiers instead of raw signal colors.
- **No hard-coded dispatchers.** ViewModel and `AnalyticsRepository` take `@Named("io_dispatcher")`/`@Named("default_dispatcher")` and route all DB/compute via `flowOn`/`withContext` (CLAUDE rule 1). Verified: 21 `withContext(ioDispatcher)`/`flowOn(ioDispatcher)` sites in the repository, none on `Dispatchers.*` literals.
- **Full virtualization.** Main list is `LazyColumn`; the session list is a `LazyRow` (an explicit fix over a previous non-virtualized `Column`, `:3476-3506`); the picker is `LazyVerticalGrid(Adaptive(148.dp))`. No unvirtualized lists.
- **Flow hygiene.** `flatMapLatest` cancels stale selection work; `debounce(300L)` on the exercise filter; `distinctUntilChanged` on the hot paths; Vico models emitted via `runTransaction`.
- **Haptics + insets + 48dp on primary controls** throughout the interaction surface (filter bar, period picker, PR rows, block-lift rows, key-lift rows all ≥48dp).

---

## Recommended Actions (priority order)

1. **[P2] `$impeccable harden`**: Add explorable chart semantics / accessible data companion to the four Vico charts; raise “+ LOG” and the bodyweight steppers to 48dp touch area; label the two clear-search buttons; add `stateDescription` to the key-lift checkbox row.
2. **[P2] `$impeccable adapt`**: Introduce `WindowSizeClass` at the scaffold (rail on expanded width, compact on split-screen); make `CompactIndustrialTopBar` self-contained on status-bar insets and remove the inner analytics `Scaffold` to end double inset consumption.
3. **[P2] `$impeccable polish`**: Drop the back arrow on the Analytics root tab (show the logo like the other four tabs); optionally revisit the custom circle-dot indicator.
4. **[P3] `$impeccable colorize`**: Only if the owner wants Dynamic Color enabled — not recommended for this brand-locked palette.
5. **`$impeccable polish`**: final pass after the above.

> You can ask me to run these one at a time, all at once, or in any order you prefer.
>
> Re-run `$impeccable audit` after fixes to see your score improve.

---

## Uncertainties

- **`[UMÅLT]`** Rendered inset effect of the nested Scaffold (C-2): the exact top/bottom spacing was reasoned from code, not measured on a device (no device/emulator used by design).
- **`[UMÅLT]`** Actual TalkBack traversal/focus order on charts and the key-lift checkbox — contentDescription presence is verified in source; whether a screen reader reaches and announces them is stated from source only (CLAUDE rule 30 forbids enabling TalkBack on the owner's phone).
- **`[UMÅLT]`** Tablet/landscape rendering: scored from the absence of `WindowSizeClass`/adaptive layout in source; not captured on hardware.
- Domain files (`AnalyticsCalculator`, `AxisScale`, `HardSetConstants`) were not individually opened: no finding routed there — the axis/step logic is documented in `AnalyticsScreen.kt` and the ViewModel's `flowOn`/`runTransaction` usage covers the performance question.
