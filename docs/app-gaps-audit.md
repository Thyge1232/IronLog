# Anden runde: huller, ikke sammenhæng

`docs/app-coherence-audit.md` er lukket — AC1 til AC10, ingen åbne beslutninger. Denne runde
stiller et andet spørgsmål. Den første kiggede på om appen **hænger sammen**: én rød tråd, døde
tabeller, en fane der ikke hørte til. Den kiggede ikke systematisk efter om tingene **virker som
tilsigtet**, og den kiggede slet ikke på hvad der sker når noget går galt.

Fundet 2026-08-12, efter AC5. Intet er rettet. Rækkefølgen er efter konsekvens, ikke efter
hvor let de er.

---

## B1. Kropsvægten går til sprogmodellen med komma, i en tekst fuld af punktummer

`AiReportEngine.kt:387`

```kotlin
w.workout.bodyweightKg?.let { "Bodyweight: ${"%.1f".format(it)} kg (post-session, unfasted)" }
```

Ingen `Locale`. `String.format` uden locale bruger `Locale.getDefault()`, som er telefonens — ikke
appens engelske UI. På en dansk enhed bliver 116,4 til **"116,4"**, mens hver eneste anden vægt i
samme rapport skrives "152.5". Modellen får to talsystemer i ét dokument og ingen forklaring på
hvorfor.

Det er **tredje** gang præcis denne fejlklasse rammer denne kodebase. De to første var
`DateTimeFormatter.ofPattern("d MMM")` der skrev "11 aug.", og `"%.2f".format` der skrev "0,71x BW"
ved siden af "152.5" — begge fanget i denne session. De to blev rettet ét sted ad gangen. Det her
er argumentet for at gøre det til en regel i stedet: hvert tal der formateres til den engelske UI
skal have `Locale.ENGLISH` eller `Locale.US` eksplicit.

Reproducerer kun hvis telefonens sprog bruger komma som decimaltegn. Jeg kunne ikke tjekke
telefonens `persist.sys.locale` — den var koblet fra da jeg nåede dertil. Ét opslag afgør det.

**Beslægtet, men uskadeligt:** `SettingsScreen.kt:294` bruger `"%d:%02d".format(...)` uden locale.
`%d` på heltal under 1000 giver samme resultat på dansk og engelsk, så hviletiden viser "3:00"
begge steder. Det er latent, ikke i stykker.

**Ikke et fund:** `ProgramBuilderViewModel.kt:780` ser ud til at mangle sin locale, men sender
`Locale.US` på næste linje. Nævnt så den ikke bliver "rettet" igen ved næste gennemgang.

---

## B2. Der er ingen synlig sikkerhedsnet omkring to års træningshistorik

Målt, ikke gættet:

| | |
|---|---|
| Planlagt/automatisk backup i appen | **ingen** — nul træffere på WorkManager, AlarmManager, periodic |
| Registrering af hvornår der sidst blev taget backup | **ingen** |
| Påmindelse | **ingen** |
| Android auto-backup | slået til, og inkluderer hele databasen |

Manuel eksport er den eneste vej appen selv tilbyder, og appen fortæller dig aldrig hvornår du
sidst gjorde det.

Det er ikke teoretisk her. Den 12. august blev databasen slettet af en instrumenteret testkørsel,
og det eneste der reddede 7.799 sæt og 463 sessioner tilbage til 2024-07-30 var at ejeren havde
taget en manuel backup ni minutter forinden — på eget initiativ. Ingen del af appens design
foreslog det.

Android auto-backup er et ægte net og er bevidst konfigureret (`backup_rules.xml` og
`data_extraction_rules.xml` inkluderer begge `domain="database" path="."`). Men den har en skarp
kant som allerede har bidt: den uploader kun over Wi-Fi under opladning og kan være op til et døgn
gammel, og ved geninstallation gendanner den lydløst det den har. Samme dag fik det en snapshot fra
8. august til at ligne en vellykket gendannelse af ejerens egen JSON. Appen siger intet om hvilken
tilstand man er i.

**Til triage.** Det billigste der flytter mest er formentlig ikke automatik, men **at appen husker
og viser hvornår der sidst blev eksporteret**. En linje på Settings' Data-kort: "Sidste eksport: 12.
aug." eller "Aldrig". Det kræver én DataStore-nøgle og ingen ny logik, og det gør et hul der er
usynligt i dag til noget man opdager på en dårlig dag i stedet for en katastrofal.

---

## B3. To komponenter findes i to eksemplarer, og den døde af dem er ikke altid den ringeste

