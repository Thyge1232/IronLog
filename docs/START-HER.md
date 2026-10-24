# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (nat)

- **Stand & Worktrees:** `main` @ denne commit, 16 foran `origin/main`. `redesign` @ `2f210d4` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees (`rd4-*` ryddet).
- **Testtal & Porte:** `redesign` @ `cd27480`: `tests=1168 suites=114`, `failures=0`, 0 røde goldens; `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` i samme kald. `main` uændret (1101 / 106).
- **Udført 2026-10-24 (nat):** 12 goldens re-recordet (`ec04ffd`, beslutning 16); runde 4 flettet (`e0347fa` A AI arver periode/key lifts + før-værdi pr. dag, `3f001ce` B skiveberegner, `cd27480` C cockpit "last rotation N"); runde 5 planlagt + beslutning 17 (`2f210d4`); ét Gradle-kald pr. runde (`AGENTS.md:68`, `laeg-agentarbejde-ind` §1).

## Åbent / Næste handling

1. **Runde 5 spor E** (strukturpunkt, alene): slet `AnalyticsScreen.kt` — plan `docs/redesign/implementation_log.md` §Runde 5 (på `redesign`). Worktree: `git worktree add E:/ironlog-rd5-e -b agents/rd5-e redesign` + `local.properties`.
2. Efter E's fletning: spor A, B1, C, D parallelt; B2 efter B1. Ejer har givet Go (beslutning 17). Ingen Gradle pr. gren; flet alle → fuld port + samlede mutationer.
3. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
4. Udskudt: Exercises-fanen/utegnede ark (målbillede v2; inspomcp.dev senere), D3 64dp (telefon), `LocalDate.now()` uden for `AiExportViewModel`.

## Nye fælder

- `verifyRoborazziDebug --tests X` i samme kald som `testDebugUnitTest --tests Y` kører kun X (`laeg-agentarbejde-ind` §1.5).
- Testnavne med punktum (`` `62.5 kg …` ``) kompilerer ikke på JVM.
- opencode-data ligger på `E:\userdata\opencode` (junction fra `C:\Users\vvvvv\.local\share\opencode`); C: havde 1,3 GB fri før flytningen.
- `ShortNavigationBar` (M3) renderede kun den valgte fane i Robolectric-golden; årsag umålt.
- Gratiskvoten var brugt ved start (429, `retryAfterMs` ≈ 14,5 t) → `-s <id> -m opencode-go/deepseek-v4.1-flash#max`; runde 2's 4 spor kostede ca. $0,25.
- Mutation + `git checkout -- <fil>` sletter ucommittede rettelser i samme fil → commit først.
- Robolectric bruger nu `android.app.Application` globalt (`robolectric.properties`); en test, der skal bruge `MyMenuApp`/Hilt, skal sætte det eksplicit.
- `tools/new-worktree.sh` skærer altid fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- `verifyRoborazziDebug` i samme kald som `testDebugUnitTest` får screenshot-tests til at sammenligne → isolerede genkørsler overskriver port-XML'erne; gem fejllisten først.
- Brief-filer skrives med `Write`, ikke heredoc i Bash.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
