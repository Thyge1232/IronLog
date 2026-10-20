# HANDOFF — Runde 7: designløft (DL-01 skygge, DL-02 Haze, DL-03 motion)

Ejer-go 2026-10-20 (alle tre). Målt: kortflade mod baggrund 1,08–1,16:1 (LI-01-review); Haze 0 brug (`DESIGN.md` foreskriver det); `animateItem`/`animateContentSize` 0 brug. Motion efter `DESIGN.md` §5: alpha-fade eller `spring(stiffness = StiffnessMediumLow)`, aldrig > 200ms, aldrig blokerende.

## DL-01 — skygge på kort i lyst tema (gren `agents/r7-skygge`)

| # | Ændring | Sted |
|---|---|---|
| a | Token `CardShadowElevation` i `Theme.kt`: lyst 2dp, mørkt 0dp (skygger er usynlige på `#0F0F0F`); `DESIGN.md` §Elevation i samme commit (`checkDesignSync`) | `ui/theme/Theme.kt`, `DESIGN.md` |
| b | Anvend på `IndustrialSectionCard` | `ui/components/IndustrialSectionCard.kt` |
| c | `GroupedCardItem`: skyggen må ikke give synlige sømme mellem rækker i samme gruppe. Kan det ikke løses rent i komponenten, beholdes den tonal, og det rapporteres | `ui/components/GroupedCardItem.kt` |

`AnalyticsCard` (i `AnalyticsScreen.kt`) tages efter AN-HDR er flettet.

## DL-02 — Haze på bundnavigation (gren `agents/r7-haze`)

| # | Ændring | Sted |
|---|---|---|
| a | `hazeSource` på indholdet, `hazeEffect` (haze-materials, tynd surface-tint) på `NavigationBar`; indhold scroller ind under baren uden at sidste element bliver skjult (bundpadding bevares) | `nav/IronLogScaffold.kt:~364` |
| b | Tekst/ikoner i baren ≥ 4,5:1 / 3:1 mod værste baggrund under sløret i begge temaer | |

Top-bars (12 kaldere af `CompactIndustrialTopBar`, kræver `hazeSource` pr. skærm) tages i en senere fase.

## DL-03 — hurtige animationer (gren `agents/r7-motion`)

| # | Ændring | Sted |
|---|---|---|
| a | `animateContentSize` ved udfoldning af ledger-række og ZERO VOLUME-gruppen | `ui/screens/training/volume/LedgerRowView.kt`, `VolumeCockpitScreen.kt` |
| b | `Modifier.animateItem()` på lazy-items i Library og Programs (kræver stabile keys — findes) | `ExerciseLibraryList.kt`, `TrainingProgramListScreen.kt` |
| c | `animateContentSize` ved udfoldning af rækker i Copy Workout-sheetet | `ui/screens/training/log/CopyHistoryBottomSheet.kt` |

Ingen ændring i `WorkoutSession*` (aktiv træning) i denne runde.

## Accept (alle)

1. `python tools/detect_antipatterns.py <ændrede filer>` → 0; ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
2. Eksisterende tests grønne; ingen golden re-recordes.
