# Session-state — 2026-08-29

Kompakt resumé af denne session, så en fremtidig session kan samle op. Alt er **ukommitteret** i arbejdstræet.

## Hvad der blev gjort

### 1. 5D impeccable native audits (kode-niveau, read-only)
| Skærm | Score | Rapport |
|---|---|---|
| Program Builder + Volume Cockpit | 17/20 (Good) | `docs/program-builder/impeccable-scan-2026-08-29.md` |
| LOG | 16/20 (Good) | `docs/logging/impeccable-scan-2026-08-29.md` |
| ANALYTICS | 15/20 (Good) | `docs/analytics/impeccable-scan-2026-08-29.md` |

Fælles mønster: **Adaptivity er et systemisk hul** (ingen WindowSizeClass nogen steder) — eneste fund der gentager sig i alle tre.

### 2. Implementerede fixes (alle ukommitterede)
- **PB-AUD-03** — programnavn-label: `.semantics { contentDescription = "Program name: …" }` i `ProgramBuilderScreen.kt`.
- **PB-AUD-04** — fjernet "Week X of Y" + bloknavn fra Block Status-KPI i `VolumeCockpitScreen.kt`.
- **PB-AUD-02** — "telefon-portræt" dokumenteret som produktramme (`docs/program-builder/owner_decisions.md`).
- **PB-AUD-05** — lukket som verificeret-rigtig (M3 `FilterChip` annoncerer `selected` via `Role.Checkbox`).
- **LOG** — picker-debounce 250 ms på injiceret dispatcher (`WorkoutSessionViewModel.kt`) + 6 tests opdateret; SetActionPill-kommentar 36→48dp.
- **ANALYTICS** — back-pil fjernet (`AnalyticsScreen.kt` + `TrainingProgramNavHost.kt`); 2× `contentDescription = "Clear search"`.

### 3. Goldens
- **8 Volume Cockpit-goldens re-recorded** (PB-AUD-04) — `volume-cockpit-*`.
- **11 nye goldens** (de 4 manglende fuldskærms-flader dækket):
  - `program-builder-{light,dark,empty-light}` · `workout-calendar-{light,dark}` · `analytics-{light,dark}` · `exercise-library-{light,dark}` · `edit-exercise-{light,dark}`.
- **4 adfærdsneutrale stateless-extractions** + **5 nye testfiler**:
  - `ProgramBuilderContent` (+ `ProgramBuilderActions`) · `WorkoutCalendarContent` · `AnalyticsContent` (+ `today`-parametre ned i Strength/Readiness/Volume-kort). Exercise Library/Edit behøvede ingen extraction (VM tages allerede som param).

## Ejerbeslutninger denne session
- **PB-AUD-01** (gitter-celler 36–44dp): **IGNORERET** — ejer-frosset constraint.
- **Adaptivity P1** (alle 3 audits): **sprunget** — systemisk, udsat som ejerbeslutning.
- LOG BackHandler: **beholdt** (bevidst guard ved uloggede sæt).
- LOG 8sp dag-label (`IronLogLabelMicro`): **beholdt** (dokumenteret undtagelse).
- ANALYTICS back-pil: **fjernet** (top-level fane).
- ANALYTICS "+ LOG" 28dp + kropsvægt-steppers 36dp: **beholdt compact** (dokumenteret undtagelse).

## Verifikationsstatus
| Port | Status |
|---|---|
| `assembleDebug` | ✅ grøn |
| `testDebugUnitTest` | ✅ grøn (1042 tests; 1 flaky/ordensafhængig) |
| `verifyDesign` | ❌ rød **kun** på 10 præ-eksisterende goldens (se nedenfor) |
| 8 + 11 goldens (denne session) | ✅ grøn (record + verify) |

## Åbent — IKKE denne session
- **10 stale goldens** (fejler verifyDesign, præ-eksisterende drift): `numpad-{light,dark}`, `overall-card-{light,dark,large-font}`, `relative-strength-card-{light,dark,one-point}`, `workout-session-active-{light,dark}`. Rør dem ikke uden ejerbeslutning.
- **4 forældreløse goldens**: `block-lifts-*` — `grep` på hele `app/src` giver nul hits; testen er slettet/omdøbt.
- **Kandidatfund**: `ExerciseLibraryScreen.kt:1047` stale "død kode"-kommentar (kaldes reelt :465); `AnalyticsViewModel` (1245 l.) uden testklasse.

## Miljø-noter (vigtige for fremtidige sessions)
- **Gradle skal køre med** `GRADLE_USER_HOME` → workspacet `.gradle-home` (default `~/.gradle` blokeres af sandboxen → "Access denied").
- **Test-JVM'en kræver fuld filsystem-adgang** (`~/.m2` for Robolectric android-all, `~/.robolectric`, temp for MockK-agent). Uden det: 373 MockK/Robolectric-fejl.
- **Model `deepseek-v4-pro` kan ikke læse billeder** — visuel review kræver `deepseek-v4-flash-vision`.

## Præ-eksisterende ukommitterede ændringer (fra FØR denne session — rør dem ikke)
`IronLogScaffold.kt` (timer-haptik) · `EditExerciseScreen.kt` (sheet-insets) · `ExerciseLibraryScreen.kt` (LazyColumn-key) · `WorkoutCalendarComponents.kt` (insets + key) · `MuscleTargetEditorSheet.kt` (key).

## Næste skridt (foreslået)
1. Flash-vision-review af de 68 goldens (kataloget er nu komplet).
2. Ejerbeslutning om de 10 stale goldens + 4 forældreløse `block-lifts-*`.
3. Adaptivity-P1 (WindowSizeClass) som selvstændigt spor, hvis ejeren vil.
4. Commit alt (med eksplicitte filstier — ALDRIG `-u`/`-A`).
