# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode v1 `--attach` (`AGENTS.md`). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-22 (nat)

- **Stand & Worktrees:** `main` @ `98de2b9` (+ denne commit), 95 commits foran `origin/main` (ikke pushet). `git worktree list`: kun `E:/Ironlog`. Mapperester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** fuld port 2026-10-22 på `98de2b9`: **1061 tests / 106 suites, 0 unit-fejl**, `assembleDebug` + `designRules` + `checkDesignSync` grønne, **68 / 70 goldens røde** (`docs/baseline.md` §3, re-record ikke planlagt).
- **Udført:**
  - Title Case → sentence case i menuer/dialoger/chips/undertekster: `50b7631` (library), `a8d98ee` (program). Skærm-/korttitler, knapper og contentDescription beholder Title Case (ejer).
  - SL-A, SL-A2, SL-B-AN ejer-review lukket (behold som bygget) `dacd4d5`.
  - `AiReportEngine` + `ExportConfig` + `AiReportInputs` → `domain/ai/` `98de2b9`.
  - Kontrastfund målt på telefon, ingen brud: strategi-ikon `primary`/`primaryContainer` mørkt 3,13:1 (ikon, krav 3:1); nav-label valgt 4,73:1 mørkt / ~5,1:1 lyst.
  - Regler: én kilde pr. fakta `7b6bb3d`; skills' kommentar-regel → `AGENTS.md` `de957d8`.

## Åbent / Næste handling

1. **Struktur (ét punkt pr. runde, kun uden åbne `agents/`-grene):** (målt 2026-10-22) **a)** mappe≠package, 4 filer: `data/backup/BackupScreen.kt` + `BackupViewModel.kt` → `ui/screens/backup/`, `data/models/MuscleGroupTargetRepository.kt` → `data/repository/`, `MyMenuApp/MyMenuApp.kt` → pakkeroden · **b)** 14 migrationsfiler med mellemrum/`MIgration` (`data/local/migrations/`, fx `Migration 7 8.kt`) → `Migration_X_Y.kt`; 4 hedder `MIGRATION_30_31`…`33_34`.
2. Kandidatfund (`docs/modalsheets/implementation_log.md` [ÅBEN]): mono på ord (`:51`, cockpit `:57`), `SheetState` i signatur (`:59`), 4 kommentarblokke > 3 linjer i `domain/ai/AiReportInputs.kt` (saneres ved næste redigering).
3. **Nedprioriteret (ejer 2026-10-22): `LocalDate.now()` → injiceret tid** — ingen adfærdsændring (`today()` = `ZoneId.systemDefault()`), kun testbarhed; tages kun pr. VM, når en konkret test kræver låst dato. 19 filer, WSVM `:261,433,577,782,816,1032,1542,1643,1665,1691,2283`; `TimeSource` (`domain/TimeSource.kt:13`) har ingen `today()`.

## Nye fælder

- Test-JVM kan crashe (`EXCEPTION_ACCESS_VIOLATION`, `app/hs_err_pid*.log`) → `printTestCount` viser færre suites (898/89). Kør porten igen; tæl kun en kørsel med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post og dublerede linjer → grep efter dubletter efter hver fletning.
- `hasText()` matcher hele teksten; rækker med samlet `supportingText` ("Barbell\nEleiko") kræver `substring = true`.
