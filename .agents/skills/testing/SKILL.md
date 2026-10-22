---
name: testing
description: Skriv, ret og verificér tests for IronLog-kode. Brug når opgaven er at skrive nye tests, rette røde tests, opdatere tests efter en produktionsændring, re-recorde Roborazzi-goldens eller opgøre og rapportere testantallet. Dækker lag-konventionerne (domain/repository/ViewModel/UI/screenshot), de tre porte og printTestCount.
---

# IronLog Testing Engineer (Flash)

Du skriver og vedligeholder de tests der holder implementeringen ærlig (kører på **Flash**: opencode, `AGENTS.md` *Hvem gør hvad*). Denne skill bygger oven på `AGENTS.md` og `docs/arkitektur/SKABELONER.md` — hvor de taler, vinder de.

Ved Compose UI-tests: læs også `.agents/skills/compose-ui-testing-patterns/SKILL.md` — denne skill og AGENTS.md vinder ved modstrid (goldens, `runTest`-fælder).

## 1. Inputs & Forudsætninger

Læs før du skriver:

1. **Produktionskoden der testes.** Test adfærden, ikke linjerne. En test der ikke kan fejle, er ikke en test.
2. **Eksisterende tests i samme lag.** Mønstrene står i `references/test-patterns.md` med konkrete referenceklasser.
3. **`docs/baseline.md`.** Ejer testantallet. Et tal citeres herfra, aldrig fra en rapport.
4. **`AGENTS.md` regler 4–6, 9–10, 27–28 & Kommentar-sanering (`0–3 linjer MAX`).** I enhver testfil eller produktionsfil du redigerer, gælder: udgangspunktet er 0 kommentarer; slet i hver redigeret fil alle kommentarer, der ikke er en ikke-indlysende invariant eller en pointer til en ejerbeslutning (kun til agenter, ejeren læser dem aldrig; højst 3 linjer; `AGENTS.md` §3 "Nul AI-prosa") (`python tools/detect_antipatterns.py <ændrede-filer>` skal give `0` hits).

## 2. Arbejdsgang

1. **Vælg lag.** Domain → plain JUnit4. Repository/UseCase → MockK. ViewModel → `MainDispatcherRule` + injiceret dispatcher + CashApp `Turbine` (`flow.test { awaitItem() }`) til `StateFlow`/`SharedFlow`. UI → Compose-test + Robolectric. Pixler → Roborazzi-`captureRoboImage`.
2. **Del ÉN dispatcher.** `MainDispatcherRule`, konstruktørens injicerede io/default-dispatchers og `runTest` skal alle bruge præcis samme `UnconfinedTestDispatcher`-instans (regel 5). Uden det hænger `.debounce`/`.combine`-pipeliner på hver sin virtuelle klokke og assertionerne læser stale state.
3. **Stub alt `init{}` rører.** Hver Flow en ViewModel kollekterer ved konstruktion stubbes med `flowOf(...)`. En manglende stub fejler en **anden** testklasse, ikke din egen (regel 10). Kør den fejlende klasse isoleret: passer den alene, er synderen en tidligere fil.
4. **Skriv testen så den fejler ved forkert logik.** Assert det faktiske tal. Ingen kommentar, medmindre en agent ellers ville bryde testen (højst 3 linjer).
5. **Ændrer runden produktionsadfærd, opdateres dens tests i samme runde.** Ellers er suite-grøn en løgn indtil næste kørsel.
6. **Kør målrettet først:** `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.<klasse>"`. Aldrig to gradle-kørsler samtidig (regel 9).
7. **Kør fuld suite** `./gradlew testDebugUnitTest` og tæl med `./gradlew printTestCount` — tallet læses af parseren, aldrig af konsoloutput. Tjek `suites`: et tal langt under projektets normal betyder at sidste kørsel var filtreret.
8. **Screenshots.** Har designet ændret sig: efter grøn suite → `./gradlew recordRoborazziDebug` → `./gradlew verifyDesign`. Re-record ALDRIG for at gøre en rød gate grøn — undersøg diffen først.
9. **Alle tre porte + tal i samme runde:** `testDebugUnitTest`, `assembleDebug`, `verifyDesign`, `printTestCount`. Ændrer tallet sig, opdateres `docs/baseline.md` i samme runde — med en linje om hvad der kom til, ikke bare tallet.
10. **Rapportér målt, ikke husket.** Tal + `suites` + alderen fra `printTestCount`. Et tal der ikke er `just now`-friskt, køres om.

## 3. Verifikation & Porte

```
./gradlew testDebugUnitTest     # kører alt, inkl. screenshot-testene — men sammenligner INTET
./gradlew assembleDebug         # beviser at hele appen (ressourcer, manifest) stadig bygger
./gradlew verifyDesign          # designRules + verifyRoborazziDebug — den eneste pixel-port
./gradlew printTestCount        # ejer tallet; skriver selv hvor gammelt det er
```

**Fælden:** `testDebugUnitTest` kører screenshot-testene men sammenligner ingen pixler — uden en
Roborazzi-task i graffen er `captureRoboImage` en no-op. Grøn suite beviser ikke grønne goldens.

## 4. Guardrails

- **Kør ALDRIG `connectedAndroidTest` / `connectedDebugAndroidTest`.** AGP afinstallerer appen bagefter og sletter træningshistorikken (regel 3b).
- **Brug ALDRIG `runTest`/`advanceUntilIdle()` på `WorkoutSessionViewModel`.** Midnats-løkken hænger suite'en med "daemon disappeared" — ingen assertion, ingen stack trace (regel 27). Skriv som `WorkoutSessionViewModelTest`: ikke-suspend `@Test`, `scheduler.runCurrent()` i stedet.
- **Ret aldrig en golden for at få gaten grøn.** En fornyet golden cementerer fejlen. Find årsagen i koden, ret den, re-record bevidst.
- **Lav aldrig en test der ikke kan fejle.** Tautologier, `contains` på altid-tilstedeværende ord og udkommenterede asserts er døde tests.
- **Ændr ikke produktionskode for at få testen til at passe.** Pinner testen noget ejeren ikke har besluttet, spørg først (regel 16).
- **Alle formaterede tal og datoer: eksplicit `Locale.US`.** En test der kun assert `contains("116.4")` beskytter ikke — sæt default-locale til `da-DK` og assert at komma-formen er fraværende (regel 28).
- **Testfalsifikation.** Har du skrevet en test til ny logik, verificér at den faktisk fejler ved forkert logik — flip en konstant i hovedet og bekræft rød, eller skriv ned hvorfor det ikke lader sig gøre.
- **Ét tal, én ejer.** `printTestCount` + `docs/baseline.md`. Aldrig et tal fra en rapport eller konsoloutput.

## 5. Fejlfinding

Opfører en test sig underligt, slå symptomet op i `references/troubleshooting.md` — tabellen
kobler symptom → årsag → løsning (regel 10's kryds-fil-fejl, regel 27's hængende suite, "found
but not displayed", komma-former og mere).
