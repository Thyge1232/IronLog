---
name: verificer-paastand
description: Verificér en ekstern rapport, audit eller brief mod koden og owner_decisions.md, før den bruges som arbejdsgrundlag. Giver én dom pr. påstand (sandt nu / delvist sand / rettet i kode / falsk præmis / golden-artefakt / testdata / ejerkonflikt / [UMÅLT]) samt løsnings-dom med fil:linje eller måling.
---

# Verificér påstand (IronLog)

En ekstern analyse eller tidligere audit er en påstand, ikke evidens (`AGENTS.md` §4 *Præmisser*). Denne skill afgør både påstand og løsningsforslag, før nogen bygger på dem.

## Gør dette

1. **Lås målet:** verificér aktuel gren og commit (`git branch --show-current; git log --oneline -1`). Er rapporten ældre end HEAD, er "allerede rettet" et forventet udfald for dele af den.
2. **Del i hold:** del påstandene i uafhængige, parallelle læse-hold (hver med `FORBUDT: redigere, committe, ./gradlew, adb`).
3. **Tjek kode, tests og `docs/redesign/owner_decisions.md`:** tjek også frosne RD-R2-filer og eksisterende unit-/UI-/screenshot-kontrakter, så løsningsforslag ikke indfører deadlocks, regressioner eller ejerkonflikter.
4. **Klassificér hver påstand:** **sandt nu**, **delvist sand**, **rettet i kode** (med commit), **falsk præmis**, **golden-artefakt**, **testdata**, **ejerkonflikt #N** eller **`[UMÅLT]`** — samt **Løsnings-dom** (`OK` / `justeres` / `forkert/farlig`) når rapporten foreslår en rettelse.
5. **Mål i stedet for at gentage:** kontrast, afstand og størrelse måles med `ui-measure`; en golden alene er ikke interaktionsbevis.
6. **Løs modstrid:** giver to agenter modsat svar om samme linje, afgør den koordinerende session det selv ved at læse koden — flertal er ikke bevis.

## Må ikke

- Rette kode eller dokumenter undervejs; verificeringen er ren læsning.
- Gentage en rapports tal som "målte" uden egen verifikation.
- Bruge "sandsynligvis" som dom; hellere `[UMÅLT]` med begrundelse.

## Svar

Én registerrække pr. påstand: `ID | Fund-dom | Løsnings-dom | fil:linje eller måling | handling/bølge`; derefter højst 3 linjer om det, der ikke kunne afgøres eller har særlig risiko.
