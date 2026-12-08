---
name: levering-og-efterproevning
description: Koordinatorens afslutning af en runde i IronLog — fuld port én gang, målt testtal, kontrafaktisk kontrol, hovedbøger og baseline i samme commit, faktapåstande slået op i docs/. Brug HVER gang en opgave eller runde meldes færdig til ejeren.
---

# Levering og efterprøvning (IronLog, Koordinator)

En runde er færdig, når en læser uden samtalen kan se, hvad der blev valgt og fravalgt, hvilken kommando der beviser det, og at hovedbøgerne stemmer. Grundregler og commit-krav står i `AGENTS.md` §4; kommentarstandard i `SKABELONER.md` §6.

## 1. Bevis

- **Kaldsvej:** en påstand om at noget virker navngiver, hvem der *sætter* tilstanden, og hvem der *læser* den (`fil:linje`). Før sletning citeres `grep`-søgningen.
- **Kontrafaktisk:** nye/rettede domæne- og ViewModel-regler er verificeret med test/mutation (`laeg-agentarbejde-ind` §2 pkt. 6).
- **Fuld port** (én gang efter sidste fletning): `.\gradlew.bat testDebugUnitTest assembleDebug verifyDesign printTestCount --continue`. Testtal = `tests=… suites=…` fra `printTestCount`. Fejl slås op i `app/build/test-results/testDebugUnitTest/TEST-*.xml`. `git status -- app/src/test/screenshots/` viser ændrede goldens.
- Kunne en port eller flade ikke køres: skriv `[UMÅLT]` med grund.

## 2. Hovedbøger i samme commit

Tjek med `grep -rn "<ID eller klassenavn>" docs/` hvilke dokumenter der omtaler det ændrede:

| Ændret | Fil | Format |
|---|---|---|
| Trin/spor/QA-ID lukket eller kandidatfund | `docs/redesign/implementation_log.md` | `SKABELONER.md` §13 |
| Ny regel eller RD-R2-undtagelse | `docs/redesign/owner_decisions.md` | ny række med ID + status |
| Testtal eller Room-skema | `docs/baseline.md` §1–§3 | nyeste række øverst (maks. 5 rækker, ≤ 50 linjer) |
| Ny/fjernet VM, DAO, repo, service eller fil > 1.000 l. | `docs/arkitektur/PROJEKTKORT.md`, `DATAFLOW-OG-RISICI.md` | — |
| Token i `Theme.kt` | `DESIGN.md` (`.\gradlew.bat checkDesignSync`) | — |
| Skill eller `AGENTS.md` | `"C:\Program Files\Git\bin\bash.exe" tools/sync-agent-rules.sh` + `--check` | — |
| Status ved sessionsskifte | `docs/START-HER.md` — **kun ved `/overlevering` eller eksplicit opdatering** | — |

Kør `"C:\Program Files\Git\bin\bash.exe" tools/open-items.sh` (linjelofter) og commit med eksplicitte filstier (`SKABELONER.md` §12).

## 3. Til ejeren

Aflevér kort efter `SKABELONER.md` §10 og slut med `Skills: <valgt> · fravalgt: <navn (grund)>`.
- Under mandat `#28/#29/#71` fortsættes runden autonomt til grøn port uden unødige stop-spørgsmål; `[AUTO-BESLUTTET — kræver ejer-review]`-poster logges i `owner_decisions.md` og `baseline.md` §3 og godkendes ved ejerens telefon-test.
- Push kun til `origin/main` når ejeren beder om det.

## Rød port — triage-rækkefølge

1. **Compile** (`compileDebugUnitTestKotlin` / `assembleDebug`) — ret koden, kør ikke videre.
2. **Unit-tests** — klassificér: testforventning (ret testen) eller adfærd (ret koden).
3. **Goldens** — kun pixel-fejl; se `golden-godkendelse`.
4. **Design-/agent-gates** (`designRules`, `checkDesignSync`, `checkAgentRulesSync`) — ret kilden, aldrig gaten.
