# Fejlfinding — tests der opfører sig underligt

Symptom → årsag → løsning. Hver række svarer til en målt hændelse i denne kodebase.

| Symptom | Årsag | Løsning |
| --- | --- | --- |
| Test fejler i fuld suite, passer isoleret | `UncaughtExceptionsBeforeTest`: en tidligere fils ViewModel havde en ustubbet Flow i `init{}` (regel 10) | Kør den fejlende klasse alene — passer den, er synderen en tidligere fil. Find VM'er hvis `init{}` rører Flows uden stubs |
| Suite hænger; "daemon disappeared"; ingen assertion, ingen stack trace | `runTest`/`advanceUntilIdle` ramte `WorkoutSessionViewModel`'s midnats-løkke (regel 27) | Omskriv til ikke-suspend `@Test` + `scheduler.runCurrent()` |
| `verifyDesign` rød, `testDebugUnitTest` grøn | Screenshot-testene sammenligner intet uden Roborazzi-task i graffen | Tilsigtet ændring: `recordRoborazziDebug` bevidst. Uventet: undersøg pixel-diffen og ret koden |
| "Found but not displayed" i Compose-test | Noden er komponeret men uden for viewporten (LazyColumn) eller i en skjult container (fx BottomSheet) | `performScrollTo()` eller `assertExists()` — ikke `assertIsDisplayed()` |
| Tal med komma i UI ("116,4") | Formatering uden eksplicit `Locale.US` (regel 28) | Sæt default-locale til `da-DK` i testen og assert komma-formen er fraværende |
| `advanceUntilIdle()` affyrer ikke pipelinen; stale `StateFlow.value` | Forskellige TestDispatcher-instanser på hver side af testen (regel 5) | Én delt `UnconfinedTestDispatcher` i `MainDispatcherRule`, konstruktør og `runTest` |
| Gradle: "already registered" / "could not delete" | To gradle-kørsler samtidig, kollision i Kotlin-cachen (regel 9) | `./gradlew --stop`, kør én ad gangen |
| `printTestCount`: lavt `suites`-tal, `just now` | Sidste kørsel var `--tests`-filtreret | Kør fuld suite før tallet citeres |
| `recordRoborazziDebug` fejler | Contract-tests er røde — record kører alle testene | Ret de røde tests først |
| Test grøn uanset logik | Tautologi: assertion på fixturen selv, `contains` på altid-tilstedeværende tekst | Assert det faktiske tal; flip en konstant i hovedet og bekræft rød |
| Compose-test: interaktion virker ikke (fx stepper) | Instant `input tap` presses ikke af Compose-steppers; skriv når den er gemt | Holdte tryk (`input swipe X Y X Y 120`) og genlæs værdien fra frisk tilstand (regel 21) |