| Død | Linjer | Levende tvilling |
|---|---|---|
| `ExerciseLibraryScreen.kt:1050` `ExerciseOptionsBottomSheet` | ~90 | samme fil, linje 815, kaldt fra 437-439 |
| `FutureEmptySessionScreen.kt` (hele filen) | 25 | `WorkoutCalendarComponents.kt:85` |

Begge er nul-kaldte. Den levende tomme-tilstand har desuden en knap mere ("Jump to Today") end den
døde, så den døde er en ældre og ringere version af noget der virker.

Det her er ikke oprydning for oprydningens skyld. Det er `ui-measure`-skillens fælde nummer fire,
skrevet ned fordi den allerede har kostet en runde: `CompactTimerButton` fandtes to gange, én
levende og én død **med en bedre forklarende kommentar**, og den døde blev rettet. En rettelse i den
forkerte kopi ændrer ingenting på skærmen og ser ud som om den virkede.

---

## B4. Halvfjerds procent af fejlhåndteringen i UI-laget siger ikke noget til brugeren

Talt i `ui/`:

| | |
|---|---|
| `catch`-blokke der kun logger | **32** |
| `catch`-blokke der sætter `errorMessage` | **10** |

Tallet i sig selv er ikke en fejl — en fejlet baggrundsopfriskning skal ikke afbryde nogen. Men
listen er aldrig blevet gennemgået, og forskellen mellem "denne fejl er ligegyldig" og "brugerens
tryk gjorde ingenting og de får det aldrig at vide" er præcis den slags der først opdages på en
dårlig dag.

**Til triage, ikke til en generel oprydning.** Spørgsmålet der skal stilles til hver af de 32 er:
*førte en handling brugeren foretog til denne catch?* Er svaret ja, skal de vide det. Er svaret nej,
er en log det rigtige. Jeg har ikke gennemgået dem enkeltvis — det er en time, og den time skal
bruges når du har besluttet at den er værd at bruge.

---

## B5. AI-eksporten er stadig aldrig blevet læst som en rigtig tekst

`AiReportEngine.kt` er 873 linjer og har 25 unit-tests. Den er ikke utestet. Den er **uverificeret**:
ingen har genereret en rapport fra den rigtige database og læst den igennem påstand for påstand.

CLAUDE.md regel 15 er skrevet om netop denne fil, efter en session hvor skærmændringer blev
installeret og screenshottet mens de 485 linjer der afleverer tal til en sprogmodel som fakta fik
unit-tests og aldrig blev kørt. Filen er siden vokset til 873 linjer og er ændret så sent som i
`f7e614a`.

B1 er beviset for at reglen har fat i noget. Kommafejlen sad i den fil, den kom ind med den nyeste
ændring, og de 25 tests fangede den ikke — en test der asserter på `"116,4"` ville være grøn på en
dansk maskine og rød på en engelsk. Den slags findes ved at læse output, ikke ved at læse kode.

**Anbefaling: næste runde.** Generér en rigtig eksport fra ejerens database, læs den fra ende til
anden, og tjek hvert tal mod hvad databasen faktisk indeholder.

---

## B6. Én øvelses fulde historik kan ikke slås op

Log-kortet viser **kun sidste session** for en øvelse (`WorkoutSessionComponents.kt:288`), og
`getExercisesHistory` henter tilsvarende afgrænset. Analytics kan vælge en enkelt øvelse og tegne
dens 1RM-trend, så billedet er ikke tomt.

Men "hvad har jeg lavet på bænkpres, session for session, med dato, vægt, reps og RPE" har ingen
skærm. Det er et af de mest almindelige opslag i en træningslog, og det er også det opslag der gør
en trendkurve troværdig — en kurve man ikke kan klikke ind i er en påstand.

Markeret som **spørgsmål, ikke fejl**: det kan udmærket være bevidst, og AI-eksporten dækker
behovet for den der bruger den. Værd at afgøre frem for at lade stå.

---

## Tjekket og rent

Skrevet ned så næste runde ikke bruger tid på det igen.

- **Hver eneste preference-nøgle har både en læser og en skriver.** Alle 13 gennemgået. AC9's fejl
  — en indstilling der skrev til et felt ingen læste — gentager sig ikke.
- **Ingen `TODO`, `FIXME`, `HACK` eller "ikke implementeret" nogen steder i `main`.** Nul træffere.
- **To ud af tre mistænkte `String.format` uden locale var falske positiver.** Kun B1 er ægte.
