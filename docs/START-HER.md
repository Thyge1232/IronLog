# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (morgen)

- **Stand & Worktrees:** `main` uændret i kode. `redesign` @ `b506cd8` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees.
- **Testtal & Porte:** `redesign` @ `f6ecb7d`: `tests=1057 suites=104`, `failures=0`, 0 røde goldens (75); `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` grønne i samme kald; mutation runde 7 (3/3) og 8 (2/2) røde. `main` uændret (1101 / 106).
- **Udført:** runde 7 (B1-spærre, Progress-dato, fokuskant, per-side-golden) og 8 (S3-03 Log, `drainToggleDbChannel`-test, dato fra `TimeSource` i analytics); status pr. ID i `docs/redesign/redesign-grundlag.md` §6.

## Åbent / Næste handling

1. **Ejer-review:** per-side-golden ×2 (`56a501b`, AUTO-BESLUTTET).
2. **Telefonen:** redesign-appen installeret ved siden af den gamle (`com.example.ironlog.redesign`), backup gendannet af ejer 2026-10-24 (114 sessioner vist). Detailmålinger (64dp, 360dp-stepper) stoppet af ejer: "design er ikke færdig". Kandidat: PR-kort tomt over 6M (`implementation_log.md` sidste post).
3. Telefon/ejer fra grundlaget §6: LA-02/LA-03 (tommelfingerzone, 48dp ✓), LA-09 (hvile pr. øvelse, ejerbeslutning).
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
