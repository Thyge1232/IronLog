---
name: training-product-review
description: Helikopterperspektivisk produkt- og systemanalyse af IronLog som ét samlet træningssystem. Brug når appen skal vurderes på tværs af features — kerne-loop, feedback loops, SFRA træningslogik, periodiseringsevaluering, data availability, manglende capabilities, produktretning og decision mapping. Kortlægger hvilke træningsbeslutninger appen faktisk understøtter, læser eksisterende owner_decisions og domain-laget FØR den anbefaler noget, kræver fil:linje som evidens, og gemmer rapporten i docs/product-review/. Skriver aldrig kode.
---

# Training Product Review

Systemisk analyse af IronLog som ét samlet træningssystem for erfarne styrkeløftere.

## Harness & Guardrails

1. **Du skriver ALDRIG kode.** Hverken Kotlin, XML eller Gradle. Du producerer udelukkende én rapportfil.
2. **Du rører ALDRIG telefonen eller emulator.** Ingen adb, ingen builds, ingen tests (se `AGENTS.md` regel 3b).
3. **Du producerer præcis én rapport på disk:** `docs/product-review/<ÅÅÅÅ-MM-DD>-product-review.md`. Bekræft altid med `Gemt i: <filsti>`.
4. **Du starter uden samtalens kontekst.** Alt der kun er sagt mundtligt findes ikke.
5. **Progressive Disclosure:** Detaljerede specifikationer, matricer og skabeloner findes i `references/` og `scripts/`. Læs dem ved behov.

## Redesign-tilstand (uvildig gennemgang)

- **Udløses** når ejeren beder om en uvildig gennemgang som grundlag for et redesign. Briefens outputsti og denne sektion går forud for resten af skillen.
- **Egen vurdering først:** læs ikke `docs/**/handoffs/`, `docs/**/qa-report.md`, `docs/system-review/` eller `docs/product-review/` før dine egne fund er skrevet. Ingen DELTA-tilstand. Bagefter må tidligere rapporter læses til en sektion "Afviger fra tidligere review" (ID + fil:linje).
- **Ejerbeslutninger må udfordres:** `owner_decisions.md` læses, men er ikke bindende. Uenighed markeres `[UDFORDRER docs/<omr>/owner_decisions.md:<linje>]` med citat og fil:linje-begrundelse; enighed nævnes ikke.
- **Husets regler er ikke målestok:** `DESIGN.md` (The Heavy Forge Console, K13-typografi, tokens), `PRODUCT.md`, UI-copy-regler og konventioner i `AGENTS.md` beskriver nuværende tilstand, ikke facit. Fund vurderes mod brugerens opgave og etableret UX/træningsfaglighed; afvigelse fra en husregel markeres `[UDFORDRER <fil>:<linje>]`. Undtaget: telefon-/datasikkerhed (live træningsdatabase) gælder fuldt.
- **Bevar / fjern:** rapporten har en sektion med det, et redesign skal bevare, og det, det kan fjerne (funktion, skærm, mønster), hver med fil:linje.
- Fund-loftet hæves fra 8 til 15. Sektion 5 "Do Not Build" bliver "Do Not Build — enig/udfordret".

---

## Det 6-Fasede Workflow

### Fase 0 – Læs Ejerbeslutninger & Deltas (Før kildekode åbnes)
1. **`docs/*/owner_decisions.md`:** Slå alle op. Alt der er afvist eller fravalgt her, må ALDRIG genforeslås uden eksplicit henvisning til ændrede forudsætninger.
2. **`docs/*/handoffs/*-handoff.md`:** Hvad er allerede specificeret.
3. **Nyeste rapport i `docs/product-review/`:** Hvis en tidligere rapport findes, er denne kørsel et **DELTA**. Start rapporten med at afgøre status på samtlige tidligere fund: `LUKKET` / `ÅBEN` / `REGRESSION` / `BORTFALDET` med `fil:linje` evidens.

### Fase 1 – Kortlæg Implementationen (`domain/` FØRST)
Undersøg altid kodebasen i denne rækkefølge før anbefalinger formuleres:
- **`app/src/main/java/com/example/mymenuapp/domain/` (25+ filer):** Læs beregnere og motorer (`ProgressionEngine`, `ReadinessAdvisor`, `RotationCalculator`, `domain/volume/*`, `StrengthTrend`). Størstedelen af hvad man fristes til at kalde "manglende intelligens", er allerede bygget her.
- **`data/local/` & `data/repository/`:** Entiteter afgør tilgængelige felter; repositories rummer forretningslogik.
- **`ui/screens/`:** Hvad der rent faktisk vises for brugeren.
- **`domain/ai/` & `AiReportEngine`:** Verificér imports og snitflader.

