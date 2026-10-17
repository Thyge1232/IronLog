---
name: laeg-agentarbejde-ind
description: Den ledende sessions faste gennemgang og efterprøvning via en NY, FRISK Argon-reviewer-subagent før en Flash-subagents leverance (worktree/gren + diff + rapport) flettes ind på main. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen", "gennemgå agentens arbejde" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind — Frisk Argon Review & Fletning (IronLog)

En `Flash`-subagents rapport er en **påstand, ikke et bevis**: agenten så kun sit eget worktree.
**Hovedsessionen må ALDRIG selv skimme og flette en `Flash`-leverance direkte.** Ethvert review skal udføres af en **NY, FRISK Argon-subagent** (`TypeName: "research"`, `Model: "inherit"` / `"pro"`) med helt ren kontekst, før grenen må flettes ind på `main`.

## 1. Spawn en NY, FRISK Argon-reviewer-subagent (`Argon → Frisk Argon`)

Når `Flash` melder færdig på `agents/<slug>`, spawner hovedsessionen en ny `research`-subagent (`Model: "inherit"` når hovedsessionen er Argon, ellers `"pro"`) med denne faste tjekliste:

1. **Tjek mandat, filgrænser, kommentar-loft (`0–3 linjer`) og megafil-opdeling (`> 1.000 linjer`):**
   ```bash
   git diff --name-status main...agents/<slug>
   python tools/detect_antipatterns.py $(git diff --name-only main...agents/<slug> -- '*.kt')
   ```
   - Sammenlign de ændrede filer med `Mandat`-feltet i `Flash`-rapporten (`docs/arkitektur/SKABELONER.md` §2).
   - Er filer rørt uden for opgaven, er `review-evidence.md` eller `screenshots/*.png` rørt af en builder, eller har agenten efterladt kommentarblokke `> 3 linjer` (`PROSE_COMMENT_BLOCK`), er dommen **`FAIL`**.
   - Var en redigeret fil `> 1.000 linjer`, skal den ombyggede komponent være udtrukket til en selvstændig fil i samme pakke.

2. **Læs hele `git diff main...agents/<slug>` og de ændrede kildefiler direkte fra disk:**
   - Er der flere leverancer, gennemgås **`LAV` først**, derefter `MIDDEL` og `HØJ`.
   - Kontrollér alle 8 QA-områder (`ux-qa`):
     - **K13 & Tokens (`DESIGN.md`):** Kun tilladte sp-størrelser (`11/12/14/18/22/28sp`), ingen rå hex (`Color(0x...)`) uden for `ui/theme/`, `InterFontFamily` til prosa/labels og `DataFontFamily` (`tnum`) kun til tal/data.
     - **WCAG-kontrast i BEGGE temaer (`ui-measure`):** Kør `python .agents/skills/ui-measure/uimeasure.py` på alle nye/ændrede flader og tekstfarver i både Light og Dark mode (krav: ≥ 4,5:1 normal tekst, ≥ 3,0:1 UI-komponent/stor tekst, ≥ 7,0:1 primære træningstal).
     - **Plads- og layout-disciplin (ingen klemte tal):** Verificér at ny padding/border/typografi ikke klemmer smalle kolonner (fx `"137.5"` i 50dp celler, `BLD-05`), og at touch targets er `≥ 48dp`.
     - **Domæne & arkitektur:** Eksplicit `Locale.US`/`Locale.ENGLISH` (regel 28), aldrig beregnet `Float` i `formatWeight` (regel 29), injicerede dispatchers/tid (regel 1, 11).

3. **Lav mutationsprøven (ved ny logik eller ny test):**
   - Verificér at testen faktisk fejler, hvis betingelsen/konstanten vendes, eller tjek assertionen direkte mod grænseværdien.

4. **Aflevér Argon QA-dom efter `docs/arkitektur/SKABELONER.md` §5 (maks. 40 linjer, nul AI-prosa):**
   - Dom: `PASS | FAIL | RISK` + målte kontrasttal (Light/Dark) + `fil:linje` + nummereret `FIX [id]`-liste.

## 2. Hovedsessionens 3 afgørelser efter Frisk Argon Review

- **Flet (`PASS`):** Den friske Argon-reviewer fandt `0` fejl (`FIX`-listen er tom). Hovedsessionen fletter og kører porte (trin 3).
- **Flet efter mikro-rettelse:** Kun trivielle 1-linjes ting (fx hovedbogs-statuslinje eller `PROJEKTKORT.md`).
- **Afvis (`FAIL`):** Koden har fejl, pladsproblemer, kontrastbrud eller kommentarblokke `> 3 linjer`. Send `FIX [id]`-listen tilbage til `Flash`-subagenten i samme worktree (`send_message`), og lad den friske Argon-reviewer verificere rettelsen.

## 3. Fletning, Porte og Oprydning i Hovedtræet (`main`)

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
