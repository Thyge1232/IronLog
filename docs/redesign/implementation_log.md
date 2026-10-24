# Redesign — implementation_log

## Køreplan C1 (målbillede v3, fastlåst #26)

Én runde = 1–2 rækker; hver række kræver ejer-"Go" og lukkes i samme commit som fletningen (`levering-og-efterproevning`). Facit = tavlerne i `handoffs/maalbillede-v3/`; afvigelse = kandidatfund. Ingen ny logik (RD-R1/R2); mutation pr. S-række: ingen logik ændret.

| ID | Trin | Facit (tavler) | Artefakt | Accept | Afh. | Status |
|---|---|---|---|---|---|---|
| T1a | M3-farveroller (2 × 36), warning*/activeCell*, hjørneradier | `Fundament.dc.html` | `ui/theme/Theme.kt`, `DESIGN.md`, `app/build.gradle.kts` (`checkDesignSync`) | `verifyDesign` grøn bortset fra goldens; røde goldens talt i `baseline.md` §3 | — | [LUKKET 2026-10-24 — `6ef82af` + reviewer-fix `3489592`; 75/75 goldens røde, baseline §3] |
| T1b | Roboto Flex variabel (`res/font`, GRAD −25 mørkt, vægte 500/650/800, `tnum`) + motion-tokens; **intet gammelt tilbage**: `DESIGN.md` omskrevet helt fra Fundament (ingen "Heavy Forge"-afsnit), Inter/JetBrains Mono slettet fra `res/font/` | `Fundament.dc.html` (typeskala, bevægelse, grundregler) | `Theme.kt`, `DESIGN.md`, `res/font/` | som T1a; `grep -rn "Inter\|JetBrains\|Heavy Forge\|DataFontFamily" app/src/main DESIGN.md` → 0 | T1a | [LUKKET 2026-10-25 — `337ad3b` + reviewer-fix `97b416e` (vægte 500/650/800 pr. bredde, labelLarge 14/20) + OptIn `8e3f772`; grep → 0; 75 goldens re-recordet `0ef1e94`] |
| T2 | 4dp-gitter som regel i `designRules` | `Fundament.dc.html` (4dp-gitter) | `gradle/design-rules.gradle.kts` | mutation: `10.dp` i en skærmfil → `designRules` rød | T1a | [LUKKET 2026-10-25 — `aa3ac2d`; ratchet 72 linjer/29 filer; mutation `10.dp` → `designRules` rød, `rounded.md` 13dp → `checkDesignSync` rød] |
| K1 | Træningskomponenter: sæt-celle (cirkel → firkant → cookie-9), ugestribe, timer-bar, muskelbar, Undo-snackbar | `C1-Today-v4`, `C1-Today-End`, `Fundament` (træningssemantik) | `ui/components/*.kt` + Roborazzi mørk/lys | nye goldens godkendt af ejer; `detect_antipatterns.py` 0 | T1b | [ÅBEN] |
| K2 | Skeletter: ark, dialog, valg-chips, tom/indlæser | `C1-Sheet-*`, `C1-Dialog-*`, `C1-Log-Empty-*`, `C1-Log-Loading` | `ui/components/*.kt` + Roborazzi | som K1 | T1b | [ÅBEN] |
| R1 | Del `WorkoutSessionViewModel.kt` (3.280 l.; 15 afhængigheder) efter ansvar: timer, input/numpad, undo, survey (`DATAFLOW-OG-RISICI.md:126`) | — | `ui/screens/training/log/*.kt` | ren flyt; `WorkoutSessionViewModelTest`/`WorkoutSessionPageTest` uændrede og grønne; hver fil < 800 l. | — | [LUKKET 2026-10-24 (R1a) — `cadf5b9` + skygningsfix `5cacac6`; VM 3.280 → 2.862] |
| R2 | Del `ProgramBuilderViewModel.kt` (1.234 l.) | — | `ui/screens/training/program/create/*.kt` | som R1 | — | [LUKKET 2026-10-24 — `d2e5b27` + skygningsfix `5cacac6`; VM 1.234 → 995] |
| R3 | Del `AiExportScreen.kt` (1.205 l.) og `AiExportViewModel.kt` (1.074 l.) | — | `ui/screens/analytics/*.kt` | som R1 | — | [LUKKET 2026-10-24 — `8251b84`; Screen 1.205 → 456, VM 1.074 → 972] |
| R1b | Del `WorkoutSessionViewModel.kt` videre (2.862 l.) ved delegering: `persistSetUpdate`, `applyOptimisticSetUpdate`, `addPageToCacheLimited`, `uiMetaFlow` (R1a-afleveringen) | — | `ui/screens/training/log/*.kt` | tests uændrede og grønne; VM < 2.700 l. | R1 | [LUKKET 2026-10-25 — `9edc543`; VM 2.862 → 2.650; mutation `sessionSummary` → 1 rød i `WorkoutSessionPageTest`] |
| R3b | `AiExportViewModel.kt` (972 l.) under 800 ved delegering af `loadData` | — | `ui/screens/analytics/*.kt` | som R1b | R3 | [LUKKET 2026-10-25 — `4e713d9`; VM 972 → 670 (`AiExportDataLoader.kt`); mutation `presetExerciseIds` → 1 rød i `AiExportViewModelTest`] |
| S1 | Today/Log, sæt-editor, hvile + notifikation, efter træning | `C1-Today-*`, `C1-Log-*`, `C1-Set-*`, `C1-Rest-*`, `C1-Post-Session`, `C1-Sheet-Survey`, `C1-Copy-History` | `ui/screens/training/**` (Today/Log) | fuld port én gang; mutation: ingen logik ændret | K1, K2, R1 | [ÅBEN] |
| S2 | Program: liste, Builder, redigér øvelse, Cockpit, ark, muskelmål, nyt program, blokskifte | `C1-Programs`, `C1-Builder`, `C1-SlotEdit`, `C1-Cockpit`, `C1-Sheet-Progression`, `C1-Sheet-Periodization`, `C1-Custom-Progression`, `C1-Muscle-Targets`, `C1-Create-Program`, `C1-Dialog-Advance-Block` | `ui/screens/training/**` (program) | som S1 | K1, K2, R2 | [ÅBEN] |
| S3 | Exercises: bibliotek, opret, vælger, brand | `C1-Library`, `C1-Create-Exercise`, `C1-Picker`, `C1-Brand-Picker` | `ui/screens/training/**` (exercises) | som S1 | K2 | [ÅBEN] |
| S4 | Progress + AI export | `C1-Progress`, `C1-AI-Export`, `C1-AI-Export-Picker` | `ui/screens/analytics/**` | som S1 | K2, R3 | [ÅBEN] |
| S5 | Settings, Backup, gendannelse | `C1-Settings`, `C1-Backup`, `C1-Dialog-Restore` | `ui/screens/settings/**` | som S1 | K2 | [ÅBEN] |

