---
name: levering-og-efterproevning
description: Kravene til hvordan en opgave i IronLog afleveres og efterprøves før melding om færdig — leveringskontraktens 4+1 felter, kontrafaktisk måling, de 3 porte + printTestCount, flade-grep i docs/ og opdatering af hovedbøger i samme commit. Brug HVER gang en opgave eller runde afsluttes.
---

# Levering og efterprøvning (IronLog)

En leverance er først færdig, når en læser uden samtalens kontekst kan efterprøve, hvad der blev valgt og fravalgt, hvilken kommando der beviser virkningen (inkl. kontrafaktisk kontrol), og at alle berørte hovedbøger er opdateret i samme commit.

## Gør dette — tjeklisten før du melder færdig

1. **Efterprøv hver påstand i koden og med kaldsvej:**
   - Påstår du at noget virker, navngiv både hvem der **sætter** tilstanden/flaget, og hvem der **læser** den (`fil:linje` hele vejen fra skærmen ned til DAO/domæne).
   - Påstår du at noget er dødt/slettet, citér den eksakte `grep -rn`-søgning og dens hits.

2. **Kør kommentar-sanering og verifikationsporte (gæt aldrig på grøn):**
   - **Kommentar-gate på alle ændrede `.kt`-filer (`0–3 linjer MAX`):**
     ```bash
     python tools/detect_antipatterns.py <ændrede-filer>
     ```
     I de rørte filer udgangspunktet er 0 kommentarer; slet i hver redigeret fil alle kommentarer, der ikke er en ikke-indlysende invariant eller en pointer til en ejerbeslutning (kun til agenter, ejeren læser dem aldrig; højst 3 linjer; `AGENTS.md` §3 "Nul AI-prosa"); `PROSE_COMMENT_BLOCK` skal give 0 hits før commit.
   - **Fast Loop (subagent i worktree / del-leverance — ~5–12 sek.):**
     - Kør målrettet test: `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.<TestKlasse>"`
     - Ved UI-ændring på én skærm: `./gradlew designRules` + evt. `./gradlew verifyRoborazziDebug --tests "<BerørtScreenshotTest>"`
   - **Fuld Port (kun én gang ved samlet levering på `main` — i ét samlet Gradle-kald):**
     ```bash
     ./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
     ```
   - Tjek altid `git status -- app/src/test/screenshots/`. En ændret Roborazzi-golden tæller **aldrig** med i et spors grønne og kræver selvstændig ejerbeslutning.
   - Kunne en port eller enhedsflade ikke køres, mærkes den eksplicit `[UMÅLT]` med årsag.

3. **Find og opdatér alle flader i `docs/`, der omtaler det ændrede (samme commit):**
   ```bash
   grep -rn "<ændret klassenavn, QA-ID eller funktion>" docs/
   ```
   - **Lukket post / QA-ID / spørgsmål:** flip statuslinjen til `[LUKKET <dato> — <hvorfor>]` i `owner_decisions.md`, `implementation_log.md` eller `qa-report.md` (efter `docs/arkitektur/SKABELONER.md` §4, maks. 8 linjer pr. post).
   - **Ændret testtal eller Room-skema:** opdatér `docs/baseline.md` i samme commit.
   - **Ny/fjernet VM, DAO, repository, DI-binding eller fil >1.000 linjer:** opdatér `docs/arkitektur/PROJEKTKORT.md` og `DATAFLOW-OG-RISICI.md` i samme commit.
   - **Ændret token i `Theme.kt`:** opdatér `DESIGN.md` (`./gradlew checkDesignSync`).
   - **Ændret regel i `AGENTS.md` eller `.agents/skills/`:** kør `bash tools/sync-agent-rules.sh` (`./gradlew checkAgentRulesSync`).

4. **Commit kun egne stier og kontrollér diffen (regel 18, 25):**
   ```bash
   git add <eksplicitte filstier>
   git diff --cached --name-status
   git commit -m "<kort, præcis besked med målt resultat>"
   git show --stat HEAD
   ```

5. **Aflevér efter Leveringskontrakten (`docs/arkitektur/SKABELONER.md` §2 — maks. 30 linjer, nul AI-prosa):**
   1. **`Løsning`:** hvad der blev valgt (`fil:linje`), **hvad der blev fravalgt** med årsag, og antal sanerede kommentarblokke.
   2. **`Konfidens` (`HØJ` / `MIDDEL` / `LAV`):** `HØJ` kræver **både** den genkørbare kommando **og** en kontrafaktisk linje (*hvad ville kommandoen svare, hvis ændringen var forkert?*).
   3. **`Usikkerheder`:** hvad der ikke kunne måles (`[UMÅLT]`), og hvorfor.
   4. **`Mandat`:** valgt/fravalgt skill + evt. afvigelser fra opgaven.
   5. **`Nye fælder og opdagelser`:** skrives direkte som 1-linjes kandidatfund i `docs/<område>/implementation_log.md`.

## Må ikke

- Skrive AI-prosa, indledende høflighed eller kodekommentarer `> 3 linjer`.
- Melde `Konfidens: HØJ` uden kontrafaktisk linje eller på en test, der ikke fejler når produktionsændringen vendes om.
- Kalde UI-arbejde færdigt på `testDebugUnitTest` alene (den sammenligner 0 pixler).
- Overskrive Roborazzi-goldens (`recordRoborazziDebug`) uden eksplicit ordre fra brugeren.
- Committe med `git add -u` eller `git add -A`.
