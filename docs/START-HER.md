# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-25 (autonom kæde, S1 landet; næste S2)

- **Stand & Worktrees:** `main` @ denne commit (ikke pushet). `redesign` @ `6859981` (`E:/ironlog-redesign`, ikke pushet). Ingen agent-worktrees. Mapperester til manuel sletning: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`.
- **Testtal & Porte:** `redesign` @ `8bda433`: fuld port `tests=1108 suites=110 failures=0`; compile, `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` grønne efter re-record af 36 goldens. `main` 1101/106 (uændret kode).
- **Udført:** S1 i 3 spor (`4442019` Today/Log, `fd12c03` sæt/numpad, `8f61040` efter træning/survey/kopi/notifikation); Flash-review PASS ×3 med 6 rettelser; Argon-fix compile-import + CopyHistory-test; #33; måling af Flash-reviewer (`implementation_log.md` MÅLING S1).

## Åbent / Næste handling

1. **Køreplan C1 (#28 + #29):** alle rækker lukket undtagen **S2** (Program: liste, Builder, SlotEdit, Cockpit, ark, muskelmål, nyt program, blokskifte; kræver K1, K2, R2 — lukket). `ProgramBuilderScreen.kt` 811 l.
2. **Ejer-review:** goldens `0ef1e94` (75), `9d06d42` (15), `46039ee` (23), `79f2874` (15), `6142a46` (16), `8bda433` (36); #29–#33; `[AUTO-BESLUTTET]` #22 og 4 foreslåede rettelser (#8, #20, #21, #22). Ejer-spørgsmål effort: `#max` beholdt; MÅLING S1 er grundlaget.
3. **`[UMÅLT]` domæne:** tæller `ProgressionEngine` ikke-udførte øvelser som "Reps short", når et pas afsluttes før tid (review C2)?
4. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-11 kan nu måles (S1 landet; `run-ironlog`).

## Nye fælder

- `FontVariation`/`Font(variationSettings=)` kræver `@OptIn(ExperimentalTextApi::class)` (compile-fejl; reviewer påstod modsat, runde T1b).
- `git worktree remove --force` sletter selv mappen; `rm -rf /e/ironlog-<x>` blokeres → ejeren sletter `E:\ironlog-sl-shell`, `E:\ironlog-datestrip` (uden `.git`).
- Reviewere uden Gradle overser skygning efter flytning (2 compile-fejl runde T1a/R): skygningstjek i skill `review-gren` §2. Begge K1-reviewere overså også en compile-fejl og en usynlig form → goldens ses før optagelse (`laeg-agentarbejde-ind` §3). `git diff --color-moved` kræver `--color-moved-ws=allow-indentation-change` for at se flyttede medlemmer.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler (`Failed to change directory`); brug kun den variabel til `opencode api`.
- Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner (skill `overlevering`).

- Status kun her; `redesign`:`docs/START-HER.md` er en henvisning. `docs/redesign/` er spejlet fra `redesign` (`bb57f46`); ret kun på `redesign`, spejl med `git checkout redesign -- docs/redesign`.

- `claude mcp add` i PowerShell: brug `claude.cmd mcp add <navn> -- cmd /c npx -y <pakke>` (shim sluger `--`); MCP-værktøjer (Inspo, Raven) indlæses først efter genstart.
- WebFetch kan ikke læse m3.material.io (JS-app).
- Canvas-arbejde: skill `canvas` (konflikt ved publish, render-kontrol).
- `opencode api` fra Git Bash: `export MSYS_NO_PATHCONV=1`; forældede worktrees fjernes med `opencode api worktree.refresh -d '{"projectID":"<id>"}'`.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- opencode `Background service failed to start` (`database is locked`): stop processen, næste `opencode run` starter en ny.
- `verifyRoborazziDebug --tests X` sammen med `testDebugUnitTest --tests Y` kører kun X (`laeg-agentarbejde-ind` §1.5).
- Testnavne med punktum kompilerer ikke på JVM. Mutation + `git checkout -- <fil>` sletter ucommittede rettelser → commit først.
- opencode-data: `E:\userdata\opencode`. Gratiskvoten opbrugt → `opencode-go/deepseek-v4.1-flash#max`.
- Robolectric bruger `android.app.Application` globalt; test med `MyMenuApp`/Hilt sætter det eksplicit.
- `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- Brief-filer skrives med `Write`. `recordRoborazziDebug` kan crashe efter PNG'erne → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
