# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (nat, autonom kæde)

- **Stand & Worktrees:** `main` @ denne commit (ikke pushet). `redesign` @ `228ae4d` (`E:/ironlog-redesign`, ikke pushet). Ingen agent-worktrees. Mapperester til manuel sletning: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`.
- **Testtal & Porte:** `redesign` @ `5cacac6`: fuld port `tests=1057 suites=104`, `failures=75` = alle 75 goldens (C1-farver; registreret `baseline.md` §3, re-record efter T1b); compile, `designRules`, `checkDesignSync` grønne. `main` 1101/106 (uændret kode).
- **Udført:** C1 fastlåst (#26, `8b65af4`); begreber + køreplan (#27); gammelt design arkiveret (`docs/arkiv/2026-10-24/gammelt-design/`); T1a farver/radier, R1a/R2/R3 megafilopdeling flettet (`8251b84`) + skygningsfix (`5cacac6`); mandat #28 + overleveringskæde; `opslag`-agent (Haiku); Sonnet-review af rene flytninger (AGENTS.md).

## Åbent / Næste handling

1. **Køreplan C1 under mandat #28** (`docs/redesign/implementation_log.md` §Køreplan C1): næste runde = **T1b** (Roboto Flex + motion + `DESIGN.md` helt fra Fundament; Opus-reviewer) parallelt med **T2** (4dp-regel + `checkDesignSync`-kandidat i samme fil) og **R1b/R3b** (Sonnet/Opus efter måling). Efter T1b: re-record alle goldens som `AUTO-BESLUTTET`. K1/S1 venter til ugekvoten er nulstillet (#28).
2. **`[AUTO-BESLUTTET]` owner_decisions #22** og 4 foreslåede rettelser (#8, #20, #21, #22) venter på ejer; blokerer ikke køreplanen.
3. **`[UMÅLT]` domæne:** tæller `ProgressionEngine` ikke-udførte øvelser som "Reps short", når et pas afsluttes før tid (review C2)?
4. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-11 (køreplan S1).

## Nye fælder

- Reviewere uden Gradle overser skygning efter flytning (2 compile-fejl runde T1a/R): skygningstjek i `laeg-agentarbejde-ind` §2. `git diff --color-moved` kræver `--color-moved-ws=allow-indentation-change` for at se flyttede medlemmer.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler (`Failed to change directory`); brug kun den variabel til `opencode api`.
- Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner (skill `overlevering`).

- Status kun her; `redesign`:`docs/START-HER.md` er en henvisning. `docs/redesign/` er spejlet fra `redesign` (`bb57f46`); ret kun på `redesign`, spejl med `git checkout redesign -- docs/redesign`.

- `claude mcp add` i PowerShell: brug `claude.cmd mcp add <navn> -- cmd /c npx -y <pakke>` (shim sluger `--`); MCP-værktøjer (Inspo, Raven) indlæses først efter genstart.
- WebFetch kan ikke læse m3.material.io (JS-app).
- Canvas-arbejde: skill `canvas` (konflikt ved publish, render-kontrol).
- `opencode api` fra Git Bash: `export MSYS_NO_PATHCONV=1`; forældede worktrees fjernes med `opencode api worktree.refresh -d '{"projectID":"<id>"}'`.
- `rm -rf /e/ironlog-<x>` blokeres → ejeren sletter selv. `E:\ironlog-sl-shell`, `E:\ironlog-datestrip` (uden `.git`) venter.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- opencode `Background service failed to start` (`database is locked`): stop processen, næste `opencode run` starter en ny.
- `verifyRoborazziDebug --tests X` sammen med `testDebugUnitTest --tests Y` kører kun X (`laeg-agentarbejde-ind` §1.5).
- Testnavne med punktum kompilerer ikke på JVM. Mutation + `git checkout -- <fil>` sletter ucommittede rettelser → commit først.
- opencode-data: `E:\userdata\opencode`. Gratiskvoten opbrugt → `opencode-go/deepseek-v4.1-flash#max`.
- Robolectric bruger `android.app.Application` globalt; test med `MyMenuApp`/Hilt sætter det eksplicit.
- `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- Brief-filer skrives med `Write`. `recordRoborazziDebug` kan crashe efter PNG'erne → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
