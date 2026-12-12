---
name: golden-godkendelse
description: Håndtér røde Roborazzi-goldens efter en UI-runde — antal, årsag, baseline §3, AUTO-BESLUTTET-ordlyd, re-record og ejerens godkendelse. Brug når verifyRoborazziDebug fejler, når en runde ændrer pixels, eller når ejeren skal se og godkende nye goldens.
---

# Golden-godkendelse (IronLog, Koordinator)

Goldens (`app/src/test/screenshots/`, aktuelt antal i `docs/baseline.md` §3) er en port, ikke filer man blindt overskriver (`AGENTS.md` §4). En ændret golden tæller aldrig som grøn, og optagelse kræver en registreret beslutning. Under det stående mandat (`#28/#29/#71`, gælder fortsat på `main` jf. `#134`) er `[AUTO-BESLUTTET — kræver ejer-review]` tilstrækkelig til at optage og fortsætte til telefon-godkendelse.

## Gør dette

1. **Mål:** kør den fulde port eller `.\gradlew.bat verifyRoborazziDebug` uden `--tests`-filter; notér **antal røde**, om PNG-antallet har ændret sig (uventet fald = omdøbt/tabt test), og hvilke klasser der fejler.
2. **Adskil** pixel-fejl fra unit-testfejl; kun pixel-fejl hører her.
3. **Afgør årsagen:** svarer pixel-ændringen til en beslutning i `docs/redesign/owner_decisions.md` / briefen, eller er den en utilsigtet regression? Regressioner rettes i koden — aldrig ved at re-recorde goldenen. Rettes en delt skærm-composable (fx `ProgressContent`), grep `app/src/test` efter *alle* `*ScreenshotTest` der rendrer den (fx `ShellInsetScreenshotTest`), før den fulde port køres.
4. **Udtræk eksakt klasse → PNG fra XML først:** læs de røde PNG-stier fra `app/build/test-results/testDebugUnitTest/TEST-*.xml` **før** næste verify overskriver dem (gæt ikke PNG-navne fra testkilden).
5. **Registrér i `docs/baseline.md` §3:** dato, antal røde, kommando, årsag og betingelse (`[AUTO-BESLUTTET — kræver ejer-review]` → ejerens telefon-godkendelse).
6. **Optag & verificér i to separate kald:** kør først `.\gradlew.bat recordRoborazziDebug` (hele sættet — gæt aldrig `.screenshots.`-pakken ved `--tests`, da screenshot-tests bor i 4 pakker: `.screenshots.`, `.screenshots.coverage.`, `.nav.` og `.ui.screens.*`; brug ved målrettet optagelse eksakt FQN fra `TEST-*.xml`), derefter i et **separat** kald `.\gradlew.bat assembleDebug verifyDesign printTestCount` (`verifyDesign` indeholder `verifyRoborazziDebug`; record og verify må aldrig ligge i samme Gradle-kald). Inspicér nye/ændrede PNG'er visuelt før commit.
7. **Skriv manifest:** `docs/redesign/golden-manifest-<dato>-<runde>.json` med klasse, PNG, ændringstype, gren og commit.

## Må ikke

- Skrive et nyt testtal eller en §3-række uden at have kørt kommandoen på samme commit.
- Re-recorde en golden der viser en fejl, "fordi porten så bliver grøn".
- Optage goldens uden visuelt at have tjekket de ændrede PNG'er.

## Svar

Én tabel `Klasse | antal | årsag | handling (ret kode / optag / afvent ejer)`, plus den målte §3-række.
