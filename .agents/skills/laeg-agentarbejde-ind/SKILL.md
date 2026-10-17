---
name: laeg-agentarbejde-ind
description: Den ledende sessions faste gennemgang og efterprøvning før en subagents leverance (worktree/gren + diff + rapport) flettes ind på main. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen", "gennemgå agentens arbejde" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind (IronLog)

En subagents rapport er en **påstand, ikke et bevis**: agenten så kun sit eget worktree. Luk hullet før noget rammer `main`.

## Gør dette

1. **Tjek arbejdstræ, mandat, kommentar-loft (`0–3 linjer`) og golden-filer først:**
   ```bash
   git worktree list
   git diff --name-status main...agents/<slug>
   python tools/detect_antipatterns.py $(git diff --name-only main...agents/<slug> -- '*.kt')
   ```
   - Sammenlign de ændrede filer med `Mandat`-feltet i agentens rapport (`docs/arkitektur/SKABELONER.md` §2). Er filer rørt uden for opgaven, er `review-evidence.md` eller `screenshots/*.png` rørt af en builder, eller har agenten efterladt kommentarblokke `> 3 linjer` (`PROSE_COMMENT_BLOCK`), rettes/afvises leverancen.

2. **Efterprøv efter Konfidens-niveau (`AGENTS.md` §3):**
   - Er der flere leverancer, læses **`LAV` først** (hvor runden er mest sårbar).
   - **`LAV`:** merges ikke; sendes til ny runde eller løses i eget spor.
   - **`MIDDEL`:** læs hele `git diff main...agents/<slug>` og efterprøv **hvert** punkt under `Usikkerheder`.
   - **`HØJ`:** tjek at rapporten har både genkørbar kommando og **kontrafaktisk linje**, og lav mindst én stikprøve direkte i kildefilen (`fil:linje` + kaldsvej fra skærmen ned).

3. **Lav mutationsprøven på ny logik eller ny test:**
   - Har agenten tilføjet en beregning, en `if`-gate eller en test: verificér at testen faktisk fanger en fejl ved kortvarigt at vende betingelsen/konstanten (eller læse assertionen mod grænseværdien) og se netop den forventede test fejle — og gendan bagefter. En test, der forbliver grøn når koden ødelægges, beviser intet.

4. **Træf én af de 3 afgørelser (`AGENTS.md` §3):**
   - **Flet:** Koden holder, acceptkriteriet er opfyldt.
   - **Flet efter rettelse:** Kun små, adfærdsneutrale rettelser (fx manglende import, kommentar eller hovedbogs-statuslinje).
   - **Afvis:** Koden løser ikke opgaven eller bryder en regel. Commit mellemtilstanden på `agents/<slug>` med en besked der navngiver *hvad der er rigtigt* og *hvad der er forkert*, og **behold** worktree + gren til næste agent.

5. **Flet og verificér efter 2-trins modellen (`AGENTS.md` §3):**
   - **Ved del-fletning (flere spor i samme runde mangler):**
     ```bash
     git merge --no-ff agents/<slug>
     ./gradlew testDebugUnitTest --tests "com.example.mymenuapp.<BerørtTest>" designRules
     ```
   - **Ved rundens sidste fletning (Fuld Port — ét samlet Gradle-kald):**
     ```bash
     git merge --no-ff agents/<slug>
     ./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
     ```
   - Opdatér i samme commit (eller som del af merge-afslutningen):
     - `docs/baseline.md` (hvis `printTestCount` eller Room-skema flyttede sig; behold maks. de 5 nyeste rækker).
     - `docs/arkitektur/PROJEKTKORT.md` & `DATAFLOW-OG-RISICI.md` (ved ny/fjernet VM, DAO, repo, DI eller fil >1.000 linjer).
     - Lukkede poster (`[LUKKET <dato> — <hvorfor>]`) og kandidatfund i `docs/<område>/implementation_log.md`.
     - **Token-budget & arkivering (Argons pligt):** Kør `bash tools/open-items.sh`. Når en runde/handoff er lukket, eller en aktiv fil i `docs/<skærm>/` overstiger 150 linjer, flyttes de lukkede afsnit/handoffs til `docs/arkiv/`.

6. **Ryd worktree og gren op (kun efter grønne porte på `main`, regel 19c):**
   ```bash
   rm -rf <worktree-sti>        # Kør fra Git Bash (håndterer Gradles 275-tegns stier)
   git worktree prune
   git branch -d agents/<slug>  # lille -d beviser at grenen er fuldt merget i HEAD
   ```

## Må ikke

- Flette en `agents/<slug>`-gren ind på `main` uden selv at have tjekket `git diff --name-status` og kørt portene i hovedtræet.
- Stole på agentens citerede testtal uden at køre `./gradlew printTestCount` (`results just now`) efter fletning.
- Slette et worktree ved **Afvis** (næste agent skal arve mellemtilstanden).
- Bruge `git branch -D` (store `-D`) ved oprydning efter fletning — lille `-d` er din garanti for, at intet u-merget arbejde går tabt.
