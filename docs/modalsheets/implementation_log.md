# Implementationslog: `modalsheets`

Kun de **2 nyeste runder** og åbne kandidatfund opbevares her (loft: **150 linjer**). Alle afsluttede runder fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md).

## Status (2026-10-17)

- Alle tidligere handoff-ID'er og 5D-poleringsbølger er implementeret, verificeret og landet på `main`.
- Ingen åbne blokkere eller afventende implementationer i denne skærmmappe.

## 2026-10-21 — SL fase A (fælles skal)
- SL-01..07 bygget på `agents/sl-shell`: tokens i `Theme.kt`, ny `IronLogBottomSheet` + `IronLogSheetSection`, løftet header/dialog/footer.
- Eksisterende kaldere er uændrede; nye parametre har defaults. Fravalg: Haze (eget vindue), app-brede `Shapes`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: intet.

## 2026-10-21 — SL fase B (analytics)
- [LUKKET 2026-10-21 — analytics-sheets løftet] `FullPromptSheet.kt`, `CustomDateRangeSheet.kt`, `AiExportExercisePickerSheet.kt`, `MetricHelpSheet.kt`, `KeyLiftPickerSheet.kt`, `AnalyticsHeaderAndKpiComponents.kt:470`, `LogBodyweightSheet.kt` → `IronLogBottomSheet` + header/section/footer; titler i sentence case; mono kun på tal.
- Flyt først: `178ec57` (fem nye filer, 0 adfærd). Løft: denne commit.
- Fravalg: SL-08/09 (valgrækker, søg, chips) urørt jf. brief; M3 `DatePickerDialog` beholdt med `DialogShape`; `FullPromptSheet` uden footer (ingen footerhandlinger).
- Verifikation: `python tools/detect_antipatterns.py <9 filer>` → 0 fund. Gradle [UMÅLT] — Argon kører porten.
- QA-fix (frisk Argon): `@OptIn(ExperimentalMaterial3Api::class)` på alle 7 `IronLogBottomSheet`-kaldere (`SheetState` i signaturen); `FullPromptSheet` tager `onCopy` så snackbar-coroutinen bruger skærmens scope som før flytningen (`AiExportScreen.kt:219-227`); dobbelt gutter + ubrugt `ExperimentalLayoutApi` fjernet i `AiExportExercisePickerSheet.kt`.

## Kandidatfund (SL ux-review 2026-10-21, uden for scope)

- [ÅBEN] `MuscleTargetEditorSheet.kt:121` "Discard volume changes?" vises ved Cancel uden ændring (ejerens telefon, 2026-10-21) — dirty-flag sættes ved åbning.
