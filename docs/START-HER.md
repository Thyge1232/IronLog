# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24

- **Stand & Worktrees:** `main` @ denne commit (efter `4e57bde`), 10 foran `origin/main`. `redesign` @ `48565df` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees åbne (rd1-* ryddet).
- **Testtal & Porte:** `main` uændret (1101 / 106). `redesign` 2026-10-24: fuld port inkl. `verifyRoborazziDebug` grøn → 1131 / 111, `failures=0`; 0 / 85 røde goldens efter re-record (beslutning 12).
- **Udført 2026-10-24:** runde 1 færdig og godkendt — G1, P, T1, S, T2, G2, B flettet (`6b55a58`, `cfd8bd3`, `6acd2c8`, `f791cee`, `f66281a`, `7f59e2d`, `c023fc8`); 30 goldens re-recordet (`48565df`); `ExerciseLibrarySemanticsTest` kører uden `MyMenuApp` (`dd32ee1`). Reviewer-rettelser og kandidatfund: `docs/redesign/implementation_log.md` på `redesign`.

## Åbent / Næste handling

1. **Runde 2 planlagt** (beslutning 13 på `redesign`: 2b godkendt, scope uddelegeret): spor A–D i `docs/redesign/implementation_log.md` §Runde 2 → afventer ejerens "Go"; derefter `skriv-brief` × 4 (parallelle worktrees fra `redesign`) + Argon `DESIGN.md`-tokens.
2. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
3. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…". Udskudt: struktur, `LocalDate.now()` → injiceret tid.

## Nye fælder

- Robolectric-tests starter `MyMenuApp` (`DataSeeder` åbner Room i baggrunden) → `SQLITE_CANTOPEN`; UI-tests med mocket VM bruger `@Config(application = Application::class)` (`dd32ee1`).
- `verifyRoborazziDebug` i samme kald som `testDebugUnitTest` får screenshot-tests til at sammenligne → isolerede genkørsler overskriver port-XML'erne; gem fejllisten først.
- Opencode-gratiskvoten deles af parallelle spor (6 spor brugte den på ~15 min); rate-limit nulstilles kl. 02:00. Nemotron leverede falske commit-påstande og fjernede Edit/Delete workout → afvist.
- Reviewer-rettelser kan bryde compile (S: `onOpenSettings` ikke sendt videre) → kør compile efter reviewerens commit, før fletning.
- `Remove-Item "\\?\E:\..."` blokeres nu som systemsti → oprydning efter `laeg-agentarbejde-ind` §4 (rettet 2026-10-24).
- Brief-filer skrives med `Write`, ikke heredoc i Bash (markdown-citationstegn knækker den).
- Mutationstjek: en mutation, der kun afviger på en mandag/kant, giver falsk grøn — vend reglen til den gamle fejl (`laeg-agentarbejde-ind` §1.3).
- `LocalBottomBarPadding` er 0dp i tests: fejl, der afhænger af bundpadding, ses ikke i goldens.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter, tæl kun kørsler med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