**K2-plan (2026-10-25, mandat #28; ét Flash-spor `agents/k2-skeletter` fra `redesign`, ≤ ~400 l.):** ark/dialog-form og drag handle passer allerede (`Theme.kt:293-296`, `IronLogBottomSheet.kt:113-121`); trin:
1. Valg-chips: valgt `secondaryContainer` + flueben, ikke-valgt transparent + `outline`-kant (#22; `C1-Log-Empty-Past`) — `ChipColors.kt:43-130`; kaldsteder uændrede.
2. Dialog: ikon 48dp i `errorContainer` ved destruktiv, knapper 48dp (`C1-Dialog-Restore`) — `IronLogConfirmDialog.kt:46-120`.
3. Skelet: `surface`-flader med kort-kant og tavlens radier (`C1-Log-Loading`) — `Skeleton.kt:41-145`; 300 ms-reglen (`Fundament` "Skelet") uændret.
4. Tom: 72dp cirkel + `primaryContainer`-knap (`C1-Log-Empty-*`) — `EmptyStates.kt:39-92`.
5. Goldens chips/tom/skelet mørk+lys i `IronLogSheetScreenshotTest.kt`. Accept: `detect_antipatterns.py` 0; fuld port efter fletning; nye/røde goldens = tavlen → `[AUTO-BESLUTTET]` (#28); mutation: chip-valgt → `primaryContainer` giver røde chip-goldens.
Fravalg K2: raw `AlertDialog` i 4 skærmfiler og skærmspecifik brug (S1–S5); shimmer (`Skeleton.kt:30`).

Fravalg: opvarmningssæt (beslutning 9); uden for C1: statistik pr. øvelse i Progress, Import AI-fanen, første kørsel uden program, restore-fejl.

## Åbne kandidater (kode)

Tidligere runder: `docs/arkiv/2026-10-24/redesign-implementation_log-*.md`.

- [ÅBEN] KANDIDAT 2026-10-23: S3-01 er ikke dækket af en golden — `LocalBottomBarPadding` er 0dp i tests (`ui/components/LocalBottomBarPadding.kt:8`), så FAB-fejlen kunne ikke ses; screenshot med 80dp mangler.
- [ÅBEN] KANDIDAT 2026-10-24: S — titler og `isBottomNavVisible` rettet i runde 2 (D2, A3); M3 `NavigationBar` 80dp ≠ målbilledets 64dp (se D3-posten nedenfor).
- [ÅBEN] KANDIDAT 2026-10-24: "Progress"-titel hardkodet (`ProgressScreen.kt`); `AnalyticsScreen()` uden kaldere (strukturpunkt). (`formatSignedKg` rettet i runde 2 C2.) Delvist lukket 2026-10-24: `AnalyticsScreen.kt` slettet i runde 5 E (`003b1ed`, `0a558fc`); titlen står åben.
- [ÅBEN] KANDIDAT 2026-10-24: D3 bundbar 64dp rullet tilbage — `ShortNavigationBar` renderede kun "Today" i `ShellBarsScreenshotTest` (Robolectric; årsag umålt — `autoSize` på label er mistænkt). Kræver måling på telefon før nyt forsøg (RD-R5).
- [ÅBEN] KANDIDAT 2026-10-24: A — Plan-linjen viser ikke længere back-offs (`WorkoutPageBuilders.kt` `buildTargetDisplay`, `197ace6`); kun target-suffix på udfoldet kort. "set N · P %" måler 67,7dp mod `SetLabelColumnWidth` 64dp (`WorkoutSetRowComponents.kt:72`), løst med `softWrap=false`/`overflow=Visible`; ingen golden tegner back-off-etiketter. Delvist lukket 2026-10-24: etiketbredde: `SetLabelColumnWidth` 72dp i runde 5 D (`8a54ff2`); Plan-linjen uden back-offs står åben.
- [ÅBEN] KANDIDAT 2026-10-24: B2 — de to stepper-kort i progressionsarket side om side (`ProgramBuilderSheets.kt:386-411`) er ikke målt på 360dp (telefon, RD-R5).
- [ÅBEN] KANDIDAT 2026-10-24 (fra grundlaget §6, arkiveret): beslutning 5 (Save-FAB ved nyt/`isDirty`) og 6 (Cockpit som egen rute) → S2; LA-02/LA-03 (tommelzone, `nav/ScaffoldBars.kt:53,90`) og LA-11 (delta-chip, Wk N/M) → S1, måles på telefon efter S1. Afgjort af C1: beslutning 1 (#25), 8 (#20), LA-09 (hvile pr. øvelse, standard i Settings; canvas-note `e1`).
- [ÅBEN] KANDIDAT 2026-10-24: I — `setupExerciseFilterFlow` bruger `today()` uden `_today` (`AnalyticsViewModel.kt:~395`, kun frekvenssortering); `LocalDate.now()` i `AiExportScreen.kt:241,801`, `CustomDateRangeSheet.kt:69`.
- [ÅBEN] KANDIDAT 2026-10-24: J — `isActive` står efter callbacks (`ProgramBuilderExerciseCard.kt:86`), ikke projektets parameterrækkefølge.
- [ÅBEN] KANDIDAT 2026-10-24: L — `AiExportUiState.today` sættes ved VM-start og følger ikke midnat (`AiExportViewModel.kt:141`; `AnalyticsViewModel.refreshToday` `:472` som mønster).
- [ÅBEN] KANDIDAT 2026-10-24 (telefon, `com.example.ironlog.redesign` efter gendannelse): Progress 6M viser "No PRs recorded in period", mens Hip Thrust e1RM +186.7 kg i samme periode (`ProgressScreen.kt` `PersonalRecordsCard`, `PrCalculator.recent`) `[UMÅLT årsag]`.
- [LUKKET 2026-10-25 — T2 `aa3ac2d`: rounded/spacing hver for sig, heltals-dp] KANDIDAT 2026-10-24 (T1a-review): `checkDesignSync` bygger `specDimens` som map, så `spacing.*` overskriver `rounded.*` med samme nøgle (radier 6/12/20 kontrolleres aldrig), og `contains("$value.dp")` er substring-match (`8.dp` ⊂ `28.dp`) → T2.
- [ÅBEN] KANDIDAT 2026-10-25 (T2-review): GRID-4dp-ratchetten sænker ikke `gradle/design-rules-grid-baseline.txt`, når en fil falder under loftet (`gradle/design-rules.gradle.kts:137-141` logger kun); loftet sænkes i hånden i S-rækkerne; multi-line `padding(` fanges ikke.
- [ÅBEN] KANDIDAT 2026-10-25 (T1b-review): `DesignSystemScreenshotTest.kt` har 11 `detect_antipatterns`-hits på urørte linjer (prosa :52-89, :185, :252, :283, :320, :347; off-grid dp :95, :101, :118, :201, :228); dp-rettelse ændrer goldens.
