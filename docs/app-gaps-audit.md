# Anden runde: huller, ikke sammenhæng

`docs/app-coherence-audit.md` er lukket — AC1 til AC10, ingen åbne beslutninger. Denne runde
stiller et andet spørgsmål. Den første kiggede på om appen **hænger sammen**: én rød tråd, døde
tabeller, en fane der ikke hørte til. Den kiggede ikke systematisk efter om tingene **virker som
tilsigtet**, og den kiggede slet ikke på hvad der sker når noget går galt.

Fundet 2026-08-12, efter AC5. Rækkefølgen er efter konsekvens, ikke efter hvor let de er.

**Status ved dagens slutning: B1 til B11 er lukket.** To ting står tilbage, begge bevidst og ingen
af dem en mangel: B8's SQL-view, som er en forbedring der koster en migration på netop denne
database, og de 42 forældreløse sæt, som nu tælles af ingenting.

---

## B1. Kropsvægten går til sprogmodellen med komma — BEKRÆFTET I RIGTIG EKSPORT, LØST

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

**Bekræftet.** Ejeren leverede en rigtig eksport (B5). Fejlen er i den, 18 gange — én per session
med en kropsvægt:

```
 > Recovery: Sleep: 3/5, Stress: 2/5, Session RPE: 8.0/10, Bodyweight: 122,1 kg (post-session, unfasted)
- Seated Leg Curl · Gym80: 97.5kg×10 @8.0 (e1RM: 140.4)
```

Komma og punktum, to linjer fra hinanden, i det samme dokument. Ingen telefonopslag var nødvendigt
til sidst — outputtet svarede selv.

**Rettet:** kaldet bruger nu klassens egen `fmt()`, som allerede havde `Locale.US`, i stedet for en
løs `"%.1f".format(...)`. En regressionstest sætter `Locale` til `da-DK` og fejler uden rettelsen —
en test der bare asserter `"116.4"` er grøn på en engelsk maskine uanset hvad, og hele fejlen er at
standarden er noget andet.

**Beslægtet, men uskadeligt:** `SettingsScreen.kt:294` bruger `"%d:%02d".format(...)` uden locale.
`%d` på heltal under 1000 giver samme resultat på dansk og engelsk, så hviletiden viser "3:00"
begge steder. Det er latent, ikke i stykker.

**Ikke et fund:** `ProgramBuilderViewModel.kt:780` ser ud til at mangle sin locale, men sender
`Locale.US` på næste linje. Nævnt så den ikke bliver "rettet" igen ved næste gennemgang.

---

## B2. Der er ingen synlig sikkerhedsnet omkring to års træningshistorik — LUKKET 2026-08-12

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

**Valgt af ejeren og bygget:** appen husker nu hvornår der sidst blev taget en JSON-backup, og
Data-kortet viser datoen ved siden af *Backup & Restore* — eller **"Never"** i fejlfarve.

Tre valg der blev truffet undervejs, skrevet ned så de ikke skal gættes igen:

- **Kun JSON-backup tælles, ikke AI-eksporten.** AI-eksporten er en tekstrapport og kan ikke
  gendanne noget. Talte den med, ville kortet berolige nogen der ikke har en backup overhovedet.
- **En dato, ikke "for 3 dage siden".** En relativ formulering læses som en beroligelse, og
  "for nylig" er præcis hvad man gerne vil høre. En dato tvinger dig til selv at trække fra, og
  det er det øjeblik rækken findes for.
- **Stemplet kun ved succes.** En fejlet eksport der alligevel flyttede datoen ville være værre
  end ingen dato.

**Resten af B2 er droppet, ejerens afgørelse 2026-08-12.** Der kommer ingen planlagt backup og
ingen påmindelse. Datoen på Data-kortet er nettet: den siger hvornår du sidst tog en, og lader dig
selv om resten. En selvopfundet alarm er svær at gøre stille igen, og den ville skulle råbe om
noget appen ikke kan gøre for dig.

---

## B3. To komponenter fandtes i to eksemplarer — LØST 2026-08-12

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

**Begge slettet.** 124 linjer i biblioteket, hele `FutureEmptySessionScreen.kt` (25 linjer), plus
en forældreløs import. Ingen adfærd ændret — de blev aldrig kaldt.

---

## B4. Fejlhåndtering der ikke siger noget — LØST 2026-08-12

Talt i `ui/`:

| | |
|---|---|
| `catch`-blokke der kun logger | **32** |
| `catch`-blokke der sætter `errorMessage` | **10** |

Tallet i sig selv er ikke en fejl — en fejlet baggrundsopfriskning skal ikke afbryde nogen. Men
listen er aldrig blevet gennemgået, og forskellen mellem "denne fejl er ligegyldig" og "brugerens
tryk gjorde ingenting og de får det aldrig at vide" er præcis den slags der først opdages på en
dårlig dag.

**Gennemgået 2026-08-12.** Spørgsmålet stillet til hver: *førte en handling brugeren foretog til
denne catch, og ville de ellers aldrig få det at vide?*

Først en rettelse af tallet ovenfor: min optælling ledte efter `errorMessage`, så den overså
`_snackbarEvent.emit(BuilderSnackbar(...))`. `saveProgramFinal` fortæller faktisk brugeren at et
gemt program fejlede. Optællingen overdrev.

**To var ægte tab af brugerens data, og begge er rettet:**

- `updateExerciseNotes` — succes udsender "Note saved", fejl udsendte intet. En tabt note var ikke
  til at skelne fra en note man glemte at bekræfte: skrevet, ark lukket, væk.
- `saveMuscleGroupTargets` — **det her er allerede sket.** CLAUDE.md regel 21: *"Save All
  appeared to work and did not — the values were still the old ones when the sheet was reopened
  much later."* En tavs catch er præcis hvordan det ser ud.

Begge udsender nu på `_dbSyncError`, som skærmen allerede viser som snackbar — ingen ny kanal.

**Resten er tavse med rette,** og det er værd at have skrevet ned så de ikke "rettes" senere:
`startRestTimer` ×4 (en timer der ikke starter er synlig af sig selv), `loadPageForDate` (sætter
allerede en tom side), `jsonToPreset` og `defaultStrategy` (parse-fallbacks der er designet til at
falde tilbage), og baggrundsindlæsningerne `loadProgram` / `loadExercises` / `triggerAutoSave`.

