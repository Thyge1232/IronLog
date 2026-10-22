# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode v1 `--attach` (`AGENTS.md`). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-22 (sen aften)

- **Stand & Worktrees:** `main` @ denne commit (efter `f647195`), ca. 103 commits foran `origin/main` (ikke pushet). `git worktree list`: kun `E:/Ironlog`. Skærmoptagelser til redesign (41 MB, uden for repo): `E:/ironlog-redesign-evidence/screens/index.md`. Mapperester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** `verifyRoborazziDebug printTestCount` på `0225d5a`: **1061 tests / 106 suites, 0 fejl, 0 / 70 røde goldens**. Ingen produktionskode ændret siden `98de2b9` (assembleDebug/designRules grønne dér).
- **Udført:**
  - Uvildigt redesign-review (produkt, system, UI/UX; 81 skærmtilstande i begge temaer) + Argon-review → `docs/redesign/` `f647195`.
  - Ejerbeslutninger 1–10 + rammer RD-R1..R6 → `docs/redesign/owner_decisions.md`; Fase 0-arbejdsordre → `docs/redesign/implementation_log.md`.
  - 68 goldens re-recorded som baseline før redesign `0225d5a` (ejer).
  - Skills `training-product-review`/`holistic-app-review`/`ux-review`: redesign-tilstand `1a26148`. AGENTS: opencode v2-kommando (denne commit).
  - `LocalDate.now()`-injektion nedprioriteret `de2b8e4`; strukturafvigelser målt `7e01771`.

## Åbent / Næste handling

1. **Ejer bruger den gamle app 2026-10-23:** intet installeres på telefonen uden ejerens ord (RD-R5).
2. **Tillæg "aktiv træning" til Log-reviewet:** reviewer skrev til scratchpad `…/36b1113a-…/scratchpad/redesign/spor3-log.md` → kopiér sektionen "Tillæg: aktiv træning" ind i `docs/redesign/spor/spor3-log.md` og ret §5 i `redesign-grundlag.md`. Mangler den: kør igen på `E:/ironlog-redesign-evidence/screens/log-active/` [UMÅLT om færdig].
3. **Fase 0 (ejer "Go", lander på `main` + hentes til `redesign`, RD-R6):** trin 0.1 logik-inventar → 0.2 karakteriseringstests → spor A–F (`docs/redesign/implementation_log.md`). Frosne filer: RD-R2.
4. **Gren `redesign`** + worktree `E:/ironlog-redesign`: `applicationId` `com.example.ironlog.redesign`, `app_name` "IronLog Redesign" (`app/build.gradle.kts:24`, `strings.xml:3`; FileProvider bruger `${applicationId}`) (RD-R5).
5. **Målbillede** (HTML-mockups Log, Builder, Progress, begge temaer) før første redesign-runde.
6. Udskudt: struktur (4 mappe≠package, 14 migrationsnavne), kandidatfund `docs/modalsheets/implementation_log.md`, `LocalDate.now()` → injiceret tid.

## Nye fælder

- `opencode` er nu v2.1.3: v1-flagene `--attach`/`--dir`/`--variant` findes ikke; brug kommandoen i `AGENTS.md` (cwd = worktree, `-m "<model>#max"`).
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → kør `verifyRoborazziDebug printTestCount` bagefter og tæl kun en kørsel med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter efter fletning.
- `hasText()` matcher hele teksten; samlet `supportingText` kræver `substring = true`.
