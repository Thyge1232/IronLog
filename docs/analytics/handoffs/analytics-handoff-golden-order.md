# HANDOFF — analytics · GO-01: to goldens skal holde uanset testrækkefølge

Skrevet 2026-08-17. Worktree `agents/golden-order`, cuttet fra `ux/fase-1` @ `aca5051`.
Baseline: **771** tests.

**Husreglerne gælder:** [`docs/handoff-husregler.md`](../../handoff-husregler.md). Læs dem først —
telefonforbuddet, byggeloopet, `printTestCount`, og reglen om at bevise før du sletter. De
gentages ikke her.

---

## Symptomet, målt

`./gradlew verifyRoborazziDebug --rerun-tasks` på `ux/fase-1` giver:

```
RelativeStrengthCardScreenshotTest > relative strength card light FAILED
RelativeStrengthCardScreenshotTest > relative strength card with a single session FAILED
771 tests completed, 2 failed
```

**`relative strength card dark` består** — samme klasse, samme data, samme model producer.

Diff-billedet (`app/build/outputs/roborazzi/relative-strength-card-light_compare.png`) viser hvad
der mangler: kortets **hele diagram**. Overskrift, undertekst, `1.99× bodyweight · 80.2 kg` og
legenden står korrekt; akserne, vægtprikkerne og e1RM-linjen tegnes slet ikke. Det er ikke en
farve- eller pixelafvigelse — det er et diagram der aldrig fik sin model.

**Kortet er uskadt.** Kører man klassen alene, består alle tre:

```
./gradlew testDebugUnitTest --tests "*RelativeStrengthCardScreenshotTest*" \
  -Proborazzi.test.verify=true --rerun-tasks
```

BUILD SUCCESSFUL. Det er hele diagnosen: **fejlen kommer fra en anden testklasse.**

## Hvorfor det haster mere end to røde billeder

`verifyDesign` kan ikke gøres til en obligatorisk port, så længe den er rød af sig selv. Og den
port er netop det, der skulle lukke hullet, tre runder i træk faldt i — MB-01's rækkehøjde,
SWP-01's swap-række og PR-04's placering endte alle som `[UMÅLT]`, fordi ingen kunne *se*
skærmen. En rød port lærer agenter at ignorere porten.

**Denne runde er forudsætningen for al senere visuel verifikation.** Det er hele dens værdi.

---

## AC1 — find den skyldige klasse

`CLAUDE.md` **regel 10** beskriver præcis dette mønster og dens diagnosemetode:

> En exception der undslipper `viewModelScope` rapporteres mod **den næste** coroutine-baserede
> test. Det er sket for rigtigt her: en manglende stub i `AiExportViewModelTest` fik
> `ExerciseLibraryViewModelTest` til at fejle, mens `AiExportViewModelTest` selv bestod.
> *"Diagnose it by running the failing test in isolation — if it passes alone, the culprit is an
> earlier file, not the reported one."*

Det er allerede gjort: klassen alene er grøn. **Nu skal den skyldige findes.**

Bisektér. Kør screenshot-klassen sammen med voksende delmængder af de klasser, der kører før den,
og indsnævr. `--tests` tager flere mønstre. **Skriv bisektionens trin i loggen** — hvilke
delmængder du kørte og hvad de gav. Det er evidensen; konklusionen alene er ikke.

Tre hypoteser, i rækkefølge efter hvor godt de passer på symptomet. **Efterprøv frem for at
vælge:**

1. **En lækket `Dispatchers.Main`.** Vicos `CartesianChartModelProducer` leverer sin model gennem
   coroutines, så en Main-dispatcher der er sat af en anden test og aldrig nulstillet, ville give
   præcis dette: rammen tegnes, modellen ankommer aldrig. **Bemærk dog:** kun én testfil kalder
   `Dispatchers.setMain`, og den kalder også `resetMain`. Efterprøv at nulstillingen faktisk står
   i `@After` og ikke i en gren der kan springes over.
2. **En undsluppen exception fra en tidligere klasse**, jf. regel 10. Den ville lande på den
   næste coroutine-baserede test — og en Compose-test med en model producer er netop det.
3. **Robolectrics looper-tilstand eller `GraphicsMode`** lækket fra en klasse med anden
   `@Config`. Det ville forklare hvorfor `dark` slipper: den er ikke nødvendigvis nabo til den
   samme forudgående klasse.

## AC2 — ret årsagen, ikke symptomet

**Forny ALDRIG en golden for at få en flaky test grøn.** Billedet uden diagram ville blive den
nye sandhed, og så beviser testen fremover, at kortet mangler sin graf. Goldens i
`app/src/test/screenshots/` skal stå **uændrede** når du er færdig — efterprøv det med
`git status` og skriv det i loggen.

Rettelsen hører hjemme dér hvor lækagen sker: i den skyldige klasse, eller i screenshot-klassens
egen isolering.

**`forkEvery = 1` i `testOptions` er ikke rettelsen.** Den ville skjule problemet ved at give hver
klasse sin egen JVM, gøre hele suiten markant langsommere, og lade den underliggende lækage stå og
ramme noget andet senere. Viser bisektionen at årsagen ikke kan rettes inden for denne rundes
rammer, så **skriv det som et fund og stop** — hellere det end en dyr afdækning.

## AC3 — bevis at det holder

Det er ikke nok at `verifyDesign` bliver grøn én gang. Fejlen er rækkefølgeafhængig, så beviset
skal være rækkefølge:

- `./gradlew verifyDesign` grøn efter en **fuld** kørsel (`cleanTestDebugUnitTest` først).
- Kørt **to gange i træk**, begge grønne.
- `designRules` var grøn i forvejen — den skal stadig være det.

Skriv i loggen hvilke kommandoer du kørte og deres resultat, ikke "verificeret".

## AC4 — skriv årsagen ned hvor den kan findes igen

Når du kender årsagen, hører den to steder:

1. **`docs/analytics/implementation_log.md`** — hele forløbet, inkl. bisektionen.
2. **En kommentar dér hvor lækagen var**, så den næste der rører den kode, kan se hvorfor
   nulstillingen eller isoleringen står der. En rettelse uden den kommentar bliver fjernet igen af
   nogen der tror, den er overflødig.

Er årsagen almen — noget der kan ramme enhver kommende test — så **foreslå en linje til
`CLAUDE.md` regel 10 og skriv den i loggen.** Ret ikke `CLAUDE.md` selv; det er ejerens fil.

## AC5 — den anden vej rundt, hvis bisektionen ikke bærer

Kan du ikke finde den skyldige klasse inden for rimelig tid, er der en mindre, ærlig løsning:
**gør screenshot-testen robust over for at modellen ikke er ankommet.** Vico leverer asynkront, og
testen fanger billedet umiddelbart efter `setContent` uden at vente på noget.

Det ville gøre testen korrekt uanset årsag — men det skjuler også, at noget lækker. **Vælger du
den vej, så skriv eksplicit i loggen at den underliggende lækage stadig findes**, og at den vil
ramme noget andet senere. Marker den `[AUTO-BESLUTTET - Kræver ejer-review]`.

---

## Fælder

1. **Testantallet må ikke falde.** 771 nu. Løser du det ved at slette eller `@Ignore`-markere en
   test, er runden mislykkedes — sig det hellere.
2. **Rør ikke kortet.** `RelativeStrengthCard` og `relativeStrengthSeries` er ikke i stykker.
   Ændrer du produktionskode for at få et billede grønt, har du rettet det forkerte.
3. **Runden bliver ikke bredere.** Finder du andre flaky tests, så log dem.
