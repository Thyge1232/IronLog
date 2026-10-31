# Verifikation T6 — UI/DS/A11Y: Program, Exercises, Progress, AI, Settings

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje | rettelse | str | dublet | R5R6 | måling |
|---|---|---|---|---|---|---|---|
| R7:UI-004 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `MuscleTargetEditorSheet.kt:226-303` | 2-linjers række ved ≥1.3x | M | | R6:UI-006a | n |
| R7:UI-005 [LUKKET 2026-10-31 — ejer #106: fuld chip bevares] | ejerkonflikt #100/#106 | `ProgramBuilderDayTabs.kt:149-153` | ingen (bevaret jf. #106) | – | | R6:UI-007a | n |
| R7:UI-008 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `ExerciseLibraryList.kt:172-180`, `GroupedCardItem.kt:67-83` | ingen indre boks; FontWeight(650) i selectionMode | M | | R6:DS-002c | n |
| R7:UI-009 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `QuickExercisePickerSheet.kt:348-384` | spacedBy(12.dp) | S | | R5:UX-015 | n |
| R7:UI-010 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `TrainingProgramListScreen.kt:458-503` | statuspille top-aligned | S | | R6:UI-004b | n |
| R7:UI-011 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `ProgramBuilderSheets.kt:317-322`, `CustomProgressionBottomSheet.kt:285-295` | "X of Y"; fade før scroll | S | | R6:UI-011b | n |
| R7:DS-007 [LUKKET 2026-10-31 — 0776ff0b] | delvist sandt (del 1-2; del 3 ejerkonflikt #72/#76) | `ExerciseNotesSheet.kt:276`, `ExerciseDetailSheet.kt:70,104` | onSurfaceVariant dato; onTertiaryContainer + \u00A0kg | S | | R6:UI-013b | n |
| R7:DS-008 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | `EmptyStates.kt:104-118`, `IronLogRows.kt:392-393` | IronLogPrimaryButton; 6.dp shape | S | | | n |
| R7:DS-009 [LUKKET 2026-10-31 — 02eabd0d] | delvist sandt (kun docs; kode rettet/#74) | `DESIGN.md`, `PROJEKTKORT.md` | docs-synk | S | | | n |
| R7:A11Y-001 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu (1.98:1/1.82:1 → 7.80:1/3.17:1) | `LedgerRowView.kt:150-230` | mål bånd/ticks i begge temaer | S | | | j |
| R8:UI-004 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `ProgramBuilderSheets.kt:165,596`, `CustomProgressionBottomSheet.kt:225,289` | fade før scroll ×4 | S | | | n |
| R8:UI-005 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `FullPromptSheet.kt:99-105` | fade før scroll | S | | | n |
| R8:UI-006 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `GroupedCardItem.kt:46-73` | klip uden om shadow; ens radier | M | | | n |
| R8:UI-008 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `ExerciseLibraryScreen.kt:251-274`, `ExerciseLibraryList.kt:262` | fadeWidth 24dp + contentPadding; stjerne Top | S | | R6:UI-013c | n |
| R8:UI-009 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | = R7:UI-008 | | M | R7:UI-008 | | n |
| R8:UI-013 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | = R7:UI-004 | | M | R7:UI-004 | | n |
| R8:UI-014 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `TrainingProgramListScreen.kt:458-503`, `Skeleton.kt:140-164` | + " · " separator + skeleton-match | M | R7:UI-010 | | n |
| R8:UI-015 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `ProgramBuilderSheets.kt:918-943` | fjern dubletlinje; "Back-offs" | S | | | n |
| R8:UI-016 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `EditExerciseScreen.kt:313-325` | fade på LazyColumn | S | | | n |
| R8:UI-017 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `SettingsScreen.kt:394`, `BackupScreen.kt:429`, `WorkoutSessionComponents.kt:178` | RestValuePicker fleksibel, backup-status | M | | | n |
| R8:UI-018 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | `EmptyStates.kt:104`, `IronLogTextField.kt:18-31` | label-container farve | S | R7:DS-008 (del) | | n |
| R8:UI-019 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `CustomDateRangeSheet.kt:74,83,281,302` | keys, from≤to, onClickLabel | S | | | n |
| R8:UI-020 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `AiExportScreen.kt:435-467` | IntrinsicSize.Min + fillMaxHeight | S | | | n |
| R8:DS-001 [LUKKET 2026-10-31 — 232f376b] | DESIGN.md-modstrid (kant) + [UMÅLT] flade-kontrast | `IronLogButtons.kt:60-64`, `DESIGN.md:276,309` | mål; ingen kant uden ejerbeslutning | S | R7:DS-001/002 (mørkt) | | j |
| R8:DS-003 [LUKKET 2026-10-31 — be9f31ae + ea36e343 + 44df2ecd + 0776ff0b] | sandt nu | `IronLogRows.kt:393`, `ProgressScreen.kt:772`, `Skeleton.kt:350`, `SettingsScreen.kt:302` | ensret radier | S | R7:DS-008 (del) | | n |
| R8:DS-004 [LUKKET 2026-10-31 — ea9afb21 + 44df2ecd] | sandt nu | `ProgramBuilderDayTabs.kt:466`, `ProgramBuilderGridAndSheets.kt:87`, `TrainingProgramListScreen.kt:363`, `VolumeCockpitPanels.kt:69`, `EditExerciseScreen.kt:141` | 4 AlertDialog → IronLogConfirmDialog; ikon | M | | | n |
| R8:DS-009 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `ProgressScreen.kt:177,252` | fjern top-padding; 300 ms delay | S | | | n |
| R8:DS-010 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `EditExerciseScreen.kt:365-384,528` | to FormSections | S | | | n |
| R8:DS-011 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `ExerciseDetailSheet.kt:101-107`, `ProgressScreen.kt:192-202` | grøn delta; loadFailed DANGER + retry | S | R7:DS-007 (del 2) | | n |
| R8:DS-012 [LUKKET 2026-10-31 — ea9afb21 + f6bea9ea] | sandt nu | `EditExerciseScreen.kt:188`, `ExerciseLibraryViewmodel.kt:37,46,331` | heading(); sortKey Locale.ENGLISH | S | | | n |
| R8:DS-013 [LUKKET 2026-10-31 — ea9afb21 + 0776ff0b] | sandt nu | `ProgressScreen.kt:910-925`, `BrandPickerBottomSheet.kt:229-230` | \u00A0kg; enhed på e1RM | S | | | n |
| R8:DS-014 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `SettingsScreen.kt:81,122-160,302` | topbar, 16dp, dividers | S | | | n |
| R8:A11Y-002 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `BrandPickerBottomSheet.kt:247,254,267` | Role.Button; labels | S | | | n |
| R8:A11Y-003 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `ProgressScreen.kt:380,419,781`, `KeyLiftPickerSheet.kt:113` | heading, merge, fjern dobbelt-klik | S | R7:A11Y-003 (del) | | n |
| R8:A11Y-004 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `AiExportSections.kt:236-249` | toggleable Role.Switch | S | | | n |
| R8:A11Y-006 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `AiExportExercisePickerSheet.kt:107-127` | enabled i stedet for alpha | S | | | n |
| R8:A11Y-007 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `ProgressScreen.kt:500,616,643,815` | heightIn/widthIn + TextAutoSize | M | K3:BUG-09 (del) | | n |
| R8:A11Y-008 | falsk præmis | `EditExerciseScreen.kt:273-304` | ingen | – | | | n |
| R8:UX-002 [LUKKET 2026-10-31 — ejer #106: fuld chip bevares] | ejerkonflikt #100/#106 | `ProgramBuilderDayTabs.kt:149-153` | = R7:UI-005 | – | R7:UI-005 | R6:UI-007a | n |
| R8:UX-003 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderExerciseCard.kt:205,637` | maxLines 2; \u00A0 | S | | R6:UI-009b | n |
| R8:UX-008 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `EditExerciseScreen.kt:87,371-374,485-514` | LazyColumn BrandSelector; ingen haptik pr. tast; Cybex | M | R7:LOGIC-012 (del 3) | | n |
