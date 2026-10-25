# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-25 (runde C2 i gang; ejer-interview #36)

- **Stand & Worktrees:** `main` @ denne commit, `redesign` @ `2d85758` (ingen pushet). Åbne: `E:/ironlog-c2-log` (`agents/c2-log`, Flash-builder kørte ved overlevering → `C:/Users/vvvvv/AppData/Local/Temp/claude/e--Ironlog/c3ffd3fd-9760-4c82-bddf-e622ea4f8461/scratchpad/oc-c2-log.jsonl`), `E:/ironlog-c2-builder` (`agents/c2-builder` @ `7851380`, Flash-review kørte → `oc-rev-c2-builder.jsonl`), `E:/ironlog-t-afbrudt` (`agents/t-afbrudt` @ `4869679`, PASS). Briefs: `C:/Users/vvvvv/AppData/Local/Temp/claude/e--Ironlog/c3ffd3fd-9760-4c82-bddf-e622ea4f8461/scratchpad/briefs/`. Redesign-app installeret på telefonen med gendannede data.
- **Testtal & Porte:** `redesign` @ `7c6af6e`: `tests=1107 suites=110 failures=0`, alle 5 porte grønne. `t-afbrudt` + `c2-builder` umålt i fuld port (forventet 1110: +2 afbrudt, +1 kort-tekst).
- **Udført:** S2 landet (køreplan C1 lukket); `t-afbrudt` besvarer Åbent-pkt. "Reps short": uudført øvelse ændrer hverken mål eller tæller (guard `WorkoutSessionViewModel.kt:2398`, mutation → 1 rød); #35 (ejerens telefonpunkter), #36 (interview).

## Åbent / Næste handling

1. **Land C2 (#35):** når `c2-log` afleverer → review-brief efter `rev-c2-builder.md`-mønsteret (risici: VM-flag i `scaffoldUiState`, skjult bundbar/DateStrip, timer ≤ 56dp, SET-kolonne). Flet `t-afbrudt`, `c2-builder`, `c2-log` til `redesign` → ét fuldt Gradle-kald → goldens ses (kontaktark) og optages `[AUTO-BESLUTTET]` → baseline/hovedbøger (`laeg-agentarbejde-ind`, `levering-og-efterproevning`).
2. **Ejer tester C2 på telefonen** (`installDebug` i `E:/ironlog-redesign`; godkendelse af goldens og #29–#36 sker sådan, #36).
3. **Oprydningsrunde (#36):** "Block sync" overalt (UI, tests, AI-rapport), sandfærdig blokskifte-tekst, AI export 4W/12W/6M/1Y, `FontWeight.Bold` → 650, `contentDescription` "N of M sets", død kode (`blockAccent*`, `lastSavedText`), GRID-baseline, screenshot-kommentarer, golden for blokskifte-dialogen.
4. **Flet `redesign` → `main`** (strukturpunkt; ejer-"Go" kræves, rammer live app).
5. **Efter fletning, én runde hver (#36):** rest days i builder, log-preview i SlotEdit, e1RM/PR på bibliotek, timer "Next:" + "Open set", backup-statistik, Picker "All" + "Create new", Primary/Secondary-muskler, Efter træning "Next time" + metrics.
6. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-11.

## Nye fælder

- Flash-`testing` skrev en tautologisk repository-test og ugyldige MockK-kald (`fourthArg`, `import io.mockk.capture`): kør testklassen + én mutation før review. Xiaomi: `installDebug` kræver "Installér via USB" + tryk på telefonen. Python/PIL tager ikke `/c/...`-stier → brug `C:/...`.
- `FontVariation`/`Font(variationSettings=)` kræver `@OptIn(ExperimentalTextApi::class)` (compile-fejl; reviewer påstod modsat, runde T1b).
- `git worktree remove --force` sletter selv mappen; `rm -rf /e/ironlog-<x>` blokeres → ejeren sletter `E:\ironlog-sl-shell`, `E:\ironlog-datestrip` (uden `.git`).
- Reviewere uden Gradle overser skygning efter flytning (2 compile-fejl runde T1a/R): skygningstjek i skill `review-gren` §2. Begge K1-reviewere overså også en compile-fejl og en usynlig form → goldens ses før optagelse (`laeg-agentarbejde-ind` §3). `git diff --color-moved` kræver `--color-moved-ws=allow-indentation-change` for at se flyttede medlemmer.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler (`Failed to change directory`); brug kun den variabel til `opencode api`.
- Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner (skill `overlevering`).
- Status kun her; `redesign`:`docs/START-HER.md` er en henvisning. `docs/redesign/` er spejlet fra `redesign` (`bb57f46`); ret kun på `redesign`, spejl med `git checkout redesign -- docs/redesign`.

- Canvas-arbejde: skill `canvas` (konflikt ved publish, render-kontrol).
- `opencode api` fra Git Bash: `export MSYS_NO_PATHCONV=1`; forældede worktrees fjernes med `opencode api worktree.refresh -d '{"projectID":"<id>"}'`.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- opencode `Background service failed to start` (`database is locked`): stop processen, næste `opencode run` starter en ny.
- `verifyRoborazziDebug --tests X` sammen med `testDebugUnitTest --tests Y` kører kun X (`laeg-agentarbejde-ind` §1.5).
- Testnavne med punktum kompilerer ikke på JVM. Mutation + `git checkout -- <fil>` sletter ucommittede rettelser → commit først.
- opencode-data: `E:\userdata\opencode`.
- Robolectric bruger `android.app.Application` globalt; test med `MyMenuApp`/Hilt sætter det eksplicit.
- `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- Brief-filer skrives med `Write`. `recordRoborazziDebug` kan crashe efter PNG'erne → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
