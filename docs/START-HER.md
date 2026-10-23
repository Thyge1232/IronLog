# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-23

- **Stand & Worktrees:** `main` @ denne commit (efter `ce900f5`), 152 commits foran `origin/main` (ikke pushet). `git worktree list`: `E:/Ironlog` (`main`) + `E:/ironlog-redesign` (`redesign` @ `0a96b0b`, langlivet; mangler docs-commits fra `main` efter `37365b9`). Skærmoptagelser (41 MB, uden for repo): `E:/ironlog-redesign-evidence/screens/index.md`. Mapperester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** fuld port (`testDebugUnitTest assembleDebug verifyDesign printTestCount`) på `af6f26b`: **1101 tests / 106 suites, 0 fejl, 0 ændrede goldens**. `redesign`: kun `assembleDebug` kørt (grøn). Siden `af6f26b` kun docs/skills ændret.
- **Udført 2026-10-23:**
  - Fase 0 lukket: 0.1 logik-inventar v3, 0.2 karakteriseringstests, spor A–F (S3-01, SYS-01/06, L-02, AN-01, PR-05, SYS-02, S3-03, PR-02, PR-04, SYS-07) — `docs/redesign/implementation_log.md`.
  - Gren `redesign` `0a96b0b` (RD-R5: `com.example.ironlog.redesign`, "IronLog Redesign").
  - Målbillede v1 godkendt (beslutning 11, 10b): `docs/redesign/handoffs/maalbillede-v1/` + https://claude.ai/artifact/LnhuoowSFybf9VSzSdmzk7.
  - Skills: ny `skriv-brief`; builder-skills uden Gradle/`docs/`; `laeg-agentarbejde-ind`/`levering-og-efterproevning` efter målt arbejdsgang; `holistic-app-review` + `training-product-review` slettet. `AGENTS.md` 22,8 → 17,2 KB. Skabeloner §1b, §7–§13; §10 slutter med "Ikke tjekket / risiko".

## Åbent / Næste handling

1. **Start implementering af redesignet (ejer 2026-10-23):** på `E:/ironlog-redesign` først `git merge main`, derefter skill `planlaegning`: runde 1 = målbilledets skærme (beslutning 1–11, `docs/redesign/owner_decisions.md`) som handoffs i `docs/redesign/handoffs/`, opdelt i opencode-spor (skal skrives: rækkefølge og filgrænser). Kræver ejerens "Go" på planen.
2. **Telefonen:** intet installeres uden ejerens ord (RD-R5). Den nye app kan ligge ved siden af den gamle; data kopieres via backup → gendan `[UMÅLT]` i den nye app.
3. Kandidatfund `[ÅBEN]` (6 i alt, `bash tools/open-items.sh`): bl.a. næste dag opdateres ikke ved afsluttet workout, S3-01 uden golden, `AdjustTarget` uden `slotId`.
4. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…".
5. Udskudt: struktur (4 mappe≠package, 14 migrationsnavne), `docs/modalsheets/implementation_log.md`-kandidater, `LocalDate.now()` → injiceret tid.

## Nye fælder

- Fjern worktrees med `Remove-Item -LiteralPath "\\?\E:\ironlog-<slug>"` (stier > 260 tegn i `build/`); en variabel i `\\?\$p` blokeres (`laeg-agentarbejde-ind` §4).
- Brief-filer skrives med `Write`, ikke heredoc i Bash (markdown-citationstegn knækker den).
- Mutationstjek: en mutation, der kun afviger på en mandag/kant, giver falsk grøn — vend reglen til den gamle fejl (`laeg-agentarbejde-ind` §1.3).
- `LocalBottomBarPadding` er 0dp i tests: fejl, der afhænger af bundpadding, ses ikke i goldens.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter, tæl kun kørsler med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
