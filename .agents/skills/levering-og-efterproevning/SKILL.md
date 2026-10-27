---
name: levering-og-efterproevning
description: Orkestatorens afslutning af en runde i IronLog — fuld port én gang, målt testtal, kontrafaktisk kontrol, hovedbøger og baseline i samme commit, faktapåstande slået op i docs/. Brug HVER gang en opgave eller runde meldes færdig til ejeren.
---

# Levering og efterprøvning (IronLog, Orkestratoren)

En runde er færdig, når en læser uden samtalen kan se, hvad der blev valgt og fravalgt, hvilken kommando beviser det, og at hovedbøgerne passer. Porte, goldens, kommentarloft og commit-regler: `AGENTS.md` §3 (gentages ikke).

## 1. Bevis

- **Kaldsvej:** en påstand om at noget virker navngiver, hvem der *sætter* tilstanden, og hvem der *læser* den (`fil:linje`). En påstand om død kode citerer `grep`-søgningen.
- **Kontrafaktisk:** hver regel, runden rettede, har en mutation, der gav rødt (`laeg-agentarbejde-ind` §1.3). `HØJ` konfidens kræver den.
- **Fuld port** (én gang, efter sidste fletning): `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue`. Testtal = linjen `tests=… suites=…` + `results just now`. Fejl listes fra `TEST-*.xml`, ikke fra konsollen. `git status -- app/src/test/screenshots/` viser ændrede goldens.
- Kunne en port eller flade ikke køres: `[UMÅLT]` med grund.

## 2. Hovedbøger i samme commit

```bash
grep -rn "<ID eller klassenavn>" docs/          # alle flader, der omtaler det ændrede
```

| Ændret | Fil | Format |
|---|---|---|
| Trin/spor/QA-ID lukket | `docs/<område>/implementation_log.md` | `SKABELONER.md` §13 *Trin lukket* |
| Kandidatfund | samme | `SKABELONER.md` §13 *Kandidatfund* |
| Testtal eller Room-version | `docs/baseline.md` §1/§2 | nyeste række øverst, ældste over 5 fjernes |
| Ny/fjernet VM, DAO, repo, fil > 1.000 linjer | `PROJEKTKORT.md`, `DATAFLOW-OG-RISICI.md` | — |
| Token i `Theme.kt` | `DESIGN.md` (`./gradlew checkDesignSync`) | — |
| Skill eller `AGENTS.md` | `bash tools/sync-agent-rules.sh` + `--check` | — |
| Status | `docs/START-HER.md` §0 — **kun når ejeren kalder `/overlevering`** | — |

Derefter `bash tools/open-items.sh` (linjelofter) og commit efter `SKABELONER.md` §12.

## 3. Til ejeren

Status efter `SKABELONER.md` §10. Hver forklaring eller beslutning fra samtalen, der skal overleve sessionen, findes med `grep` i `docs/` før "alt er skrevet ned".

**Under mandat #28/#29/#71 slutter runden ikke med et spørgsmål til ejeren:** samme tur fortsætter til næste række. `START-HER.md` skrives **kun**, når ejeren kalder `/overlevering` — rundens kørende status står i `owner_decisions.md`, `baseline.md` og review-registret (ejer 2026-10-26). Et svar, der anbefaler overlevering eller spørger "skal jeg fortsætte?", er et brud (K1 2026-10-25: kæden stod stille, til ejeren spurgte). En `[AUTO-BESLUTTET — kræver ejer-review]`-post lukkes først ved ejerens telefon-test; indtil da står den med samme ordlyd i `baseline.md` §3 og `owner_decisions.md`.

## Rød port — triage-rækkefølge

1. **compile** (assembleDebug) — ret koden, kør ikke videre.
2. **unit-tests** — klassificér: testforventning (ret testen) eller adfærd (ret koden).
3. **goldens** — kun pixel-fejl; se golden-godkendelse.
4. **design-/agent-gates** (checkDesignSync, checkAgentRulesSync) — ret kilden, aldrig gaten.

Ret ét lag ad gangen. En rød port må ikke citeres som grøn, og et nyt fuldt kald før næste lag er spildt.
