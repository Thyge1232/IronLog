# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (nat)

- **Stand & Worktrees:** `main` @ denne commit (kun docs), ikke pushet. `redesign` @ `64bd769` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees.
- **Testtal & Porte:** ingen kode ændret i sessionen → porte `[UMÅLT]`. Seneste: `redesign` @ `f6ecb7d` 1057/104, 0 fejl; `main` 1101/106.
- **Udført:** beslutning 20–22 (`df6210d`, `bf7e00d`, `3c62e4a`): målbillede v3 = C1 Slate & Blue; 28 tavler (skærme, tilstande, ark, dialoger) i begge temaer i `docs/redesign/handoffs/maalbillede-v3/` (`64bd769`), artefakt https://claude.ai/artifact/MEPY3onBaJd174TcqnNWqP; plan D→T→K→S i `docs/redesign/implementation_log.md` §Målbillede v3; logik-dækning `logik-inventar.md` §9 (`5034e67`).

## Åbent / Næste handling

1. **Ejer:** godkend v3 eller "tegn resten" (mangler: Kalender/JumpToDate, AI-eksport +3 ark, Exercises-hub History, SlotEdit-ark, slet/omdøb-dialoger).
2. **`[ÅBEN]` owner_decisions #22:** "Start now" på fremtidig dag og Finish i ⋮ er AUTO-BESLUTTET; kræver ejer og `getNextScheduledDayId`-afklaring før bygning.
3. **Tema-runde T1** (kræver "Go"): hårdkodede M3-roller fra `Fundament.dc.html`, Roboto Flex som variabel fil, Vico, `DESIGN.md`+`Theme.kt` i samme commit; røde goldens kræver ejer. Fjederværdier og kontrast på nye tavler `[UMÅLT]` (kun beregnet).
4. Raven `audit_taste` kræver smagsprofil (5 spørgsmål, `get_taste_interview`); ikke kørt.
5. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-09 (`redesign-grundlag.md` §6).

## Nye fælder

- `claude mcp add` i PowerShell: brug `claude.cmd mcp add <navn> -- cmd /c npx -y <pakke>` (shim sluger `--`); MCP-værktøjer (Inspo, Raven) indlæses først efter genstart.
- Artifact-publish giver konflikt, når ejeren har gemt fra siden: læs `project/canvas.json` + berørte filer, flet, publicér igen. Bash-heredoc med mange citater fejler → skriv scriptet med Write.
- WebFetch kan ikke læse m3.material.io (JS-app).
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