**Gennemgået enkeltvis 2026-08-12 — og to af dem var værre end den formodning.** Antagelsen var
at alle fem kalder `invalidateCache`, så skærmen retter sig selv. **To gør det ikke:**

| Vej | Hvad der faktisk skete ved fejl |
|---|---|
| `undoSetDelete` | Sættet kom ikke tilbage. Payloaden er opbrugt øverst i funktionen, så der er **ingen anden fortryd** — sættet er væk for altid, og intet sagde det |
| `undoDeleteExercise` | Genskabelsen fejlede, `_state`-nulstillingen lå *inde i* try'et, så fortryd-snackbaren blev stående og tilbød et tryk mere der ikke kunne virke |
| `deleteExercise` | `invalidateCache` lå efter slettekaldet i try'et. Ved fejl blev rækken skjult og snackbaren vist mens øvelsen stadig lå i databasen — state og data var uenige til næste sideindlæsning |
| `onDeleteSet` | Rækken kom tilbage af sig selv, hvilket ikke er til at skelne fra et fejltryk. Næste træk er at slette igen — ind i samme fejl |
| `deleteWorkout` | Hele sessionen dukkede op igen uden forklaring. At appen genopliver en session af sig selv er langt mere alarmerende at se end "den blev ikke slettet" |

Alle fem udsender nu på `_dbSyncError`, som skærmen allerede viser som snackbar. De tre der
manglede `invalidateCache` eller en state-nulstilling i fejlgrenen har fået dem.

De to fortryd-veje er de vigtigste: **fortryd er et løfte**, og en tavs fejl på den ser præcis ud
som en knap der ikke registrerede trykket.

---

## B5. AI-eksporten er stadig aldrig blevet læst som en rigtig tekst — LÆST 2026-08-12

`AiReportEngine.kt` er 873 linjer og har 25 unit-tests. Den er ikke utestet. Den er **uverificeret**:
ingen har genereret en rapport fra den rigtige database og læst den igennem påstand for påstand.

CLAUDE.md regel 15 er skrevet om netop denne fil, efter en session hvor skærmændringer blev
installeret og screenshottet mens de 485 linjer der afleverer tal til en sprogmodel som fakta fik
unit-tests og aldrig blev kørt. Filen er siden vokset til 873 linjer og er ændret så sent som i
`f7e614a`.

B1 er beviset for at reglen har fat i noget. Kommafejlen sad i den fil, den kom ind med den nyeste
ændring, og de 25 tests fangede den ikke — en test der asserter på `"116,4"` ville være grøn på en
dansk maskine og rød på en engelsk. Den slags findes ved at læse output, ikke ved at læse kode.

**Gjort.** Ejeren genererede en rapport fra sin egen database — 329 linjer, 18 sessioner,
2026-07-15 til 2026-08-11 — og den er læst igennem og talt efter. Resultatet står nedenfor.

### Hvad der holdt

Talt i selve dokumentet, ikke taget for gode varer:

| Påstand i rapporten | Kontrol | Resultat |
|---|---|---|
| "Manual sets logged: 244" | talt i TRAINING LOG-sektionen | **244** ✓ |
| "Sets with RPE: 244/244 (100%)" | talt | **244** ✓ |
| "Rotations with logged sessions: 4/4" | 4 rækker, 4 rotationer | ✓ |
| Rotation Jul 14–Jul 21: 55 primære hard sets | sæt logget i intervallet | **55** ✓ |
| Rotation Jul 22–Jul 29: 76 | | **76** ✓ |
| Rotation Jul 30–Aug 6: 60 | | **60** ✓ |

Tre af fire rotationer stemmer på sættet. Det er stærkere end det ser ud: det betyder at hver
øvelse i programmet har præcis én primær muskel, og at hvert logget sæt tæller som et hard set —
to antagelser rapporten hviler på uden at sige dem.

De strukturelle advarsler i teksten gør også deres arbejde. Rotationsrækkerne siger eksplicit at
de er 8-dages og ikke kalenderuger; FOREARMS på 0% får en linje der forklarer at musklen kun blev
trænet sekundært; NEXT SESSION advarer om at "(computed)" kan være en uændret foreskrivning
løfteren ikke nåede; STRENGTH TRENDS siger at Analytics-skærmen svarer på et andet spørgsmål og
derfor vil vise noget andet. Det er et dokument der er skrevet af nogen der har tænkt over at en
model læser det bogstaveligt.

### B5-1. TILBAGETRUKKET — regnestykket bag det holdt ikke

**Denne konklusion var forkert, og den blev offentliggjort i `df84eb5` før den blev efterprøvet.
Den står her i sin helhed frem for at blive slettet, fordi fejlen i metoden er mere lærerig end
fundet var.**

Påstanden var: sidste rotation summerer til 54 primære hard sets mens loggen viser 53, de tre
foregående rotationer stemte nøjagtigt, altså tæller volumen-oversigten arbejde som loggen ikke
viser.

Ejeren afviste den umiddelbare forklaring — der var ingen påbegyndt session og ingen sæt logget
den dag. Den efterfølgende kontrol viste at **sammenligningen aldrig kunne bevise noget**. To
mekanismer, begge verificeret i kilden, gør en rækkes sum uegnet til at holde op mod antallet af
sæt i loggen:

1. **Et sæt tælles i HVER af sine primære muskler.** `AnalyticsRepository.getMuscleVolume`:
   `muscles.forEach { muscle -> ... hardSets + 1 }`. En øvelse med to primære muskler bidrager
   med sine sæt to gange til rækkens sum. Summen kan derfor være **højere** end antallet af sæt.
2. **Auto-genererede sæt er ikke hard sets.** `HardSetConstants.isHardSet` kræver
   `!isAutoGenerated`, og programmerede back-off-sæt er netop auto-genererede. De trykkes i
   loggen som almindelige sæt. Summen kan derfor være **lavere** end antallet af sæt.

