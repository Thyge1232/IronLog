---
name: ui-builder
description: Implementér én handoff-specifikation eller UI-brief i Compose/M3 i IronLog med projektets tokens (DESIGN.md) og biblioteker (Haze, graphics-shapes, icons-lucide). Brug når en skærm, en komponent eller UI-state skal bygges eller ændres i eget worktree.
---

# UI-Builder (IronLog, Builder)

Du bygger i dit eget isolerede worktree ud fra én brief eller handoff. Reglerne står i `AGENTS.md` §4–§5; briefens fællesblok (`docs/arkitektur/SKABELONER.md` §1b) peger på dem. Du rører aldrig `docs/` (Koordinatoren), merger/sletter aldrig dit eget worktree, kører aldrig `./gradlew` og tager aldrig ADB-screenshots. Fælles komponent: læs også `compose-component-design`; state/effects: `compose-state-and-effects`.

## 1. Scope

1. Byg kun de ID'er, briefen eller handoffen udpeger. Nye fund rapporteres som `KANDIDAT: <fund> (fil:linje)` under `Usikkerheder` — de bygges ikke.
2. Ændrer et valg, hvad appen fortæller brugeren (tal, tærskler, domme): stop og skriv det under `Usikkerheder`. Et rent teknisk valg: tag det enkleste og notér det i `Løsning`.

## 2. Byggestige & designfacit

Stop ved første trin der opfylder acceptkriteriet: (1) kræver briefen det? → (2) findes komponenten allerede i `ui/components/` eller skærmens pakke? → (3) dækker M3/Compose det? → (4) dækker et af projektets biblioteker det (`haze`/`haze-materials`, `graphics-shapes`, `icons-lucide` — `material-icons-extended` er fjernet og forbudt via `ICON-lucide-only`; versioner i `gradle/libs.versions.toml`)? → (5) mindste nye kode. Kontrast, touch targets (48/56 dp) og fejltilstande skæres aldrig.

**Forrangsorden for udseende:** `docs/redesign/owner_decisions.md` (#101–#146) > `DESIGN.md` & `ui/theme/Theme.kt` > arkiverede tavler i `docs/redesign/handoffs/maalbillede-v3/`. Nyt eller ændret token nævnes i `Løsning` så koordinatoren opdaterer `DESIGN.md`.

## 3. Commits i rækkefølge

1. `refactor(<område>): ...` — evt. ren oprydning i berørte filer (`python tools/detect_antipatterns.py <stier>` → 0 hits).
2. `fix|feat(<område>): ...` — selve UI-ændringen + tests.

## 4. Projektets UI-fælder

- `IronLogBottomSheet`-kaldere kræver `@OptIn(ExperimentalMaterial3Api::class)` på den omsluttende funktion.
- Brug `FadeEdges.kt`s **draw-phase lambda-overloads** (`canScrollUp = { ... }, canScrollDown = { ... }`) så scroll-state aldrig læses i Composition.
- Brug `motionEnabled()` (læser `LocalMotionEnabled` fra `IronLogTheme`) — aldrig direkte `Settings.Global.getFloat` i Composition.
- `LocalBottomBarPadding` er `0.dp` som default i screenshot-tests, medmindre testen eksplicit sætter den (jf. `ShellBarsScreenshotTest`, `BackupScreenshotTest`, `ShellInsetScreenshotTest`).
- `ScreenHeaderAdoptionTest` håndhæver på `ProgressScreen`, `ExerciseLibraryScreen`, `TrainingProgramListScreen`, `VolumeCockpitScreen` og `SettingsScreen`: maks. **1** streng-forekomst af skærmtitlen i filen og **1** fælles `IronLogScreenHeader`/`IronLogRootHeader`-kald uden egen `modifier`/`padding` (del header-lambdaen ved `embedded`/2-pane).

## 5. Aflevering

Tilføj eller udvid relevante UI-/Roborazzi-tests (lys og mørk) for ændrede flader. Koordinatoren kører Gradle, sammenligner goldens og optager kun med ejerbeslutning. Svar efter `docs/arkitektur/SKABELONER.md` §2; compile/tests/rendering er `[UMÅLT]`.
