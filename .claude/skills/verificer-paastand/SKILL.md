---
name: verificer-paastand
description: Verificér en ekstern rapport, audit eller brief mod koden, før den bruges som arbejdsgrundlag. Giver én dom pr. påstand (sandt nu / rettet i kode / falsk præmis / golden-artefakt / testdata / ejerkonflikt / [UMÅLT]) med fil:linje eller måling. Brug når ejeren lægger et review, en analyse eller et opgavesæt ind, eller når en påstand skal afgøres før planlægning.
---

# Verificér påstand

En ekstern analyse er en påstand, ikke evidens (`AGENTS.md` §4, regel 23). Denne skill afgør hver påstand, før nogen bygger på den.

## Gør dette

1. **Lås målet:** hvilken commit og hvilken gren påstanden skal måles mod. Står der en commit i dokumentet, så tjek om den er aktuel (`git log --oneline -1`); er den ældre, er "allerede rettet" det forventede svar for en del af punkterne.
2. **Del i hold:** så mange hold som påstandene kan deles i (fx revisions-tabel, problemregister, målbare påstande, golden-artefakter), hver med eget brief og `FORBUDT: redigere, committe`.
3. **Klassificér hver påstand** som én af: **sandt nu**, **rettet i kode** (med commit), **falsk præmis**, **golden-artefakt** (frame 0, fixture-tema, mock-state), **testdata** (modstridende mock), **ejerkonflikt #N**, **`[UMÅLT]`**.
4. **Mål i stedet for at gentage:** kontrast, afstand og størrelse måles med `ui-measure`; citér tallet, ikke dokumentets. En golden er ikke interaktionsbevis; reproducér i rigtig navigation, når påstanden handler om et tryk, en animation eller en tilstand.
5. **Løs modstrid:** giver to agenter modsat svar om samme linje, afgør Orkestratoren det selv ved at læse koden — flertal er ikke bevis.

## Må ikke

- Rette kode eller dokumenter undervejs; verificeringen er læsning.
- Gentage dokumentets tal som "målte" (i en målt revision 2026-10-25 afveg 4 af 5 kontrasttal fra de rigtige).
- Bruge "sandsynligvis" som dom; hellere `[UMÅLT]` med grunden.

## Svar

Én registerrække pr. påstand: `ID | dom | fil:linje eller måling | handling | fase`, klar til `docs/redesign/fundregister-*.md`; derefter højst 3 linjer om det, der ikke kunne afgøres. Ingen prosa.
