---
name: golden-godkendelse
description: Håndtér røde Roborazzi-goldens efter en UI-runde — antal, årsag, baseline §3, AUTO-BESLUTTET-ordlyd, re-record og ejerens godkendelse. Brug når verifyRoborazziDebug fejler, når en runde ændrer pixels, eller når ejeren skal se og godkende nye tavler.
---

# Golden-godkendelse

Goldens er en port, ikke en fil man opdaterer (`AGENTS.md` §4). Et rødt golden tæller aldrig som grønt, og optagelse kræver en registreret beslutning. I designrunden er `[AUTO-BESLUTTET — kræver ejer-review]` nok (#28/#29/#71).

## Gør dette

1. **Mål:** kør den fulde port eller `./gradlew verifyRoborazziDebug` uden `--tests`-loop; notér **antal røde**, navnesættet (161 → 160 ved omdøbt test er et fund) og hvilke klasser.
2. **Adskil** røde goldens fra røde unit-tests; kun pixel-fejl hører her.
3. **Afgør årsagen:** svarer ændringen til en tavle/beslutning (`docs/redesign/owner_decisions.md`) eller er den en fejl? Fejl rettes i koden — ikke i goldenen.
4. **Registrér i `docs/baseline.md` §3:** dato, antal røde, kommando, årsag og betingelse for re-record. Under redesign er `AUTO-BESLUTTET — kræver ejer-review` tilladt (#28); ellers ikke.
5. **Optag** med `./gradlew recordRoborazziDebug` (hele sættet, ikke `--tests` pr. klasse); kør derefter `./gradlew assembleDebug verifyDesign printTestCount` i et **separat** kald — record og verify må ikke være samme build, ellers bliver porten tautologisk. `verifyDesign` indeholder `verifyRoborazziDebug` og blev ikke nået i den røde port, så den hører med her (målt 2026-10-28: ellers et fjerde Gradle-kald). Record kan crashe efter PNG-skrivning; kør verify igen.
6. **Manifest og godkendelse:** skriv `docs/redesign/golden-manifest-<dato>-<runde>.json` (suffiks, så to runder samme dag ikke overskriver hinanden) med klasse, PNG, ændringstype, gren/bølge og commit. Klasse → PNG tages fra den røde ports `app/build/test-results/testDebugUnitTest/TEST-*.xml` (Roborazzi-fejlbeskeden har PNG-stien), **før** verify overskriver dem — gætteri ud fra testkilden ramte forkert på 8 af 167 (2026-10-28). Under #71 auto-godkendes batchen som `[AUTO-BESLUTTET — kræver ejer-review]`; ejeren ser manifestet ved telefon-testen. Et ja/nej pr. fil er ikke påkrævet i designrunden.

## Må ikke

- Skrive et nyt testtal eller en §3-række uden at have kørt kommandoen i samme build.
- Re-recorde en golden, der viser en fejl, "fordi porten så bliver grøn".
- Optage goldens uden at have læst dem selv først.

## Svar

Én tabel `Klasse | antal | årsag | handling (ret kode / optag / afvent ejer)`, plus den målte §3-række.
