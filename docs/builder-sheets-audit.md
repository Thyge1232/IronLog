# Builderens tre ark — UX-audit

Grundlag: fire screenshots fra brugerens telefon 2026-08-11 kl. 12:46 (lyst tema)
plus kildelæsning. Arkene er `ProgramPeriodizationSheet`,
`ProgressionStrategySheet` og `CustomProgressionBottomSheet` — alle tre i
`ProgramBuilderScreen.kt`.

Kun lyst tema er set. Alt hvad der afhænger af farve er derfor `[UMÅLT]` i mørkt.

## Fejl der kan afgøres i koden

### B1. Ugetallet i overskriften modsiger stepperen

`ProgramPeriodizationSheet` skriver overskriften fra `current`:

```kotlin
"Macro Cycle Week ${current.currentWeek} · Block Week ${current.weekInBlock}/${current.blockType.maxWeeks}"
```

mens stepperen og forhåndsvisningen kører på den lokale `week`. I det øjeblik man
trykker `+` står der "Block Week 2/3" øverst og "WEEK 3 PREVIEW" nedenunder. To
ugetal på samme skærm der peger hver sin vej.

Præcis samme fejltype som rotationsstepperen på forsiden (fed 3 under en titel
der sagde 8), rettet i `bf36c0c`. Overskriften skal følge `week` og
`selectedBlockType`, ikke `current` — ellers beskriver den den tilstand man er
ved at forlade.

### ~~B2. Nederste række ligger under fodfeltet når arket åbner~~ — FEJLDIAGNOSE

**Trukket tilbage under implementeringen.** Påstanden var at fodfeltet dækkede
indhold og at der manglede clearance-padding. Det er forkert: fodfeltet er en
søskende-`Surface` *under* den scrollende `Column`, og kolonnen har
`weight(1f, fill = false)`. Fodfeltet tager altså sin egen plads og dækker
ingenting.

Den halvt afskårne "Backoffs"-række på screenshot 1 er scroll-viewportens
underkant — normal opførsel, og i praksis en brugbar indikation af at der er
mere. Jeg læste et symptom på et billede og gættede mekanismen i stedet for at
læse layoutet først.

Det der *faktisk* gør arket kortere er B4: kortet der ryger, sparer omkring en
kortlængde, og indholdet kan derefter være kort nok til slet ikke at skulle
scrolles. Det afgøres på et screenshot, ikke her.

Beholdt fra rettelsen: 24dp bundpadding, så sidste række ikke ligger klods op ad
viewportens kant når man *har* scrollet til bunds. Hygiejne, ikke en fejlrettelse.

### B3. "1 backoffs @ -15%"

```kotlin
"${previewConfig.backoffSets} backoffs @ −${((1 - previewConfig.backoffPercent) * 100).roundToInt()}%"
```

Ingen entalsform. Ved INT uge 2 giver blokken præcis ét backoff-sæt, så den
tilstand brugeren rent faktisk er i, er den forkerte. Samme mønster findes i
`Strategy Preview` på Custom-arket ("Backoffs 1 × 3").

### B4. "PROGRESSION MODEL" er et kort uden indhold

Kortet er en `IndustrialSectionCard` — samme komponent og samme visuelle vægt som
det interaktive "Block Type"-kort ovenfor — og indeholder en overskrift og
sætningen "Override per exercise in its row menu." Der er ingen kontrol i det.

`progressionScheme` holdes i `remember`, sendes videre til `onSave(...)` og bliver
aldrig tildelt undervejs. Kortet er resterne af en vælger der er fjernet. Det
inviterer til et tryk der ikke sker noget ved, og det gør arket en kortlængde
længere end det behøver — hvilket er det der skubber B2's række ned under
fodfeltet.

### B4b. Feltet er ikke dødt — det er en konstant der sendes til en sprogmodel

**Åbent. Kræver en beslutning, ikke en rettelse.**

