# HANDOFF — analytics · fjern Form Gap-grafen (FGC-01)

Skrevet 2026-08-14. Egen fil, ikke en ny version af `analytics-handoff.md`, som dækker en hel
skærmrunde og stadig er i brug.

Worktree `agents/formgap-card`, cuttet fra `ux/fase-1` @ `d4534dd`.

---

## Baggrund — ejerens beslutning og hvorfor

Ejeren fjerner Form Gap-**grafen**. Ikke beregningen.

**Ejerens ord:** *"Jeg har aldrig set kurven over 3 %… den rammer 2,8 en gang imellem, når der
kommer noget støj ind… jeg synes ikke jeg bruger den til så meget."*

Auditen bag beslutningen står i `docs/product-review/2026-08-14-form-gap-audit.md` (i worktreet
`agents/readiness-corroboration`, ikke i dette træ). Det korte af det:

- Gappet er clamped ved nul (`FormGapCalculator.kt:149`), så en løfter i fremgang ser en flad
  nullinje. Kortet bruger mest plads på at vise fravær af et problem.
- Signalets opløsning er én rep ≈ 3 % af e1RM, og tærsklen er også 3 %. Det akutte vindue er ~3
  sessioner, så én rep mindre i én session flytter kurven ~1 %. **De 2,8 %, ejeren ser, er
  opløsning, ikke fatigue.**

**Tallet bliver, og det er ikke en detalje.** `fatiguePercent` driver `fatigueContradicted` i
`ReadinessAdvisor.kt:72`, som styrer hvilken gren REGRESSING lander på. Uden det falder dommen
igennem til `else` og skifter fra *"Missing peaking, not fatigue — try a heavier single"* til
*"Deload recommended"*. Modsat råd. Form Gaps faktiske funktion i dag er at **forhindre et
forkert deload-råd** — den flade kurve er sikkerhedsnettet.

---

## Hvad der fjernes

| # | Hvad | Hvor |
| --- | --- | --- |
| 1 | `FatigueCard`-kaldet | `AnalyticsScreen.kt:468-472` |
| 2 | `FatigueCard`-composablen | `AnalyticsScreen.kt:1250`-ca. `:1460` |
| 3 | `fatigueModelProducer` | `AnalyticsViewModel.kt:291` (erklæring) og `:543-552` (`runTransaction`) |
| 4 | `formGapAllZero` | `AnalyticsViewModel.kt:141`, `:567`, `:578` |
| 5 | `hasFatigueData` | `AnalyticsViewModel.kt:126`, `:563`, `:576` |
| 6 | `formGapRpeCompliance` | `AnalyticsViewModel.kt:131`, `:564`, `:577` |

Punkt 4-6 bruges **udelukkende** inde i `FatigueCard` (`:1258`, `:1276`, `:1406`) — efterprøv det
selv med en søgning før du sletter, og skriv i loggen hvilken søgning du kørte.

## Hvad der IKKE må røres

**Dette er handoffens vigtigste afsnit.**

1. **`_kpiData.update`-blokken i BEGGE grene** af flowet (`AnalyticsViewModel.kt:555-561` og
   `:573`). Den sætter `fatiguePercent` og `formGapReliable`, og de går videre til
   `verdictFor`. Fjernes de, skifter Coach's Corners råd — se Baggrund. Flowet der beregner
   `plotData` skal altså blive; kun `runTransaction`-delen forsvinder.
2. **`FormGapCalculator.kt`** og `FormGapCalculatorTest.kt`. Urørt, begge.
3. **KPI-flisen i Coach's Corner.** Den viser stadig Form Gap-tallet, og det er med vilje: det er
   det eneste sted tallet kan efterprøves, og dommens sætning *"Form Gap only 1.2%"* refererer
   til noget synligt. **Rør ikke dommens ordlyd** — den er testhåndhævet på 35/115 tegn.
4. **`CoachCornerCard`.** Ændres ikke i denne runde.

## Ejerbeslutning der bliver overhalet

`docs/analytics/owner_decisions.md` **A10** besluttede 2026-08-12 at Form Gap-kortet *"folder
sammen ved flad nul, graf på tryk"* — og fravalgte udtrykkeligt *"skjule det helt"*.

Den beslutning bliver **SUPERSEDED** af denne runde. Sammenfoldningen var det rigtige svar på
spørgsmålet dengang; ejeren har nu besvaret et mere grundlæggende: om kortet skal findes.
**Skriv det eksplicit i `owner_decisions.md`** frem for at lade A10 stå og se opfyldt ud.

---

## Fælder

1. **Slet ikke hele fatigue-flowet.** Det ser ud som om det kun fodrer grafen. Det fodrer også
   dommen. Se punkt 1 ovenfor.
2. **Rør ikke telefonen.** Ingen adb, aldrig `connectedAndroidTest` — den afinstallerer appen og
   slettede ejerens fulde historik 2026-08-12 (CLAUDE.md regel 3b).
3. **Screenshot-goldens for analytics-skærmen ændrer sig**, fordi et kort forsvinder fra listen.
   Forny dem, og skriv i loggen hvilke der blev fornyet. Fejler en golden, er det forventet —
   men efterprøv at forskellen KUN er det manglende kort.
4. **`AnalyticsScreen.kt:1636`** har en kommentar der refererer til *"the same tick cadence as
   FatigueCard directly above"*. Den bliver forkert. Ret kommentaren, ikke koden.

---

## Acceptkriterier

| ID | Kriterium |
| --- | --- |
| AC1 | `FatigueCard` findes ikke længere, hverken som composable eller som kald |
| AC2 | `fatigueModelProducer`, `formGapAllZero`, `hasFatigueData` og `formGapRpeCompliance` er væk — efter en søgning der beviser de var uden andre brugere |
| AC3 | `_kpiData.update` med `fatiguePercent` og `formGapReliable` står uændret i **begge** grene. `FormGapCalculator` og dens test er urørte |
| AC4 | Coach's Corner uændret: KPI-flisen viser stadig Form Gap, dommens ordlyd er ikke rørt |
| AC5 | `./gradlew testDebugUnitTest` grøn. Tæl testene i `app/build/test-results/` og skriv tallet i `docs/baseline.md` — baseline er **708** på `ux/fase-1` |
| AC6 | `./gradlew assembleDebug` grøn |
| AC7 | A10 markeret SUPERSEDED i `docs/analytics/owner_decisions.md` med begrundelse |

## Log

Skriv valg og fravalg i `docs/analytics/owner_decisions.md` og
`docs/analytics/implementation_log.md` i dette træ.

**Commit ikke uden at blive bedt om det.**
