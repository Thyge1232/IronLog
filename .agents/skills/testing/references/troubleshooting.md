# Fejlfinding — tests der opfører sig underligt

Symptom → årsag → løsning (alle baseret på målte hændelser i IronLog).

| Symptom | Årsag | Løsning |
| --- | --- | --- |
| Test fejler i fuld suite, passer isoleret | `UncaughtExceptionsBeforeTest`: en tidligere fils ViewModel havde en ustubbet Flow i `init{}` | Kør den fejlende klasse alene; find VM hvis `init{}` samler ustubbet Flow |
| Suite hænger; "daemon disappeared"; ingen stack trace | `runTest`/`advanceUntilIdle` ramte `WorkoutSessionViewModel`'s midnats-loop eller uendelig timer under stillestående `FakeTimeSource` | Ikke-suspend `@Test` + `scheduler.runCurrent()`; sæt bundværdi i timer-delay |
| `verifyDesign` rød, `testDebugUnitTest` grøn | `captureRoboImage` sammenligner kun under Roborazzi-task | Inspicér pixel-diff: fejl → ret kode; tilsigtet → `golden-godkendelse` |
| "Found but not displayed" i Compose-test | Node er uden for `LazyColumn`-viewport eller i `ModalBottomSheet` | `performScrollTo()` eller `assertExists()` i stedet for `assertIsDisplayed()` |
| Tal med komma i UI ("116,4") | Formatering uden eksplicit `Locale.US` | Sæt default-locale `da-DK` i `try/finally` og assert ingen komma-form |
| `advanceUntilIdle()` rykker ikke pipelinen / stale `StateFlow` | Forskellige `TestDispatcher`-instanser | Del præcis én `UnconfinedTestDispatcher` i `MainDispatcherRule`, VM og `runTest` |
| Test grøn uanset logik | Tautologi (assert på fixturen eller altid-tilstedeværende tekst) | Assert eksakt beregnet værdi; flip én betingelse og bekræft rød |
| *(Koordinator)* Gradle: "already registered" / "could not delete" | To samtidige `./gradlew`-processer | `.\gradlew.bat --stop`; kør én ad gangen |
| *(Koordinator)* `printTestCount`: lavt `suites`-tal | Sidste kørsel var `--tests`-filtreret | Kør fuld `testDebugUnitTest printTestCount` uden filter |
| *(Koordinator)* `recordRoborazziDebug` fejler | Unit-/contract-tests er røde | Ret røde unit-tests først, derefter record |
