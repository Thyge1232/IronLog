# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode v1 `--attach` (`AGENTS.md`). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-23

- **Stand & Worktrees:** `main` @ denne commit (efter `af6f26b`), ca. 115 commits foran `origin/main` (ikke pushet). `git worktree list`: `E:/Ironlog` (`main`) + `E:/ironlog-redesign` (`redesign`, langlivet). Skærmoptagelser til redesign (41 MB, uden for repo): `E:/ironlog-redesign-evidence/screens/index.md`. Mapperester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** fuld port (`testDebugUnitTest assembleDebug verifyDesign printTestCount`) på `af6f26b`: **1101 tests / 106 suites, 0 fejl, 0 ændrede goldens** (`docs/baseline.md`).
- **Udført:**
  - Uvildigt redesign-review (produkt, system, UI/UX; 81 skærmtilstande i begge temaer) + Argon-review → `docs/redesign/` `f647195`.
  - Ejerbeslutninger 1–10 + rammer RD-R1..R6 → `docs/redesign/owner_decisions.md`; Fase 0-arbejdsordre → `docs/redesign/implementation_log.md`.
  - 68 goldens re-recorded som baseline før redesign `0225d5a` (ejer).
  - Skills `holistic-app-review` og `training-product-review` slettet 2026-10-23 (ejer; brugt én gang til `docs/redesign/spor/`, kan hentes fra git `1a26148`).
  - `LocalDate.now()`-injektion nedprioriteret `de2b8e4`; strukturafvigelser målt `7e01771`.

## Åbent / Næste handling

1. **Ejer bruger den gamle app 2026-10-23:** intet installeres på telefonen uden ejerens ord (RD-R5).
2. Tillæg "aktiv træning" landet i `docs/redesign/spor/spor3-log.md` + domme i `redesign-grundlag.md` §5.7.
3. **Fase 0 lukket** (`docs/redesign/implementation_log.md`); 3 kandidatfund `[ÅBEN]` dér. Næste: gren `redesign` (pkt. 4) henter `main`.
4. **Gren `redesign`** oprettet `0a96b0b` (worktree `E:/ironlog-redesign`, fra `main` @ `37365b9`): `applicationId` `com.example.ironlog.redesign`, `app_name` "IronLog Redesign"; `assembleDebug` grøn. Fremtidige `main`-rettelser hentes med `git merge main` på `redesign` (RD-R6). Intet installeret (RD-R5).
5. **Målbillede v1** (Today/Log, Builder, Progress × mørk/lys): https://claude.ai/artifact/LnhuoowSFybf9VSzSdmzk7 — afventer ejerens dom før første redesign-runde.
6. Udskudt: struktur (4 mappe≠package, 14 migrationsnavne), kandidatfund `docs/modalsheets/implementation_log.md`, `LocalDate.now()` → injiceret tid.

## Nye fælder

- `opencode` er nu v2.1.3: v1-flagene `--attach`/`--dir`/`--variant` findes ikke; brug kommandoen i `AGENTS.md` (cwd = worktree, `-m "<model>#max"`).
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → kør `verifyRoborazziDebug printTestCount` bagefter og tæl kun en kørsel med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter efter fletning.
- `hasText()` matcher hele teksten; samlet `supportingText` kræver `substring = true`.