De to trækker hver sin vej. At tre rotationer ramte præcist var et sammenfald hvor de gik lige
op — ikke en bekræftelse af metoden, hvilket er præcis hvad det blev læst som. Én afvigelse på ét
sæt i den fjerde rotation er godt inden for hvad de to mekanismer producerer af sig selv.

**Hvad der stadig står, og som ikke afhænger af regnestykket:** dokumentet indeholder faktisk to
forskellige definitioner af "logget arbejde", og det er læst i koden, ikke udledt af tal.

- **TRAINING LOG** fodres af `getCompletedWorkoutsAggregated` og springer desuden enhver session
  over uden mindst ét fuldført sæt (`AiReportEngine`, `hasCompletedWork`) — altså kun
  **afsluttede sessioner**.
- **EXECUTIVE SUMMARY** fodres af `getMuscleVolume` → `getCompletedSetsForPeriod`, som filtrerer
  på `s.isCompleted = 1` — altså på **sættet**, uanset sessionens tilstand.

Et fuldført sæt i en igangværende session vil derfor tælle i oversigten og mangle i loggen. Det
er en reel forskel i koden. Men **der er intet bevis for at den har udmøntet sig i denne rapport**,
og det er den påstand der blev fremsat for tidligt.

**Lære, ud over selve fejlen:** et output der skal efterprøves har brug for at kunne efterprøves.
Loggen markerer ikke hvilke sæt der er auto-genererede, og rapporten oplyser ikke hvilke øvelser
der har mere end én primær muskel — så de to tal den præsenterer *kan ikke* afstemmes af den der
læser den, hverken af et menneske eller af modellen. Det er værd at overveje som et selvstændigt
punkt: enten mærk back-off-sæt i loggen, eller skriv summen ud som noget der ikke inviterer til
den sammenligning.

### B5-2. "1 rest days" — LØST 2026-08-12

Linje 327: `- W33 2026: 2 sessions (Mon, Tue) – 1 rest days (in progress)`. Flertals-s på ét.
Kosmetisk, men det er en tekst hvis eneste læser er en sprogmodel, og den slags er billig at rette.

Rettet med en `plural()`-hjælper frem for tre håndskrevne if'er. Tre steder brugte den: ugelinjen,
hviledagene og "too few to call a trend". Et dokument der er sjusket med det der kan efterprøves,
inviterer til tvivl om det der ikke kan.

### B5-3. REGRESS er en hård tærskel på et meget lille datagrundlag — LØST 2026-08-12

```
- 45° Leg Press · Gym80: 476.2 → 463.5kg ↓ REGRESS (-12.7kg, -2.7%) [mean of first 2 vs last 2 of 4 sessions]
- Hack Squat · Gym80: 256.8 → 261.8kg → PLATEAU (within ±2.5% noise) (5.0kg, 2.0%) [mean of first 2 vs last 2 of 4 sessions]
```

Støjbåndet er ±2,5 %. Leg Press lander på −2,7 % og får dommen **REGRESS**; 0,2 procentpoint
tættere på nul havde givet PLATEAU. Grundlaget er to sessioner mod to.

Rapporten er ærlig om sit grundlag — den skriver `[mean of first 2 vs last 2 of 4 sessions]` ud,
og det er mere end de fleste værktøjer gør. Men ordet "REGRESS" bærer ikke den usikkerhed, og en
model der læser det vil bygge en anbefaling på det.

**Ejerens valg: bredere bånd. Bygget 2026-08-12.** `noiseBandPercent(edge)` skalerer båndet som
1/√n — middelværdiens standardfejl gør det samme — forankret så fire sessioner per side giver
præcis de 2,5 % det altid har været. To per side giver ±3,5 %, tre giver ±2,9 %.

**Gulvet er lige så vigtigt som udvidelsen.** Uden det ville et velbelagt løft få et *smallere*
bånd, og eksporten ville begynde at kalde bevægelser REGRESS som den i dag kalder PLATEAU — det
modsatte af det der blev bedt om, ankommet som bivirkning.

Det trykte bånd er nu det anvendte. "PLATEAU (within ±2.5% noise)" ved siden af en bevægelse dømt
mod ±3,54 % ville være et dokument der modsiger sig selv, og det er en test der holder fast.

---

## B6. Én øvelses fulde historik kan ikke slås op — BYGGET 2026-08-12, se B9

Log-kortet viser **kun sidste session** for en øvelse (`WorkoutSessionComponents.kt:288`), og
`getExercisesHistory` henter tilsvarende afgrænset. Analytics kan vælge en enkelt øvelse og tegne
dens 1RM-trend, så billedet er ikke tomt.

Men "hvad har jeg lavet på bænkpres, session for session, med dato, vægt, reps og RPE" har ingen
skærm. Det er et af de mest almindelige opslag i en træningslog, og det er også det opslag der gør
en trendkurve troværdig — en kurve man ikke kan klikke ind i er en påstand.

Markeret som **spørgsmål, ikke fejl**: det kan udmærket være bevidst, og AI-eksporten dækker
behovet for den der bruger den. Værd at afgøre frem for at lade stå.

**Afgjort 2026-08-12: den bygges, og den hører under `StrengthCard` på B9's Exercise-fane.** Ikke
som en ny skærm — det var min første vurdering og den var forkert. Øvelsesvælgeren, den valgte
øvelse i state og kurven findes allerede; der mangler ét kort med tallene bag kurven. Så bliver
fanen tre lag om samme øvelse: dommen, kurven, sættene.

**Bygget samme dag. Listen følger perioden.** Detaljer i B9's rest nr. 3.

---

---

## B7. Et back-off du har løftet talte som ingenting — LØST 2026-08-12

Fundet fordi B5-1's tilbagetrækning gravede i hvorfor et sæt kan tælles forskelligt to steder.

`HardSetConstants.isHardSet` krævede `!isAutoGenerated`. Begrundelsen stod i filen: sådanne
rækker er "stillads appen har lavet, ikke arbejde løfteren valgte at gøre".

Det beskriver en **preview-række** — et gråt back-off tegnet under et topsæt før nogen har rørt
det. Og preview-rækker er allerede ude, via `isCompleted`. Det beskriver ikke et back-off man har
udført.

