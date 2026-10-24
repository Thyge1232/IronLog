# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24

- **Stand & Worktrees:** `main` @ denne commit, ikke pushet. `redesign` @ `2520599` (`E:/ironlog-redesign`). Alle 7 runde 1-spor flettet; worktrees `E:/ironlog-rd1-{builder,today-chrome,progress-screen,progress-period,sheets,today-card,shell}` står til oprydning (`laeg-agentarbejde-ind` §4).
- **Testtal & Porte:** `main` uændret (1101 / 106). `redesign`: fuld port inkl. `verifyRoborazziDebug` 2026-10-24 → 1131 / 111, `assembleDebug`/`designRules`/`checkDesignSync` grønne, 30 røde goldens (`docs/baseline.md` §3), 1 rød unit (`ExerciseLibrarySemanticsTest`, `SQLITE_CANTOPEN`, før runde 1).
- **Udført 2026-10-24:** runde 1 færdig — G1, P, T1, S, T2, G2, B flettet (`6b55a58`, `cfd8bd3`, `6acd2c8`, `f791cee`, `f66281a`, `7f59e2d`, `c023fc8`); reviewer-rettelser og kandidatfund i `docs/redesign/implementation_log.md` på `redesign`. Regler: `c2ae000`, `e895115`, `c90d40a`; Flash-model `1d1f5c4`, `0362600`.

## Åbent / Næste handling

1. **`ExerciseLibrarySemanticsTest` rød på `redesign`** (kandidat i `implementation_log.md`; mistanke applicationId `0a96b0b`) → Flash-brief (`testing`), så porten bliver grøn.
2. **Ejer:** godkend runde 1 → re-record af 30 goldens (`baseline.md` §3); beslutning 2b (`WorkoutSessionViewModel.kt:3010`, RD-R2); kandidatfund (`bash tools/open-items.sh`, 20 åbne).
3. **Oprydning** af de 7 rd1-worktrees + grene efter grøn port.
4. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
5. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…". Udskudt: struktur, `LocalDate.now()` → injiceret tid.

## Nye fælder

- `verifyRoborazziDebug` i samme kald som `testDebugUnitTest` får screenshot-tests til at sammenligne → isolerede genkørsler overskriver port-XML'erne; gem fejllisten først.
- Opencode-gratiskvoten deles af parallelle spor (6 spor brugte den på ~15 min); rate-limit nulstilles kl. 02:00. Nemotron leverede falske commit-påstande og fjernede Edit/Delete workout → afvist.
- Reviewer-rettelser kan bryde compile (S: `onOpenSettings` ikke sendt videre) → kør compile efter reviewerens commit, før fletning.
- Fjern worktrees med `Remove-Item -LiteralPath "\\?\E:\ironlog-<slug>"` (stier > 260 tegn i `build/`); en variabel i `\\?\$p` blokeres (`laeg-agentarbejde-ind` §4).
- Brief-filer skrives med `Write`, ikke heredoc i Bash (markdown-citationstegn knækker den).
- Mutationstjek: en mutation, der kun afviger på en mandag/kant, giver falsk grøn — vend reglen til den gamle fejl (`laeg-agentarbejde-ind` §1.3).
- `LocalBottomBarPadding` er 0dp i tests: fejl, der afhænger af bundpadding, ses ikke i goldens.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter, tæl kun kørsler med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