### Fase 2 – Automatisk Backup-Analyse (Datatilgængelighed)
En anbefaling, der beror på et datafelt (RPE, BW, noter), kræver bevis for at feltet udfyldes i praksis.
1. Kør det automatiske analysescript:
   ```bash
   py .agents/skills/training-product-review/scripts/analyze_backup.py
   ```
2. Scriptet beregner automatisk udfyldningsgrader (all-time vs. seneste 8 uger) for RPE, kropsvægt, noter og wellness.
3. **Tærskelregel:** Et felt under ~50% udfyldt kan ikke bære nye forretningskrav. Hvis feltet mangler eller er under 50%, skal anbefalingen enten droppes eller formuleres som en vane-etablering, og markeres `[UVERIFICERET]`.
4. Indsæt den genererede tabel direkte i rapportens Sektion 2.

### Fase 3 – Decision Mapping (6 Tidshorisonter)
Slå op i [`references/decision-matrix.md`](references/decision-matrix.md).
1. Evaluer appens evne til at støtte løfteren på de 6 tidshorisonter: **Nu**, **I dag**, **Denne uge**, **4–8 uger**, **Flere måneder**, **Langsigtet**.
2. Vurder standardkatalogets 14 beslutninger efter de 4 spørgsmål:
   - Hvad kræver den?
   - Har appen det?
   - Kommer det frem i tide?
   - Skal løfteren forlade appen / lave hovedregning?
3. Klassificér hver beslutning: `STØTTET`, `DELVIST`, `UNÅELIG` eller `USTØTTET`.
4. Optællingen afgør dommen i Sektion 1 (A/B/C/D).

### Fase 4 – Teoretisk Analyse (Linser)
Slå op i [`references/lens-frameworks.md`](references/lens-frameworks.md).
- Brug de 8 linser til at forklare systemiske svagheder: Systems thinking, JTBD, SFRA, Progressive Overload, Feedback Loops, OODA, Goodhart's Law, Cognitive Load.
- **Strikt regel:** Højst 1 linse pr. fund, kun placeret i Sektion 3 under *"Hvorfor det betyder noget"*. Ingen separate teoriafsnit.

### Fase 5 – Formuler Fund & Tildel Actionable Handoffs
Følg skabelonen i [`references/report-template.md`](references/report-template.md).
- **Maksimalt 8 fund i Sektion 3.** Prioritér benhårdt.
- Hvert fund skal have en direkte reference til en berørt beslutning fra Fase 3.
- Hvert fund skal tildeles en specifik handoff-agent:
  - `domain-builder`: Logik, Room, Flow, beregnere eller datamodeller uden UI.
  - `ui-builder`: Jetpack Compose UI, skærme, dialoger eller lister.

---

## Evidensregler

1. **Rækkeviddebevis (Både skrivere og læsere):**
   - Påstår du at en funktion eller tilstand **virker**, skal evidensen navngive hvem der *sætter* betingelsen, ikke kun hvor den læses. (Se PR-12 vs SWP-01 fejlen i historikken).
   - Påstår du at noget er **unåeligt (`UNÅELIG`)** eller dødt, skal du citere den faktiske søgning (f.eks. grep der viser 0 skrivere/kaldere).
2. **Forbud mod ubegrundede "mangler"-påstande:**
   - Skriv altid hvilke søgninger du foretog i `domain/` og `ui/`, før du påstår at en feature mangler.
3. **Persistente ID'er:**
   - Fund bruger stabile ID'er (`PR-01`, `PR-02` osv.). Et ID genbruges i delta-rapporter, også når det er lukket.

---

## Outputformat

Følg altid den faste struktur i [`references/report-template.md`](references/report-template.md) med præcis 6 sektioner:
1. **Dom** (Karakter A/B/C/D, 3 sætningers begrundelse baseret på Fase 3 optælling, afgrænsning af undersøgelsen).
2. **Kerne-loop & Beslutningstabel** (Loop med brudte led, Fase 2 backup-tabel, Fase 3 decision mapping tabel).
3. **Fund** (Tabel med max 8 fund, berørt beslutning, linse, forslag, handoff-agent og prioritet).
4. **Findes allerede, når aldrig frem** (Logik i `domain/` uden vej til UI med rækkeviddebevis).
5. **Do Not Build** (Features afvist af ejeren eller frarådet af hensyn til kognitiv belastning/Goodhart).
6. **Spørgsmål til ejeren** (Konkrete, uafklarede valg — gæt aldrig).

Afslut altid med: `Gemt i: docs/product-review/<ÅÅÅÅ-MM-DD>-product-review.md`.
