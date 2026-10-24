# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (sen nat)

- **Stand & Worktrees:** `main` @ denne commit, 24+ commits foran `origin/main` (ikke pushet). `redesign` @ `b7d2730` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees.
- **Testtal & Porte:** ingen kode ændret → porte `[UMÅLT]`. Seneste: `redesign` @ `f6ecb7d` 1057/104, 0 fejl; `main` 1101/106.
- **Udført:** canvas v41→v56 (5 review-runder + 9 nye tavlepar: Set-Reps, Today-End, Create program, AI export + vælg øvelse, Muskelmål, Kopiér historik, Custom progression, Brand-vælger); beslutninger i `redesign`:`docs/redesign/owner_decisions.md` #25 (`b7d2730`); skill `canvas` + `tools/canvas_render.py` (denne commit).

## Åbent / Næste handling

1. **Køreplan C1:** `docs/redesign/implementation_log.md` §Køreplan C1 (begreber: `owner_decisions.md` #27; facit #26). Punkt 1 er altid næste `[ÅBEN]`-række; hver række kræver "Go". I gang: T1a (`E:/ironlog-t1a-farver`, `agents/t1a-farver`, Flash) → frisk reviewer → fuld port; røde goldens tælles i `baseline.md` §3.
2. **`[ÅBEN]` owner_decisions #22** (Finish i ⋮, Start now): kræver ejer og `getNextScheduledDayId`-afklaring.
3. **`[UMÅLT]` domæne:** tæller `ProgressionEngine` ikke-udførte øvelser som "Reps short", når et pas afsluttes før tid (review C2)?
4. **Tema-runde T1** (kræver "Go"): M3-roller fra `Fundament.dc.html` → `Theme.kt` + `DESIGN.md` i samme commit.
5. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-09 (`redesign-grundlag.md` §6).

## Nye fælder

- Status kun her; `redesign`:`docs/START-HER.md` er en henvisning. `docs/redesign/` er spejlet fra `redesign` (`ffa7276`); ret kun på `redesign`, spejl med `git checkout redesign -- docs/redesign`.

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
