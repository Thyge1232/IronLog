---
name: golden-godkendelse
description: Håndtér røde Roborazzi-goldens efter en UI-runde — antal, årsag, baseline §3, AUTO-BESLUTTET-ordlyd, re-record og ejerens godkendelse. Brug når verifyRoborazziDebug fejler, når en runde ændrer pixels, eller når ejeren skal se og godkende nye tavler.
---

# Golden-godkendelse

Goldens er en port, ikke en fil man opdaterer (`AGENTS.md` §3). Et rødt golden tæller aldrig som grønt, og optagelse kræver ejerens ord.

## Gør dette

1. **Mål:** kør `./gradlew verifyRoborazziDebug --tests "<klasse>"` eller læs den fulde port; notér **antal røde** og hvilke klasser.
2. **Adskil** røde goldens fra røde unit-tests; kun pixel-fejl hører her.
3. **Afgør årsagen:** svarer ændringen til en tavle/beslutning (`docs/redesign/owner_decisions.md`) eller er den en fejl? Fejl rettes i koden — ikke i goldenen.
4. **Registrér i `docs/baseline.md` §3:** dato, antal røde, kommando, årsag og betingelse for re-record. Under redesign er `AUTO-BESLUTTET — kræver ejer-review` tilladt (#28); ellers ikke.
5. **Optag** med `./gradlew recordRoborazziDebug --tests "<klasse>"`; kør derefter `verifyRoborazziDebug` og `printTestCount` (record kan crashe efter PNG-skrivning).
6. **Ejerens godkendelse:** læg de ændrede PNG'er i en mappe uden for repoet og bed om et ja/nej pr. fil; et ja lukker posten i `baseline.md` §3 og `owner_decisions.md`.

## Må ikke

- Skrive et nyt testtal eller en §3-række uden at have kørt kommandoen i samme build.
- Re-recorde en golden, der viser en fejl, "fordi porten så bliver grøn".
- Optage goldens uden at have læst dem selv først.

## Svar

Én tabel `Klasse | antal | årsag | handling (ret kode / optag / afvent ejer)`, plus den målte §3-række.
