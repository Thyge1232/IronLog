---
name: laeg-agentarbejde-ind
description: Den ledende sessions faste gennemgang og efterprøvning via en NY, FRISK Argon-reviewer-subagent før en Flash-subagents leverance (worktree/gren + diff + rapport) flettes ind på main. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen", "gennemgå agentens arbejde" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind — Frisk Argon Review, Direkte Fix & Fletning (IronLog)

En `Flash`-subagents rapport er en **påstand, ikke et bevis**: agenten så kun sit eget worktree.
**Hovedsessionen må ALDRIG selv skimme og flette en `Flash`-leverance direkte.** Ethvert review skal udføres af en **NY, FRISK Argon-subagent** (Agent-værktøjet, `model: opus`; se `AGENTS.md` *Hvem gør hvad*) med helt ren kontekst og skriverettigheder i agentens worktree, før grenen må flettes ind på `main`.

## 0. Kompilér grenen før review (Argon, én gren ad gangen)

```bash
cd <worktree-sti> && ./gradlew compileDebugKotlin -q
```
Rød → fejlen sendes til builderen (eller rettes af revieweren med fejlteksten i briefen); grøn → nævn "compile grøn" i reviewer-briefen, så revieweren ikke jagter kompileringsfejl.

## 1. Spawn en NY, FRISK Argon-reviewer-subagent (Agent-værktøjet, `model: opus`)

Når `Flash` melder færdig på `agents/<slug>`, spawner hovedsessionen en ny Agent-subagent (`model: opus`, baggrund) i worktreet med denne faste instruks:

1. **Tjek mandat, filgrænser, kommentar-loft (`0–3 linjer`) og megafil-opdeling (`> 1.000 linjer`):**
   ```bash
   git diff --name-status main...agents/<slug>
   python tools/detect_antipatterns.py $(git diff --name-only main...agents/<slug> -- '*.kt')
   ```
   - Sammenlign de ændrede filer med `Mandat`-feltet i `Flash`-rapporten (`docs/arkitektur/SKABELONER.md` §2).
   - Ændrede grenen > ca. 30 linjer i en fil `> 1.000 linjer`, skal den ombyggede komponent være udtrukket til en selvstændig fil i samme pakke, i en ren flyt-commit før UI-commitet (bevises med et kommentar-strippet diff).

2. **Læs hele `git diff main...agents/<slug>` og de ændrede kildefiler direkte fra disk:**
   - Kontrollér alle 8 QA-områder (`ux-qa`):
     - **K13 & Tokens (`DESIGN.md`):** Kun tilladte sp-størrelser (`11/12/14/18/22/28sp`), ingen rå hex (`Color(0x...)`) uden for `ui/theme/`, `InterFontFamily` til prosa/labels og `DataFontFamily` (`tnum`) kun til tal/data.
     - **WCAG-kontrast i BEGGE temaer (`ui-measure`):** Kør `python .agents/skills/ui-measure/uimeasure.py` på alle nye/ændrede flader og tekstfarver i både Light og Dark mode (krav: ≥ 4,5:1 normal tekst, ≥ 3,0:1 UI-komponent/stor tekst, ≥ 7,0:1 primære træningstal).
     - **Plads- og layout-disciplin (ingen klemte tal):** Verificér at ny padding/border/typografi ikke klemmer smalle kolonner (fx `"137.5"` i 50dp celler, `BLD-05`), og at touch targets er `≥ 48dp` (`.clickable` før indre visuel padding).
     - **Domæne & arkitektur:** Eksplicit `Locale.US`/`Locale.ENGLISH` (regel 28), aldrig beregnet `Float` i `formatWeight` (regel 29), injicerede dispatchers/tid (regel 1, 11).

3. **RET SELV fundne fejl direkte i worktreet (Nul Ping-Pong):**
   - Finder den friske Argon-reviewer konkrete fejl — fx manglende/forkerte imports, kontrast-tokens under `4.5:1`, forkert modifier-rækkefølge på touch-targets, ubrugte konstanter eller en overset kommentarblok `> 3 linjer` — **retter, måler (`uimeasure.py` + `detect_antipatterns.py`) og committer den friske Argon-reviewer SELV rettelsen direkte på `agents/<slug>` i samme tur!**
   - Kun hvis selve opgaven eller arkitekturen er fundamentalt forfejlet (`FAIL`), afvises grenen.

4. **Aflevér Argon QA-dom efter `docs/arkitektur/SKABELONER.md` §5 (maks. 40 linjer, nul AI-prosa):**
   - Dom: `PASS` (inkl. hvilke fejl Argon selv rettede og committede i worktreet) eller `FAIL` + målte kontrasttal (Light/Dark) + `fil:linje`.

## 2. Fletning, Porte og Oprydning i Hovedtræet (`main`)

Når den friske Argon-reviewer melder `PASS`:
1. **Flet og verificér sekventielt i hovedtræet (`AGENTS.md` §3):**
   - **Ved del-fletning:**
     ```bash
     git merge --no-ff agents/<slug>
     ./gradlew testDebugUnitTest --tests "com.example.mymenuapp.<BerørtTest>" designRules
     ```
   - **Ved rundens sidste fletning (Fuld Port — ét samlet Gradle-kald):**
     ```bash
     git merge --no-ff agents/<slug>
     ./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
     ```
2. **Opdatér hovedbøger og arkitekturkort i samme commit:**
   - `docs/arkitektur/PROJEKTKORT.md` (ved nye udtrukne filer fra `> 1.000 linjer` megafiler, nye VMs/DAOs/repos).
   - `docs/baseline.md` (hvis `printTestCount` eller Room-skema ændrede sig; maks. 5 rækker).
   - `bash tools/open-items.sh` (arkivér lukkede runder/handoffs til `docs/arkiv/`).
3. **Ryd worktree og gren op (kun efter grønne porte på `main`, regel 19c):**
   ```bash
   rm -rf <worktree-sti>
   git worktree prune
   git branch -d agents/<slug>
   ```
