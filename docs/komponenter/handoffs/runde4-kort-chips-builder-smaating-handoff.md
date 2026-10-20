# HANDOFF — Runde 4: kort (KT-01), chips (CH-01), Program Builder-dage (PB-01), småting (SM-01)

Ejer-go 2026-10-20 efter skærmgennemgang (sweep i scratchpad). Fire parallelle builders, adskilte filer. Goldens re-recordes samlet efter redesign (`docs/baseline.md` §3). TalkBack/semantics er ikke et krav; eksisterende semantics-kode bevares.

## KT-01 — `ui/components/IndustrialSectionCard.kt` (gren `agents/r4-kort`)

| # | Ændring |
|---|---|
| a | Default uden kant: `border` bliver `BorderStroke? = null`; fyld `colorScheme.surfaceContainer` (samme som Log-kortene, `ExerciseGridCard.kt`), `shapes.large` |
| b | De 7 kaldere (grep `IndustrialSectionCard(`): fjern eksplicitte `border = …` med `CardHairline`, behold bevidste afvigelser (fx fejl-/emfase-kant) og nævn dem i afleveringen |
| c | Light-tema: kortet skal kunne skelnes fra `background` (`#E9ECF0`). Hvis `surfaceContainer` light (`#F3F4F6`) er for svag, brug `surfaceContainerLowest` (hvid) i light via eksisterende token-logik — ingen ny hex |

## CH-01 — `ui/components/ChipColors.kt` (gren `agents/r4-chips`)

| # | Ændring |
|---|---|
| a | `IronLogFilterChip` uvalgt: ingen kant (`:157`), tonal fyld `surfaceContainerHigh`, tekst `onSurfaceVariant`. Valgt: uændret |
| b | `ironLogAssistChipOutlineColors`/assist-chips ("Add exercise"): samme tonale stil uden kant, tekst `TextBlue` |
| c | Kun `ChipColors.kt` (+ `FlowChipGroup.kt` hvis nødvendigt); ingen kaldsteder |

## PB-01 — Program Builder-dage (`ui/screens/training/program/create/ProgramBuilderScreen.kt`, 1281 l.; gren `agents/r4-builder`)

| # | Ændring |
|---|---|
| a | **Flyt-commit først:** `DayHeader` (`:1046-~1130`) + dens private hjælpere → ny `ProgramBuilderDayHeader.kt` i samme pakke; 0 adfærdsændring; `PROJEKTKORT.md` |
| b | Dag-rækkerne som afrundede kort: `shapes.large`, `surfaceContainer`, 16dp sidemargin, 8dp mellemrum — samme mønster som Log (`WorkoutSessionScreen.kt` listen: `contentPadding` + `spacedBy(8.dp)`), ingen tykke separatorer |
| c | "+"-knappen (`:1095` kant): tonal ikon-knap (`primaryContainer` fyld, `SelectionBlueOnTint` ikon), ingen kant, 48dp target |

## SM-01 — småting (gren `agents/r4-smaating`)

| # | Ændring | Sted |
|---|---|---|
| a | Faner "PROMPT EXPORT"/"IMPORT AI COACHING" → "Prompt Export"/"Import AI Coaching" | `ui/screens/analytics/AiExportScreen.kt:427,441` |
| b | Bundmenuen markerer "Settings" i AI Coach Studio (åbnes fra Analytics-tandhjulet): AI Studio-ruten skal markere **Analytics** | `nav/IronLogScaffold.kt:~365-380` (find ruten for AI-export i `nav/Screen.kt`/`TrainingProgramNavHost.kt`) |
| c | Muskelgruppe-header "QUADS" → "Quads" (navn i Title Case) | `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:686` |
| d | "Finish Workout" (outlined) → `IronLogSecondaryButton`-stil (tonal `primaryContainer`, ingen kant) | `nav/ScaffoldBars.kt:~60-80` |
| e | Dialogknapper uden versaler: `IronLogConfirmDialog.kt:84` uppercaser ikke; kaldsteds-literals "DELETE", "DISCARD", "REPLACE", "CONTINUE", "KEEP EDITING", "STAY", "KEEP" → Title Case | `ui/components/IronLogConfirmDialog.kt`, `EditExerciseScreen.kt:151/157/166`, `WorkoutSessionScreen.kt:195`, `WorkoutCalendarScreen.kt:386-402` (+ grep) |

## Accept (alle)

1. `python tools/detect_antipatterns.py <ændrede filer>` → ingen nye fund; kommentarblokke > 3 linjer i berørte funktioner saneret.
2. Ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
3. Argon: port + telefon begge temaer.