Derfor er B4 en degradering og ikke en sletning: `progressionScheme` læses
stadig. `AiExportViewModel.kt:600` sender det videre som `scheme`, og
`AiReportEngine.kt:239` trykker det i prompten som `- Scheme: …`.
`WorkoutSessionViewModel.kt:921` falder tilbage til strengen `"RPE-based"`.

Da intet i appen kan tildele feltet, fortæller **hvert** program modellen det
samme, uanset hvad dets øvelser faktisk kører. Det er samme klasse fejl som A1–A6
i `ai-export-audit.md`: en påstand i prompten der er formateret som en kendsgerning
og ikke er udledt af data. Regel 15 — den overflade ingen kigger på.

Tre veje, og valget er brugerens:

1. **Udled det** af øvelsernes faktiske `progression_preset`-fordeling. Sandest,
   dyrest, og skal afgøre hvad et blandet program hedder.
2. **Fjern `- Scheme:`-linjen** fra exporten. Billigst, og fjerner en usandhed
   frem for at erstatte den med en sandhed.
3. **Genindsæt vælgeren** i arket. Gør kortet ægte igen, men lader løfteren
   erklære noget appen selv kan se — og de to kan så være uenige.

Min anbefaling er 2 nu og 1 senere: linjen bærer i dag ingen information, så at
slette den koster ingenting og stopper blødningen med det samme.

**Rettet 2026-08-11 efter vej 2 — og feltet røg med.** Ikke kun
`- Scheme:`-linjen: `ActiveProgramContext.scheme` er væk, det samme er
`AiExportViewModel`s tildeling og de to testkonstruktioner. At beholde feltet og
kun droppe linjen ville have efterladt næste læser en plausibel kilde at koble op
igen. Den ærlige udmelding er at appen i dag ikke *kender* et scheme på
programniveau.

Åbent ved siden af: `WorkoutSessionViewModel.kt:323/921` har stadig et
`progressionScheme`-felt med samme `"RPE-based"`-fallback. Det sættes og læses
aldrig — dødt, ikke forkert. Deres fil; ikke rørt.

## Systematisk

### B5. Al brødtekst på arkene er sat i en talfont

`labelSmall` er `DataFontFamily` (JetBrains Mono), 11sp, `fontFeatureSettings =
"tnum"`, `letterSpacing = 0.5.sp`. Det er en stil bygget til at rette cifre op i
kolonner — tabularfigurer og ekstra bogstavafstand gør præcis det.

Hver eneste beskrivelse på de tre ark bruger den:

- "Follows block RPE & backoff. Rewrites when the block changes."
- "Flat working sets at cell RPE, no backoffs."
- "No auto-progression. You set every value; weights never auto-update."
- "Override per exercise in its row menu."
- "100% = standard block volume"

Det er prosa. Monospace koster læsehastighed på sætninger, og `tnum` gør intet
for tekst uden tal. Tallene på de samme ark — 8.5, 105%, −15% — har derimod god
grund til at være mono, og de er det allerede via `titleMedium`/`bodySmall` med
eksplicit `DataFontFamily`.

Det er ikke et ark-problem; det er et token-problem, og det rammer hele appen.
Bør afgøres med den anden agent, da `labelSmall` bruges overalt.

### B6. Tre ark, tre måder at komme ud på

| Ark | Afslut | Hvornår gælder valget |
|---|---|---|
| Edit Training Block | CANCEL / APPLY BLOCK | ved APPLY |
| Progression Strategy | ✕ øverst til højre | ved tryk på rækken, straks |
| Custom Progression | CANCEL / APPLY STRATEGY | ved APPLY |

Man går fra Progression Strategy til Custom med ét tryk, altså fra "tryk = gjort"
til "tryk, så APPLY" uden noget der markerer skiftet. Og Progression Strategy er
det eneste ark uden fodfelt, hvilket er hvorfor det er det eneste med et ✕.

### B7. To stepper-idiomer i samme funktion

