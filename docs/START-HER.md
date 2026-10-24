# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (morgen)

- **Stand & Worktrees:** `main` uændret i kode, 18 foran `origin/main`. `redesign` @ `4b2ad36` (`E:/ironlog-redesign`), ikke pushet. Runde 8 kører: `E:/ironlog-rd8-k` (`agents/rd8-k`), `E:/ironlog-rd8-l` (`agents/rd8-l`).
- **Testtal & Porte:** `redesign` @ `56a501b`: `tests=1054 suites=104`, `failures=0`, 0 røde goldens (75); `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` grønne i samme kald; mutation H, I1, I3 røde. `main` uændret (1101 / 106).
- **Udført:** runde 7 (H B1-spærre, I Progress-dato/kropsvægt, J fokuskant + per-side-golden; `fb78e5a`); beslutning 18 + 19 ejer; status pr. ID i `docs/redesign/redesign-grundlag.md` §6; S3-03 Log (`4b2ad36`, Argon-enkeltrettelse).

## Åbent / Næste handling

1. **Runde 8 (`implementation_log.md` §Runde 8 på `redesign`):** K `drainToggleDbChannel`-test, L dato fra `TimeSource` i analytics → review → flet → fuld port (S3-03-rettelsen kompileres her første gang) + mutation. Ejer-review: per-side-golden ×2 (`56a501b`, AUTO-BESLUTTET).
2. **Telefonen (kræver ejerens ord, RD-R5):** installér redesign-appen → mål D3 64dp, B2 stepper-kort på 360dp, "Key lifts"-titel ved fontskala 1.3; backup → gendan i den nye app `[UMÅLT]`.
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