**Flaget betyder ikke det reglen antog.** En kommentar i `AnalyticsCalculator` påstår at
"isAutoGenerated is cleared the moment the lifter takes the set over". For én vej passer det: et
sæt der stadig har et temp-id bliver indsat på ny med flaget nulstillet. Men et back-off der blev
persisteret allerede da topsættet blev logget har et rigtigt række-id, så et flueben går gennem
`updateCompleted`:

```sql
UPDATE set_inputs SET isCompleted = :completed, updatedAt = :now WHERE id = :id
```

Flaget overlever. De sæt var udført, med RPE, og talte som nul volumen.

**Ejerens afgørelse:** back-off-sæt tæller som hard sets når RPE ≥ 7, som ethvert andet sæt.

Rettet tre steder i samme commit, fordi det er ét tal defineret tre gange (regel 12):

| Sted | Ændring |
|---|---|
| `HardSetConstants.isHardSet` | `isAutoGenerated`-parameteren er væk, ikke bare ignoreret |
| `AnalyticsDao` `highIntensitySets` | `AND s.isAutoGenerated = 0` fjernet |
| `AnalyticsDao` `highIntensitySets` (kopi nr. 2) | samme |

Parameteren blev fjernet frem for at blive ladt stå ubrugt: et argument der ikke påvirker svaret
er en invitation til at tro at det gør.

### Hvad der IKKE blev ændret, og hvorfor

Regel 14 — enumerér hver akse to definitioner er uenige om, ikke kun den der udløste arbejdet.
Flaget bruges fem andre steder. Fire af dem er rigtige som de er:

- **`ProgressionEngine`, linje 164** (`isCompleted && !isAutoGenerated`) finder topsættet til
  progression. Back-offs er bevidst lettere; talte de med, ville næste sessions mål blive trukket
  ned af sæt der var *programmeret* til at være lette. Må ikke ændres.
- **`AnalyticsDao.avgWorkingSet1RM`** (to kopier) er et styrke-mål, ikke et volumen-mål. Et
  gennemsnit der inkluderer 85%-sæt måler noget andet end det siger.
- **Den færdige sessions opsummering** (`AiReportEngine.completedSummary` og ViewModel'ens
  `targetDisplay`) tæller kun manuelle sæt, så "✓ 3 × 100×5" ikke påstår tre sæt på en vægt der
  blev løftet én gang.

**Én stod tilbage som forkert på samme måde, og er siden rettet:**
`AnalyticsCalculator`, linje 114, `if (!set.isAutoGenerated)` — porten for RPE-efterlevelse. Koden
beregnede endda allerede en forventet back-off-RPE (`if (hasBackoffs && set.setNumber > 1)`) som
var **død kode for netop de sæt** porten holdt ude. Nogen skrev back-off-targetet og lukkede
derefter populationen det var skrevet for, ude.

Ejerens afgørelse blev den samme som for volumen: et back-off programmeret til RPE 7 og udført på
RPE 7 er on target. Porten er væk.

**Det viste sig kun at være en tredjedel af problemet.** De to andre kopier af samme tal — i
AI-prompten og i CSV-eksporten — var uenige på *to* akser, ikke én. Se **B10**.

### Hvad det betyder for dine tal — målt

Talt mod en skrivebeskyttet kopi af den rigtige database:

| | |
|---|---|
| Fuldførte sæt med `isAutoGenerated = 1` | 19 |
| Heraf på en **aktiv** øvelse — tæller nu | **18** (15.145 kg, 11 sessioner) |
| Heraf på en **slettet** øvelse — tæller stadig ikke | 1 |
| Alle 18 har RPE ≥ 7 | ja |
| Periode | 24. apr – 20. maj 2026 |
| Uberørte previews på enheden | 10 |

Den ene undtagelse er værd at bemærke: den blev først rapporteret som "tæller nu" og gjorde det
ikke. Ejeren fangede det ved at kigge på skærmen — 24. april så tom ud — og havde ret: øvelsen
var soft-deleted, og volumen-forespørgslen filtrerer dem fra. Optællingen der producerede tallet
19 gjorde ikke. Det førte til B8.

Ændringen ligger i april-maj, altså uden for AI-eksportens vindue. Det er analytics-heatmappet
for de uger der flytter sig, ikke rapporten.

---

---

## B8. En slettet øvelse talte stadig med i statistikken — LØST 2026-08-12

Ejerens krav, ordret: slettede sæt, øvelser og sessioner skal ikke tælle med i **noget** statistik.

Sæt og sessioner var allerede i orden — begge hard-deletes (`deleteSetById`,
`deleteWorkoutCascade`), så rækken er væk. Øvelser er soft-deleted, fordi fortryd skal kunne
virke, og dét var hullet.

Auditeret: 21 aggregerende forespørgsler over `set_inputs`. **Fem manglede filteret.** To var live:

| Forespørgsel | Kaldere | Hvad den styrede |
|---|---|---|
| `getPersonalRecordForExercise` | 2 | personlige rekorder — og `Suggestloadusecase` |
| `getPreviousCompletedVolumeForDay` | 1 | "vs. forrige session" i afslutningsopsummeringen |
| `getSessionMaxE1RM` | 2 | træthedsadvarslen |
| `get1RMProgressionForExercise` | 0 | — |
| `getSummaryStatsInRange` | 0 | — |
| `getSessionCountForExercise` | 0 | — |

Den værste er den første: rekorden fodrer `Suggestloadusecase`, så et sæt du havde fjernet fra
loggen kunne hæve den vægt appen bad dig lægge på næste gang.

**Tre fik filteret. Tre blev slettet.** De sidste tre havde nul kaldere, og en ubrugt forespørgsel
der tæller den forkerte population er en fælde for den næste der skal bruge "1RM over tid" — en
*rettet* ubrugt forespørgsel er samme fælde med rent ansigt. `getSessionCountForExercise` lå
desuden en skærm fra `getSessionCountForExerciseSince`, som både har en kalder og filteret; to
næsten ens navne hvor kun det ene er rigtigt er sådan man vælger det forkerte. To resultattyper
(`DailyMax1RM`, `SummaryStats`) fulgte med — en rækketype uden forespørgsel er en invitation til
at skrive forespørgslen tilbage.