Forsidens rotationsstepper er kompakte 48dp ikonknapper på linje med værdien.
Arkenes steppere (`IndustrialStepperCard` og Custom-arkets par) er store mørke
plader stablet under værdien.

På "Edit Training Block" er de to mørke plader de tungeste elementer på skærmen —
tungere end APPLY BLOCK, som er den primære handling. `[UMÅLT]` i pixels, men
retningen er tydelig på screenshottet: de er store, mættede og øverst i
læserækkefølgen.

## Mindre

- **Arkets titel scroller væk.** "Edit Training Block" ligger inde i den
  scrollende `Column`, så på screenshot 2 er kun undertitlen tilbage. Arket
  mister sit navn mens man arbejder i det.
- **Backoff Intensity-chipsene er klippet i begge ender.** Den venstre delvise
  chip er ulæselig, og −10% fader ud til højre. Fade-kanterne siger at der er
  mere, men den valgte værdi ligger helt ude ved højre kant.
- **`Strategy Preview` farver de to tal forskelligt.** "Top Set 1 × 3" er blå,
  "Backoffs 1 × 3" er sort, uden at forskellen betyder noget. Og "1 × 3" står to
  gange med to betydninger.
- **Forhåndsvisningen siger "−15% load", ikke kilo.** Builderens
  `BackoffSetsInfoDialog` regner det faktiske tal ud via
  `ProgressionEngine.calculatePreviewBackoffs`. Samme motor kunne give tallet her,
  hvor valget faktisk træffes.
- **Den valgte strategirække mister sit hierarki.** Umarkerede rækker har sort
  titel over grå beskrivelse; den markerede sætter begge i
  `onPrimaryContainer`, så titel og brødtekst får samme farve.
- **"HIT (RPE 9 + Backoffs) — 2 backoffs at −15%"** er en hårdkodet streng.
  `[UVERIFICERET]` om den matcher presettets faktiske værdier; skal læses mod
  `ProgressionEngine`, ikke antages.

## Udbedringsplan

Tre puljer. De er skåret efter *hvad der skal til for at lukke dem*, ikke efter
hvor de står på skærmen: pulje 1 kræver ingen beslutninger og ingen
koordinering, pulje 2 kræver billeder, pulje 3 kræver at nogen vælger.

### Rækkefølgen er ikke vilkårlig

B5 (`labelSmall` er mono) er den eneste der kan tvinge de andre om igen, og det
afhænger af hvordan den løses:

- **Ved tokenet** — `labelSmall.fontFamily` ændres i `Theme.kt`. Nul kaldsteder
  røres, men *alle* `labelSmall` i appen mister mono og `tnum`, inklusive dem der
  har god grund til at have det: "73 sets · 2 off", "5 training + 3 rest",
  muskelkoderne "BCK 9/14" på logskærmen. Billigt at skrive, bredt at ramme.
- **Ved kaldstederne** — prosa flyttes til en proportional stil, tal bliver
  hvor de er. Rigtigere, men rører mange filer, også den anden agents.

Ingen af de to rører noget i pulje 1: dér ændres strengenes *indhold* og
layoutets *mål*, ikke deres typografi. Pulje 1 kan derfor køre nu uden risiko
for dobbeltarbejde, uanset hvad B5 ender med. Pulje 2's punkt om
`Strategy Preview` rører derimod farve og vægt og bør vente på B5.

### Pulje 1 — de fire kodefejl

Alle i `ProgramBuilderScreen.kt`, alle afgjort i kilden, ingen designvalg.

1. **B1** — overskriften i `ProgramPeriodizationSheet` skal læse `week` og
   `selectedBlockType` i stedet for `current`. Så følger "Block Week 3/3"
   forhåndsvisningen i stedet for at beskrive den tilstand man forlader.
2. **B4** — slet "PROGRESSION MODEL"-kortet. `progressionScheme` bliver liggende
   i state og sendes uændret videre til `onSave`, så den gemte værdi bevares.
   **Tjek først** at ingen anden læser feltet forventeligt; er der én, er det et
   fund, ikke en sletning.
