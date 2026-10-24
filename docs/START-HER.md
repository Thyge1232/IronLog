# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (morgen)

- **Stand & Worktrees:** `main` @ denne commit, 17 foran `origin/main`. `redesign` @ `e1b7c74` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees (`rd5-*`, `rd6-*` ryddet).
- **Testtal & Porte:** `redesign` @ `b38502d`: `tests=1048 suites=104`, `failures=0`, 0 røde goldens (73); `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` grønne i samme kald. `main` uændret (1101 / 106).
- **Udført:** runde 5 (`9317657`: E `AnalyticsScreen.kt` slettet, A hviledag + cockpit-`programId`-Flow, B1/B2 dobbelt progression, C blokdom, D 4 kandidater; Argon-fix `e001211`); runde 6 (`e1b7c74`: F −5.118 l. død Progress-state, G key lifts "Edit" + "Log weight"); beslutning 18 + 6 goldens AUTO-BESLUTTET (`08359e9`, `b38502d`); Fase 0–runde 4 arkiveret (`docs/arkiv/2026-10-24/`).

## Åbent / Næste handling

1. **Ejer-review:** beslutning 18 (`docs/redesign/owner_decisions.md`, AUTO-BESLUTTET) + 6 re-recordede goldens; B1-kandidat: dobbelt progression uden `underPrescribed`-spærre (`implementation_log.md` på `redesign`, produktvalg).
2. **Telefonen (kræver ejerens ord, RD-R5):** installér redesign-appen → mål D3 64dp, B2 stepper-kort på 360dp, "Key lifts"-titel ved fontskala 1.3; backup → gendan i den nye app `[UMÅLT]`.
3. Kodekandidater uden telefon: `AnalyticsViewModel` dag fryst ved VM-start + `LogBodyweightSheet.kt:111` vægur; kropsvægt kun med valgt øvelse; "Per side"-golden; fokusmarkering under numpad.
4. Udskudt af ejer: Exercises-fanen/utegnede ark (målbillede v2; inspomcp.dev senere).

## Nye fælder

- opencode `Background service failed to start`: servicen (`opencode serve --service`) bootede med `SQLiteError: database is locked` og svarer 500 på `/api/info` → stop processen (`tasklist`/`Stop-Process`), næste `opencode run` starter en ny (målt 2026-10-24, v2.1.3 → opgraderet til v2.1.4).
- Fuld port parallelt med en bygnings-Flash (ingen Gradle hos Flash) fangede 31 fejl før næste fletning uden ventetid (runde 5); tæller som ekstra Gradle-kald.
- Strenge `mockk<TimeSource>()` i cockpit-tests fejler, når VM'en læser uret uden for `programId`-grenen (runde 5, `e001211`).
- `verifyRoborazziDebug --tests X` i samme kald som `testDebugUnitTest --tests Y` kører kun X (`laeg-agentarbejde-ind` §1.5).
- Testnavne med punktum (`` `62.5 kg …` ``) kompilerer ikke på JVM.
- opencode-data ligger på `E:\userdata\opencode` (junction fra `C:\Users\vvvvv\.local\share\opencode`).
- Gratiskvoten opbrugt (429, `retryAfterMs` ≈ 12,6 t ved start 2026-10-24) → `opencode-go/deepseek-v4.1-flash#max`.
- Mutation + `git checkout -- <fil>` sletter ucommittede rettelser i samme fil → commit først.
- Robolectric bruger `android.app.Application` globalt (`robolectric.properties`); en test med `MyMenuApp`/Hilt sætter det eksplicit.
- `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- Brief-filer skrives med `Write`, ikke heredoc i Bash.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