Efter: **20 af 20** aggregerende forespørgsler udelukker slettede øvelser.

### Hvorfor ikke hard delete, og hvorfor ikke et view

**Hard delete** blev overvejet og valgt fra. Fortryd er i dag én sætning
(`UPDATE planned_exercises SET isDeleted = 0`). Med hard delete skal fortryd genindsætte øvelsen
og alle dens sæt med nye id'er og rewire Compose-nøglen — samme maskineri som gav AC8's id-0-fejl
— og man mister fortryd på en fejlklikket sletning midt i en session. Man bytter et sikkert flag
for en risikabel genindsættelse.

**Et SQL-view** ville være den holdbare form: ét sted der definerer "et sæt der tæller", så
forespørgsel nummer 50 ikke kan glemme det. Valgt fra alligevel, fordi det kræver skema-version
40 og en migration — og migrationer på netop denne database er det farligste værktøj i kassen, på
en enhed der ikke kan køre instrumenterede tests (regel 3b). Kravet er opfyldt uden. Viewet står
åbent som en forbedring, ikke som en mangel.

**Rester:** 42 fuldførte sæt (18.882 kg) hænger på 20 slettede øvelser. De tælles nu af
ingenting, så det er kosmetik. Ikke ryddet — databasen røres ikke for kosmetik.

---

---

## B9. Analytics delt i to faner efter scope — BYGGET 2026-08-12, ingen rester

Ejerens forslag, 2026-08-12, og det er en bedre inddeling end den jeg foreslog først.

Jeg havde foreslået en tredeling efter **emne** (Readiness / Strength / Volume). Det var en
taksonomi jeg fandt på. Ejerens deler efter **scope** — ét løft eller hele kroppen — og det er et
skel dataene selv laver: `selectedExerciseId` styrer nogle kort og ikke andre.

Det er også dét der er galt med skærmen i dag. Øvelsesvælgeren er **pinned øverst**, over en liste
hvor tre af syv kort ignorerer den. Du vælger bænkpres, og heatmappet ændrer sig ikke. Vælgeren
ser ud som om den styrer skærmen.

### Scope, læst funktion for funktion

| Kort | Scope |
|---|---|
| `CoachCornerCard` | øvelse |
| `StrengthCard` | øvelse |
| `FatigueCard` | øvelse |
| `VolumeCard` | øvelse |
| `ReadinessCard` | **hele kroppen** — `setupReadinessFlow` følger kun `_selectedPeriod` |
| `MuscleHeatmapSection` | hele kroppen |
| `RecentPrsCard` | hele kroppen |

Ejeren dømte uafhængigt at readiness hører til hele kroppen og volumen til øvelsen. Begge domme
passer på koden som den står. **Der er ingen fejl at rette** — kun en skærm der ikke viser skellet.

### Planen

| Fane | Kort |
|---|---|
| **Exercise** | Coach's Corner, Strength, Form Gap, Volume, + B6's sessionsliste |
| **Body** | Readiness, Muscle Heatmap, Recent PRs |

- `TabRow` + `HorizontalPager`. **Ikke ren swipe.** Loggens pager bladrer gennem *datoer* — ensartede,
  ordnede, med "i dag" som anker og en DateStrip der siger hvor du er. Emner har ingen af delene, og
  en fane man ikke kan se, opdager man ikke.
- Øvelsesvælgeren flyttes fra den pinnede header **ind på Exercise-fanen**. Det er hele pointen.
- Periodevælgeren bliver liggende over begge — den gælder dem begge.
- AI-eksporten bliver hvor den er. Ejeren bruger den ugentligt, men den er en *handling*, ikke en
  visning, og en fane man swiper forbi ved et uheld og lander i en konfigurationsskærm føles
  forkert. Udskudt, ikke afvist.

### Bygget 2026-08-12

`PrimaryTabRow` over en `HorizontalPager`, to faner: **Exercise** og **Whole Body**.
Øvelsesvælgeren flyttet fra den pinnede header ind på Exercise-fanen. Rækkefølgen er
topbar → faner → periodechips → pager.

Faner **over** periodechippene, efter ejerens indvending, og den var stærkere end min
oprindelige placering: en fane er navigation, en periode er et filter inde i den, så filteret
kan ikke stå over det det filtrerer. Pointen jeg forsvarede — at perioden gælder begge faner —
overlever alligevel og bedre: chippene ligger uden for pageren og flytter sig derfor synligt
ikke når fanerne gør. Adfærd siger det stærkere end placering gjorde.
Fanernes labels er `titleSmall` + `Bold`; de var lettere end de chips de stod over.

**Ikke verificeret på skærmen.** `installDebug` lykkedes, men telefonen var låst da jeg ville
tage et screenshot, og `KEYCODE_WAKEUP` åbner ikke en låseskærm — at swipe blindt forbi den
lander på hvad der nu ligger bagved, og her er det en live træningslog. To layout-ændringer i
træk er lagt ud uden at nogen har set dem.

### Rester — alle tre bygget 2026-08-12

**1. "Whole Body" stod tre gange på den fane. — LØST**

```
Fanen:      Whole Body
Overskrift: WHOLE BODY · ROTATION DAY 3/8
Kortet:     Whole-Body Balance
```

Overskriften bærer også rotationsvinduet, og *det* er ikke overflødigt — det siger hvilket
vindue tallene under gælder. Så: behold `ROTATION DAY 3/8`, drop `WHOLE BODY`, og trim kortets
titel til `Balance`. Fanen siger scopet én gang; de to andre siger hvad de hver især viser.

Gjort præcis sådan. `LAST 7 DAYS`-varianten (den uankrede) mistede sit præfiks samtidig.

**2. To kort fra post-session-skærmen til Whole Body. — BYGGET**

Ejerens forslag. Værd at være selektiv med: post-session svarer på *"hvordan gik den session"* —
et øjeblik. Whole Body svarer på *"hvordan går træningen"* — en tendens. Nogle tal oversætter,
andre gør ikke. `AnalyticsKpiData` har i forvejen `workoutCount`, `volumeChangePercent`,
`oneRMChangeKg` og `fatiguePercent`, så meget er allerede dækket.