3. **B2** — bundpadding på den scrollende `Column` svarende til fodfeltets højde.
   **Skal rettes for sig,** selvom pulje 1's punkt 2 gør arket kortere: et kort
   mindre flytter grænsen, den fjerner den ikke. Et ark med to dage mere
   afkorter igen.
4. **B3** — entalsform begge steder: blok-forhåndsvisningen og
   `Strategy Preview`.

*Lukkes af:* build + testkørsel, og ét screenshot hvor arket er åbnet og ugen
trykket ét trin op — det viser B1, B2 og B3 på én gang.

### Pulje 2 — de fem mindre

5. Arkets titel skal blive stående når indholdet scroller.
6. `Backoff Intensity` må ikke stå med en halv, ulæselig chip i venstre kant ved
   åbning.
7. `Strategy Preview`: én farveregel for begge tal, og rigtige kilo frem for
   "−15% load" — `ProgressionEngine.calculatePreviewBackoffs` regner det allerede
   ud til `BackoffSetsInfoDialog`. **Afventer B5.**
8. Den markerede strategirække skal beholde forskellen mellem titel og
   beskrivelse.
9. Læs "2 backoffs at −15%" mod `ProgressionEngine` og ret strengen hvis den
   lyver. Kan ende som ingenting.

*Lukkes af:* screenshots af Progression Strategy og Custom Progression, begge
temaer for punkt 7 og 8.

### Pulje 2 — resultat

To rettelser, tre punkter der opløste sig ved at læse koden eller ved at måle.
Fundraten i denne pulje var altså 2/5, og det er værd at bemærke hvorfor: fire af
de fem kom fra at læse et screenshot. Symptomet var i alle tilfælde ægte —
mekanismen bag var gættet.

**Rettet**

- **Punkt 5 — titlen scroller væk.** Reel i `CustomProgressionBottomSheet`, hvor
  "Custom Progression" og øvelsesnavnet lå inde i den scrollende `Column`.
  Flyttet udenfor. Ikke synlig på denne telefon ved normal skriftstørrelse, hvor
  arket passer — den viser sig først når typen vokser eller skærmen er mindre,
  hvilket er præcis når det betyder noget at vide hvilken øvelse man omskriver.
  Moot i `ProgramPeriodizationSheet`, som efter B4 slet ikke scroller længere.
- **Punkt 7 — rigtige kilo i `Strategy Preview`.** Backoff-rækken skrev
  "−15% load". Procenten står allerede på den valgte chip få rækker længere oppe,
  så det felt brugte sin ene plads på at gentage noget. Nu
  `≈ 116,9 kg`, regnet af `ProgressionEngine.calculatePreviewBackoffs` — samme
  kald som `BackoffSetsInfoDialog`, så forhåndsvisningen ikke kan drive fra det
  sessionen bygger. Falder tilbage til procenten når der ingen topvægt er, for så
  har motoren intet at skalere fra.

**Ikke rettet — og hvorfor**

- **Punkt 6 — chips klippet i begge ender.** Ikke en fejl. Rækken *centrerer*
  bevidst den valgte chip via en `LaunchedEffect` med `scrollTo`, og den har
  fade-kanter som affordance. Den halve chip til venstre er den mekanisme i
  arbejde. Samme fejltype som B2: jeg læste et symptom og gættede årsagen.
- **Punkt 8 — den markerede rækkes hierarki.** Målt frem for skrevet.
  `onPrimaryContainer` ved alpha 0,75 over `primaryContainer` giver **3,48:1 i
  lyst** og 5,33:1 i mørkt. Under 4,5:1 for tekst i det ene tema — rettelsen
  ville selv have været en fejl der kun findes i ét tema. M3 har ingen
  `onPrimaryContainerVariant`, og hierarkiet overlever i forvejen via størrelse
  (`bodyLarge` mod `labelSmall`) og vægt (Bold mod Medium). Står som den er.
