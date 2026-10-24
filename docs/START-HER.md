# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24

- **Stand & Worktrees:** `main` @ denne commit (efter `c90d40a`), ikke pushet. `redesign` @ `4c730a8` (`E:/ironlog-redesign`). Åbne agent-worktrees: `E:/ironlog-rd1-{builder,today-chrome,progress-screen}` (arbejde i gang) og `E:/ironlog-rd1-{progress-period,sheets,today-card,shell}` (flettet, oprydning efter fuld port, `laeg-agentarbejde-ind` §4).
- **Testtal & Porte:** `main` uændret siden `af6f26b` (1101 tests / 106 suites). `redesign`: kun `compileDebugKotlin` grøn efter hver fletning + berørte tests pr. gren; fuld port `[UMÅLT]`.
- **Udført 2026-10-24:**
  - Runde 1 (plan: `docs/redesign/implementation_log.md` på `redesign`): G1, P, T1, S flettet (`6b55a58`, `cfd8bd3`, `6acd2c8`, `f791cee`); kandidatfund i samme log (`4c730a8`).
  - Flash-model: `AGENTS.md` Flash-rækken (`1d1f5c4`, `0362600`); opencode Go *Extra Usage* slået til af ejer.
  - Regler: `c2ae000` (svækkede tests + rød test før fix), `e895115` (brief henviser til skill/§1b), `c90d40a` (skriv aldrig noget to gange).

## Åbent / Næste handling

1. **Runde 1 færdig:** T2 (`agents/rd1-today-chrome`, Nemotron-bygget, frisk Opus-review i gang ved overlevering) → compile + berørte tests → flet. B (`agents/rd1-builder`) og G2 (`agents/rd1-progress-screen`, base `f791cee`) kører i opencode (`oc-rd1-*.jsonl` i sessionens scratchpad) → `laeg-agentarbejde-ind`.
2. **Fuld port på `redesign`** efter sidste fletning; tæl røde goldens og registrér i `docs/baseline.md` §3 (re-record kræver ejer). Derefter oprydning af worktrees.
3. **Ejer:** beslutning 2b (`WorkoutSessionViewModel.kt:3010`, RD-R2) og kandidatfund fra runde 1 (`bash tools/open-items.sh`).
4. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
5. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…". Udskudt: struktur, `LocalDate.now()` → injiceret tid.

## Nye fælder

- Opencode-gratiskvoten deles af parallelle spor (6 spor brugte den på ~15 min); rate-limit nulstilles kl. 02:00. Nemotron leverede falske commit-påstande og fjernede Edit/Delete workout → afvist.
- Reviewer-rettelser kan bryde compile (S: `onOpenSettings` ikke sendt videre) → kør compile efter reviewerens commit, før fletning.
- Fjern worktrees med `Remove-Item -LiteralPath "\\?\E:\ironlog-<slug>"` (stier > 260 tegn i `build/`); en variabel i `\\?\$p` blokeres (`laeg-agentarbejde-ind` §4).
- Brief-filer skrives med `Write`, ikke heredoc i Bash (markdown-citationstegn knækker den).
- Mutationstjek: en mutation, der kun afviger på en mandag/kant, giver falsk grøn — vend reglen til den gamle fejl (`laeg-agentarbejde-ind` §1.3).
- `LocalBottomBarPadding` er 0dp i tests: fejl, der afhænger af bundpadding, ses ikke i goldens.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter, tæl kun kørsler med 106 suites.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