| Hent | Hvorfor |
|---|---|
| **RPE-efterlevelse over tid** | Det ene tal der siger om du træner med den intensitet du planlagde. Én dårlig dag betyder intet; seks uger på 60 % betyder noget. Findes kun i AI-eksporten i dag. Og populationen blev netop ændret i B7, så udførte back-offs tæller med |
| **Frekvens og hviledage** | AI-eksporten har en hel `TRAINING FREQUENCY & REST DAYS`-sektion (4,0 sessioner/uge, 2,6 hviledage). Analytics viser den slet ikke. Hele kroppen, en tendens, et hul |

| Lad ligge | Hvorfor |
|---|---|
| Tonnage i kg | Dublerer `VolumeCard`. To kort der svarer "hvor meget har jeg lavet" i hver sin enhed er regel 12's fælde i UI-form |
| Top-lift delta, PR-optælling | Hører til én session. Som tendens er `topLiftName` meningsløs, og PR'er har `RecentPrsCard` |
| Varighed | Grænsetilfælde. Siger mere om dit liv end om din træning — en travl uge giver kortere sessioner uden at noget er galt |

De to bringer Whole Body fra tre kort til fem, jævnbyrdigt med Exercise, uden at flytte
`RecentPrsCard`. Det løser den ubalance ejeren selv pegede på.

**RPE-kortet** viser tre tal: andel på target, gennemsnitlig fortegnsbærende afvigelse, og
ændringen mod det lige så lange vindue før. Kun *deltaet* er farvet. Procenten er det ikke, og
det er bevidst: 40 % eksakt-match er normalt for en løfter der runder RPE til hele point, og en
rød farve ville påstå en standard tallet ikke bærer. En retning er en kendsgerning om denne
løfter; et niveau er en dom.

Dækning står som sin egen linje ("X af Y sæt bar en RPE") og kun når de to tal er forskellige.
Slås de sammen, læses et huller i logningen som dårlig udførelse — samme fejl AI-eksporten
allerede har rettet én gang.

**Frekvenskortet** regner per *dag der er gået*, ikke som gennemsnit over kalenderuger. Se
`TrainingFrequencyCalculator`: AI-eksporten beregner de samme to tal ved at gruppere i ISO-uger,
og måtte skrive en kommentar om at dens per-uge-linjer og dens gennemsnit endte med to
forskellige definitioner af en hviledag i samme sektion. Tæller man dage, findes den fælde ikke —
der er én nævner, det er de dage der faktisk er sket, og den igangværende uge kræver intet
særtilfælde. Under syv dage vises rå tal i stedet for en ugerate; 1 session på 2 dage *er*
aritmetisk 3,5/uge, og det er en ekstrapolation sat med samme skriftgrad som en måling.

**3. B6 — sessionslisten under `StrengthCard`. — BYGGET**

Følger perioden, som jeg hældede til. Ét kort, `Sessions`, direkte under kurven.

Én række per session med **den sessions topsæt** — nøjagtig det sæt hver prik på grafen ovenfor
er regnet ud fra. Ikke hvert eneste sæt: det er en anden og meget større skærm, og det ville
stoppe kortet fra at kunne læses som "tallene bag grafen".

Vinduet udledes i `OneRmTrendCalculator` sammen med scatterplottet, ikke i ViewModel'en. Det er
regel 12 gjort strukturel: `VolumeCard.getMaxX` og ViewModel'en beregnede hver sin højrekant, og
en hel måneds søjle holdt op med at tegne sig. To steder der beregner ét vindue er to steder der
kan være uenige.

På 1-års-visningen samler grafen sig til én prik per måned mens listen bliver på sessionsniveau.
Det er ikke en modsigelse — det er to granulariteter af samme vindue, og den fine er den der er
værd at liste. En test holder det fast så ingen "retter" listen til at matche antallet af prikker.

Listen er kappet ved 40 rækker; kortets header bærer det rigtige antal. Kortet er ét
`LazyColumn`-item, så alt i det komponeres på én gang — kappet er det der gør 1-års-opslaget
billigt uden at skjule hvor meget der er.

Som sidegevinst bliver AC5's fjerde store fil tractabel: tre sidefiler frem for 2.242 linjer — og
med en grund ud over oprydning, hvilket AC5 udtrykkeligt krævede.

### Efter ejerens gennemsyn, samme dag

Tre indvendinger, alle tre efterkommet.

**RPE- og Frequency-kortet skal øverst på Whole Body.** Begge siger noget om *hvordan* træningen
kørte, og begge er noget man kan gøre anderledes i morgen; readiness, balance og rekorder er
resultaterne under. Nederst behandlede dem som et appendiks til de kort de skal læses før.

**Banneret skal helt væk.** Gjort. Den ene kendsgerning det bar alene — hvor langt inde i
rotationen tallene rækker — står nu i heatmap-kortets egen undertekst som `Day 3 of 8`. Det er
ikke pynt: optællingen er *løbende*, så 4/16 på dag 2 er på pace og de samme 4/16 på dag 7 er
ikke, og intet andet på kortet skiller de to. Fire kort over de rækker det kvalificerede kunne
det ikke gøre det arbejde.

**Chromet fyldte en fjerdedel.** Målt mod tokens i koden, ikke aflæst på et screenshot:

| Element | Højde | Kilde |
|---|---|---|
| `CompactIndustrialTopBar` | 48 + 1 dp | `heightIn(min = 48.dp)`, `IconButton.size(48.dp)`, `HorizontalDivider(1.dp)` |
| `PrimaryTabRow` | 48 dp | M3 `PrimaryNavigationTabTokens.ContainerHeight`, kun tekst |
| Periodechips i `Surface` | 48 dp | `FilterChip` 32 dp + `padding(vertical = 8.dp)` |
| `LazyColumn` toppadding | 16 dp | `ScreenPadding` |
| `ScopeExerciseRow` | 48 dp | `heightIn(min = SecondaryActionHeight)` |

Skærm 2400 px / 2,75 = 873 dp; minus statusbjælke ~30 og `NavigationBar` 80 → **763 dp brugbart**.
Exercise-fanen havde **209 dp = 27 %** over det første kort. Ejeren talte det før jeg målte det.