- **Punkt 9 — "2 backoffs at −15%".** Sand. `createHitStandardJson` sætter
  `targetRpe = 9.0f`, `backoffSetCount = 2`, `backoffPercentage = 0.85f`.
  `createStraightSetsJson` matcher tilsvarende sin egen beskrivelse
  (`backoffSetCount = 0`, RPE fra cellen). Intet at rette.

### Pulje 3 — resultat

Alle tre valgt af brugeren. To blev billigere end planen antog, én krævede ingen
kode, og to selvforskyldte fejl undervejs er værd at have på skrift.

- **B5** — `bodySmall` var slet ikke defineret i `Theme.kt`, så ni kaldsteder
  rendererede i M3's egen default-familie: hverken Inter eller JetBrains Mono.
  Det var også *hvorfor* prosa blev ved med at ende i talfonten — under
  `bodyMedium` fandtes ingen proportional stil, så valget stod mellem 14sp Inter
  og 11sp mono. Nu defineret som Inter 12sp. Fem prosasteder flyttet over i
  builderen og dens ark; tallene bliver hvor de er.
- **B6** — ingen kodeændring. Reglen "skriver arket noget der er svært at få
  tilbage, har det et fodfelt" var **allerede overholdt**: Edit Training Block
  omskriver hver Block Sync-øvelse, Custom Progression omskriver håndindstillede
  værdier, og Progression Strategy skriver kun ting der kan genskabes ved at
  vælge presettet igen — dens ene uigenkaldelige tilfælde, at forlade CUSTOM, er
  vogtet af overskrivnings-dialogen. Reglen var fulgt, den var aldrig formuleret.
- **B7** — `IndustrialStepperCard` bruges kun tre steder, alle i mine to ark, så
  idiomet er rettet i komponenten frem for på kaldstederne.

**To fejl jeg selv indførte, begge af samme slags.**

Først fjernede jeg de fyldte plader fra ±-knapperne uden at bemærke at fyldet
var det der gav dem bredde: de ankom med `weight(1f)` fra en fuldbredde-række, og
uden begge dele krympede trykfeltet til ikonets 24dp. Kommentaren jeg skrev
samtidig påstod at trykfeltet var uændret. Rettet til `size(48.dp)`.

Dernæst lagde jeg etiket, værdi og knapper på én linje, hvilket læser fint i
fuld bredde og brækker i halv: to af de tre kaldsteder er Reps/Backoffs-parret
der står side om side, hvor etiketten fik det der overlevede 48 + 36 + 48dp og
blev til "Rep / s" og "Bac / kof / fs". Set på brugerens screenshot. Etiketten
har nu sin egen linje.

Begge gange fjernede jeg noget uden at spørge hvad det ellers bar, og begge gange
generaliserede jeg fra ét kaldsted til tre. Det er samme fejl som B2 og punkt 6,
bare med mig i rollen som den der laver symptomet i stedet for den der læser det.

### Pulje 3 — beslutningerne der blev truffet

10. **B5** — de to veje ovenfor. Fælles med den anden agent, da `labelSmall`
    bruges i hele appen.
11. **B6** — ét afslutningsmønster for de tre ark. Enten anvender alle straks,
    eller alle kræver APPLY. Det nuværende skifter model midt i ét flow.
12. **B7** — ét stepper-idiom. Forsidens kompakte knapper eller arkenes plader,
    ikke begge.

## Det der virker

Den markerede tilstand er ét mønster hele vejen igennem — blå tone plus flueben —
og den bruges ens på Block Type, Target RPE, Backoff Intensity og strategirækkerne.
Den deaktiverede `−` på Backoffs er tydeligt deaktiveret uden at forsvinde.
Overskrivnings-dialogen når man forlader CUSTOM beskytter noget der ellers ville
gå tabt uden varsel.
