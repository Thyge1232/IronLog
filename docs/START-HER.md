# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Argon = orkestratoren = DeepSeek i en interaktiv opencode-session (ejer 2026-10-25; `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-25 (C2 landet; næste: ejer-test → oprydning)

- **Stand & Worktrees:** `main` @ denne commit, `redesign` @ `54b559a` (ingen pushet). Ingen agent-worktrees. Mapperester til manuel sletning: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/ironlog-t-afbrudt` (sti for lang). Goldens-kopi til ejeren: `E:/ironlog-goldens` (mørk/lys/andet, stand `19083f9`).
- **Testtal & Porte:** `redesign` @ `19083f9`: `tests=1112 suites=110 failures=0`; compile, `assembleDebug`, `verifyDesign`, `verifyRoborazziDebug` grønne efter 19 re-recordede goldens. `main` 1101/106 (uændret kode).
- **Udført:** C2 (#35) landet: `c2-log` (udvidet kort skjuler bundbar/ugestribe, kompakt timer, SET-kolonne), `c2-builder` (fulde dagnavne, back-off-tekst, bibliotek uden muskler; Argon-fix `8064a38` efter reviewer-misforståelse), `t-afbrudt` (uudført øvelse ændrer hverken mål eller tæller; mutation → 1 rød); #36 ejer-interview.

## Åbent / Næste handling

1. **Ejer tester C2 på telefonen** (`./gradlew installDebug` i `E:/ironlog-redesign`; Xiaomi kræver tryk på "Installér"; godkendelse af goldens og #29–#36 sker sådan, #36).
2. Indarbejd ejerens fund fra telefon-testen før oprydningsrunden.
3. **Oprydningsrunde (#36):** "Block sync" overalt (UI, tests, AI-rapport), sandfærdig blokskifte-tekst, AI export 4W/12W/6M/1Y, `FontWeight.Bold` → 650, `contentDescription` "N of M sets", død kode (`blockAccent*`, `lastSavedText`), GRID-baseline, screenshot-kommentarer, golden for blokskifte-dialogen.
4. **Flet `redesign` → `main`** (strukturpunkt; ejer-"Go" kræves, rammer live app).
5. **Efter fletning, én runde hver (#36):** rest days i builder, log-preview i SlotEdit, e1RM/PR på bibliotek, timer "Next:" + "Open set", backup-statistik, Picker "All" + "Create new", Primary/Secondary-muskler, Efter træning "Next time" + metrics.
6. PR-kort Progress 6M `[UMÅLT årsag]`; telefon LA-02/LA-03/LA-11.

## Nye fælder

- `[UMÅLT]` opencode-Argon: `skriv-brief` §Opencode forudsætter Claude Codes `run_in_background` + færdig-notifikation; fra opencode måles først, hvordan et `opencode run`-spor køres i baggrunden og følges (`python tools/oc-watch.py`).
- Flash-`testing` skrev en tautologisk repository-test og ugyldige MockK-kald (`fourthArg`, `import io.mockk.capture`): kør testklassen + én mutation før review. Xiaomi: `installDebug` kræver "Installér via USB" + tryk på telefonen. Python/PIL tager ikke `/c/...`-stier → brug `C:/...`.
- `FontVariation`/`Font(variationSettings=)` kræver `@OptIn(ExperimentalTextApi::class)` (compile-fejl; reviewer påstod modsat, runde T1b).
- `git worktree remove --force` sletter selv mappen; `rm -rf /e/ironlog-<x>` blokeres → ejeren sletter `E:\ironlog-sl-shell`, `E:\ironlog-datestrip` (uden `.git`).
- Reviewere uden Gradle overser skygning efter flytning (2 compile-fejl runde T1a/R): skygningstjek i skill `review-gren` §2. Begge K1-reviewere overså også en compile-fejl og en usynlig form → goldens ses før optagelse (`laeg-agentarbejde-ind` §3). `git diff --color-moved` kræver `--color-moved-ws=allow-indentation-change` for at se flyttede medlemmer.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler (`Failed to change directory`); brug kun den variabel til `opencode api`.
- Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner (skill `overlevering`).
- Status kun her; `redesign`:`docs/START-HER.md` er en henvisning. `docs/redesign/` er spejlet fra `redesign` (`bb57f46`); ret kun på `redesign`, spejl med `git checkout redesign -- docs/redesign`.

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