Chippene var rækken der skulle skæres, og grunden er ikke kun højden: **topbarens undertekst var
periodevælgeren skrevet med ord.** "4 weeks" som chip og "W28–W32 · Jul 6–Aug 12" 50 dp derover er
ét faktum sagt to gange, og den anden gang kostede en fuldbredde-række. Perioden er nu én kontrol
i topbaren ved siden af AI-ikonet, og underteksten er blevet dens aflæsning i stedet for dens
dublet.

Første forsøg lagde perioden op i topbaren. Ejeren foreslog derefter en bedre form: **integrér
perioden i øvelsesvælgeren, og lad hele baren tilpasse sig efter om fanen er per øvelse eller hele
kroppen.** Det er den der står nu, og den løser to ting på én gang — den anden var at
øvelsesvælgeren scrollede væk, så hvilken øvelse kortene handlede om var en oplysning man skulle
scrolle tilbage efter.

`AnalyticsFilterBar`: perioden til venstre, øvelsen til højre, fastlåst under fanerne, og
øvelseshalvdelen findes kun på Exercise. Perioden holder sin plads på begge faner fordi den styrer
begge; **en kontrol der flytter sig når man swiper, læses som en anden kontrol**, så den der
overlever swipet er den der ikke må rykke sig.

| | Før | Efter |
|---|---|---|
| Exercise-fanen i ro | 209 dp (27 %) | **162 dp (21 %)** |
| Whole Body i ro | 209 dp (27 %) | **162 dp (21 %)** |
| Fastlåst — scroller aldrig væk | 145 dp (19 %) | **146 dp (19 %)** |
| Øvelsesvælgeren | scrollede væk | **fastlåst** |

Fastlåst højde er uændret, men den holder nu øvelsesvælgeren med. Havde de to rækker stået hver
for sig med vælgeren fastlåst, ville det have været 194 dp.

`$n exercises`-tællingen i rækken røg. Den passede da rækken havde én kontrol; nu har den to, og
karetten siger allerede at navnet er en vælger. Der hvor tallet faktisk er nyttigt er inde i arket,
som er det det beskriver.

Den grå søm mellem fanerne og øvelsesrækken er væk som sidegevinst: det var listens 16 dp
toppadding malet i `background` mellem to hvide rækker, og den læste som en samling frem for et
mellemrum.

`PeriodChipRow` og `ScopeExerciseRow` blev slettet frem for at stå tilbage. En død tvilling af en
levende kontrol er netop B3.

### Set på telefonen, og hvad det fangede

Ejeren bad om at få enheden kørt. Fire ting, hvoraf den værste var min:

**Sessions-kortet skrev rå float-støj.** `147.5622711181 6406` i e1RM-kolonnen, ombrudt over tre
linjer i en 60 dp-kolonne, så hver række blev tre gange for høj.

```kotlin
internal fun formatWeight(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
```

`v.toString()` er *rigtigt* for en logget pladevægt — en eksakt `Double` lige fra databasen. Det er
forkert for alt der har været igennem en `Float`: `147.56227f.toDouble()` er `147.56227111816406`,
og hvert ciffer blev skrevet. `raw1RM` er en `Float`.

Rettet lokalt frem for i `formatWeight`, hvis kontrakt er rigtig for sine andre kaldere:
`formatLiftedWeight` runder til to decimaler før den afleverer (så 1,25 kg-plader overlever), og
e1RM'en skrives med én decimal som det estimat den er — samme form som "150.0 kg" på grafen over.

**`formatWeight` er en latent fælde for enhver beregnet `Double`.** Ikke rørt her, men værd at
vide: den skriver fuld binær udfoldning for alt der ikke er et rundt tal fra databasen.

**Sessions-headeren lovede mere end kortet holdt.** "99" over 40 rækker. Den skriver "40 of 99" nu.

Form Gap, Volume, Readiness, Balance og Recent PRs blev efterset og var i orden.

---

## B10. "RPE adherence" var tre tal med ét navn — LØST 2026-08-12

Fundet mens B9's RPE-kort blev bygget, og det blokerede kortet: at bygge et fjerde tal oven på
tre uenige ville have støbt uenigheden fast.

`AiReportEngine` bar denne kommentar over sin egen `computeRpeAdherence`:

> SSOT for RPE adherence — EXACT-match semantics mirroring `AnalyticsCalculator` […] Consumed by
> BOTH the prompt and the CSV export so prompt / CSV / calculator can never diverge.

Den var falsk på begge akser, og havde været det siden B7.

| | `AnalyticsCalculator` (post-session) | `AiReportEngine` (prompt) | `AiExportViewModel` (CSV) |
|---|---|---|---|
| Udførte back-off-sæt | tæller med | **filtreret fra** (`!isAutoGenerated`) | **filtreret fra** |
| Target for sæt 2+ | back-off-RPE | **topsættets** | **topsættets** |

**At dele aritmetikken er ikke at dele definitionen.** Funktionen tager færdiglavede
`(faktisk, target)`-par, og hele uenigheden lå i hvordan parrene blev bygget. Det er præcis
regel 14: enumerér hver akse to definitioner er uenige om, ikke kun den der udløste arbejdet. B7
rettede kalkulatoren og efterlod de to andre.

Den anden akse er den værste af de to, og `backoffRpe`s egen dokumentation advarede allerede mod
den: *"measuring it against the top set's target instead reported the lifter as under plan for
following the plan."* Et topsæt på RPE 9 med to programmerede back-offs på RPE 7, alle tre udført
præcis som skrevet — eksporten scorede det til **0 % on-target** og afleverede det til en
sprogmodel som fakta.

**Rettet:** reglen bor nu ét sted, `ProgressionEngine.targetRpeForSet(strategy, topTarget,
setNumber)`, og alle tre kalder den. `AiReportEngine.resolveSetTargetRpe` tager `setNumber` som
parameter netop for at gøre det umuligt at glemme udefra. Typen og aritmetikken flyttede til
`domain/RpeAdherenceCalculator.kt`, så analytics-skærmen kan vise tallet uden at importere en
rapportgenerator.

**Ingen eksisterende test fangede nogen af de to akser.** De 25 tests på `AiReportEngine`
testede `computeRpeAdherence` med håndskrevne par — altså netop den halvdel der var rigtig. Tre
nye tests går gennem `generatePrompt` og læser den linje dokumentet faktisk indeholder.

Det er B5's lære igen, i en ny form: den svagest verificerede overflade holdt fundet, og den blev
fundet ved at læse *outputtet*, ikke ved at læse koden.

### Tre målefejl i træk, samme årsag

Værd at skrive ned, fordi mønsteret er tydeligere end hver enkelt fejl.

1. **54 mod 53 sæt** (B5-1, tilbagetrukket): sammenlignede en rækkes sum med et antal sæt, uden at
   vide at et sæt tælles i hver af sine primære muskler.
2. **"Fem af syv kort ignorerer vælgeren"**: greppede efter øvelses-navne *inde i* kort-komposablerne.
   Scopingen sker i ViewModel'ens flows.
3. **"Readiness er øvelses-scoped"**: et script scannede 90 linjer frem fra et `combine` og løb ind i
   `setupReadinessFlow`, en helt anden funktion.

Alle tre er tekstsøgning brugt hvor funktionen skulle have været læst. Vinduet i søgningen svarede
ikke til nogen grænse i koden. Tabellen ovenfor er den første i dette område der er lavet ved at læse
hver flow-funktion helt igennem — og filens egen kommentar (*"everything from Coach's Corner to Volume
obeys the exercise + period picker, the heatmap obeys neither"*) sagde det rigtige hele tiden, mens jeg
troede mere på mit eget grep.

**Regel: i denne kodebase er et grep en måde at finde en funktion på, ikke en måde at konkludere om
den på.** Særligt når svaret afhænger af hvad der sker *nedstrøms* for et `combine`.

---

## B11. En datovælger der er bygget færdig og ikke kan nås — LØST 2026-08-12

`WorkoutCalendarScreen.kt:342`. Hele `DatePickerDialog` findes: bekræft-knap, afvis-knap, og
udregningen der oversætter den valgte dato til en pagerside
(`PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, picked)`).

`showDatePicker` sættes til `false` tre steder — linje 344, 352 og 356. **Intet sted i kodebasen
sætter den til `true`**, så dialogen kan ikke åbnes.

Det er ikke død kode af samme slags som B3's tvillinger: der er ingen levende kopi den er en
dårligere udgave af. Det er en færdig funktion uden indgang — "hop til en dato" i en log der i dag
kun kan blades dag for dag.

To udveje, og de er ikke lige store:

- **Giv den en indgang.** Et tryk på datoen i DateStrip'en er det oplagte sted. Lille ændring.
- **Slet den.** Hvis at bladre er den tilsigtede måde at navigere på, er 17 linjer der lader som
  om noget andet er muligt, værre end ingenting.

Ejerens valg — det er en funktionsbeslutning, ikke oprydning. Fundet 2026-08-12 mens B9's rester
blev lukket; noteret her frem for i en besked, fordi et fund uden diskspor ikke findes for den
næste agent.

**Afgjort samme dag: den får en indgang. Bygget og set på telefonen.**

Indgangen er **et tryk på den dato man allerede står på** i DateStrip'en. Den gestus gjorde
ingenting før — den genvalgte den valgte dato og animerede pageren til den side den stod på — og
strip'en spænder kun ±45 dage, så "hop længere væk" er præcis det behov der ikke var dækket.

To fejl fulgte med, begge fordi koden aldrig var blevet kørt:

- **Dialogen åbnede på ingenting.** `rememberDatePickerState()` uden startværdi. Den forudfyldes
  nu med den dag man står på, så kalenderen åbner på den rigtige måned.
- **Tilbagevejen læste UTC-midnat i systemets tidszone.** `DatePicker` afleverer UTC-midnat for
  den valgte dag; læst i en zone bag UTC lander man på dagen før. På en dansk telefon (UTC+1/+2)
  stemmer det tilfældigvis, så fejlen ville være sluppet igennem her og været forkert for enhver
  vest for London.

**Sproget: rettet 2026-08-12, og hvor grænsen går blev målt frem for gættet.**

Dialogen er en platformskomponent der lokaliserer sig selv to gange over, og de to steder læser
hver sin ting — læst i Material3 1.4.0's kilder fra Gradle-cachen, ikke gættet:

| Hvad | Hvor det kommer fra |
|---|---|
| Kalendergitteret, månedsnavne, ugestart | `defaultLocale()` → `LocalConfiguration.current.locales[0]` |
| Titlen "Select date" | `getString(Strings.DatePickerTitle)` → `LocalContext.current.resources` |

Begge locals overskrives derfor. **Og de skal overskrives to gange:**

Første forsøg lagde kun én `CompositionLocalProvider` udenfor. Resultatet på skærmen: gitteret
blev engelsk ("August 2026", S M T W T F S, uge der starter søndag) mens titlen stadig sagde
"Vælg dato" og datolinjen "12. aug. 2026". **Halvt i hvert sprog, hvilket er værre end begge dele.**

Opdelingen siger præcis hvor grænsen ligger: `DatePickerDialog` åbner sit eget vindue, og den
komposition genudleverer selv `LocalContext` og `LocalConfiguration` — så en overskrivning udenfor
kan ikke nå noget dialogen *tegner*. Gitteret blev engelsk fordi **state'en** bygges udenfor, og
`rememberDatePickerState` afgør sin locale én gang ved konstruktion.

Altså begge: udenfor for state'en, indeni for alt der tegnes. Verificeret på skærmen i begge
forsøg — den første halve løsning ville have set korrekt ud i en kodegennemgang.

---

## Tjekket og rent

Skrevet ned så næste runde ikke bruger tid på det igen.

- **Hver eneste preference-nøgle har både en læser og en skriver.** Alle 13 gennemgået. AC9's fejl
  — en indstilling der skrev til et felt ingen læste — gentager sig ikke.
- **Ingen `TODO`, `FIXME`, `HACK` eller "ikke implementeret" nogen steder i `main`.** Nul træffere.
- **To ud af tre mistænkte `String.format` uden locale var falske positiver.** Kun B1 er ægte.
