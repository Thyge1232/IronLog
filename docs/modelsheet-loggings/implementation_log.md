# Implementeringslog — logskærmens modal sheets

Én post pr. behandlet ID, også for dem der fravælges.

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S1)

- **Handoff-fil:** `docs/modelsheet-loggings/handoffs/modelsheet-loggings-handoff.md` (v1)
- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN (mørkt tema)`
- **Severity:** Major
- **Problem:** Titel, destinationsdato og programnavn lå alle inde i én `verticalScroll`, så de
  scrollede væk sammen med indholdet. Dagnavnene er ikke unikke — "Push" og "Legs" optræder hver
  under tre programmer — så en række uden sin programoverskrift er ikke til at skelne.
- **Ændring:** Headeren flyttet ud af scrollen; listen er nu en `LazyColumn` med `stickyHeader` pr.
  program. Divideren er blevet et `item`, så rækkefølgen er uændret.
- **Fravalgt:** at gøre programnavnet til en del af hver række ("PUSH PULL LEGS · Push"). Det ville
  gentage det samme på hver linje for at løse et problem der kun findes ved scroll, og gøre rækken
  to linjer høj.
- **Genbrug frem for opfindelse:** `CopyHistoryBottomSheet` løste allerede samme problem med
  `stickyHeader` på samme skærm. Mønstret er kopieret derfra, ikke fundet på.
- **Verifikation på enheden:** `sheets-templates-scrollet-moerk-efter-fase1.png` — scrollet til
  femte program viser samtidig "Import from Templates", "Adds the selected day to Fri, Aug 14" og
  den pinnede "FULL BODY" med en række glidende ind under den. AC1, AC2 og AC3 opfyldt.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S3)

- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN`
- **Severity:** Minor
- **Problem:** `Text("Copy from")` stod under titlen "Copy from History" og gentog den kortere.
- **Ændring:** Linjen slettet, afstanden bevaret som `Spacer(20.dp)` — 4 dp top + 16 dp bottom fra
  den gamle padding, så intet andet flytter sig.
- **Verifikation:** `sheets-history-kollapset-moerk-efter-fase1.png` — titlen går direkte til
  "This Week"-headeren.
- **Bemærkning til QA:** UI-dumpet viser IKKE "This Week", selv om den står på skærmen. Pinnede
  sticky headers dukker ikke pålideligt op som tekstnoder i `uiautomator dump`. Læs den på
  billedet; dumpet er ikke bevis for fravær her.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S4)

- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN (mørkt tema)`
- **Severity:** Minor i handoffen — **to fejl da den blev målt**, ikke én
- **Problem 1, som specificeret:** `horizontalFadeEdges` er bogstaveligt
  `scrollAwareFadeEdges(canScrollLeft = true, canScrollRight = true)`, så venstre kant fadede ved
  scrollposition 0, hvor der intet er at scrolle til.
- **Problem 2, fundet under målingen:** faden blandede mod `surface`, mens rækkens egen flade er
  `surfaceVariant`. Kanten tonede altså mod en farve der ikke er der.
- **Målt før (ejerens JPG, mørkt):** x=2 `#1A1A1A`, x=25 `#1D1D1D`, x=50 `#1E2D40` (den valgte chip
  vasket ud), x=540 `#262626`. Lyst: x=2 `#FDFDFD` mod x=540 `#F3F4F6`.
- **Målt efter (PNG fra enheden, mørkt):** `#262626` ved x=2, 10, 25, 50, 90 og 540 — ensfarvet.
  Den valgte "Back"-chip måler `#1E3A5F` ved både x=50 og x=90, altså uvasket.
- **Kontrolleret at affordancen ikke forsvandt:** højre kant fader stadig — chip-konturerne dæmpes
  progressivt `#959CA7` → `#8A909A` → `#757A81` → `#64676E` ind mod x=1079.
- **Udstyrsrækken er IKKE ændret.** Den blev probet først: `#FFFFFF` / `#1A1A1A` i begge ender,
  altså ligger den virkelig på `surface`, og dens `surface`-fade er korrekt. Kun muskelrækken var
  forkert.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S5)

- **Status:** `IMPLEMENTED` — dækket af tests, ikke af et billede
- **Severity:** Minor
- **Problem:** Uge-inddelingen læste `LocalDate.now()` inde i `remember(sessions)` og frøs derfor
  for arkets levetid.
- **Ændring:** Udtrukket til `groupSessionsByRecency(sessions, today)` — en ren funktion med
  `today` som parameter, efter samme mønster som `OneRmTrendCalculator` bruger for sin `today`.
  Kaldet er nu `remember(sessions, today)`.
- **Hvad det løser og hvad det ikke gør:** enhver rekomposition efter midnat giver nu rigtig
  inddeling. Det tvinger ikke en rekomposition ved midnat — et ark der ligger helt urørt åbent hen
  over døgnskiftet viser stadig det gamle. Sagt højt frem for at lade "fixed" dække over det.
- **Tests:** fem i `CopyHistoryGroupingTest` — mandagsgrænsen fra begge sider, grænsen mellem
  Last Week og Older, samme session der flytter sektion når `today` gør, rækkefølgen, og tom liste.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
Gemt i: `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryGroupingTest.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S6)

- **Status:** `IMPLEMENTED — VERIFICERET VED AT INTET FLYTTEDE SIG`
- **Severity:** Info
- **Problem:** `tonalElevation` sat tre steder på `Surface`-elementer med eksplicit ikke-`surface`
  farve. M3 lægger kun sit tonale overlay på når farven ER `surface`, så parameteren gjorde intet.
- **Fjernet:** `CopyHistoryBottomSheet` sektionsheader (1 dp) og dagtype-chip (1 dp),
  `QuickExercisePickerSheet` muskelrækkens `Surface` (2 dp).
- **Verifikation, og den er omvendt af de andre:** kriteriet er at tallet IKKE ændrer sig.
  Sektionsbåndet målte `#F3F4F6` før fjernelsen og skal måle det samme efter. Havde det ændret sig,
  var overlayet aktivt og fjernelsen forkert.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S2)

- **Status:** `IMPLEMENTED` — bygget, ikke set på en skærm endnu
- **Severity:** Medium
- **Problem:** Copy from History havde `heightIn(max = 400.dp)` på sin liste og scrollede indeni;
  Templates scrollede hele arket. To modeller på samme skærm, samme gestus.
- **Ejerbeslutning:** **fuldhøjt ark, som Templates.** Fravalgt: den faste rude (som holdt
  datostrimlen synlig bag arket), og at lade de to være bevidst forskellige.
- **Ændring:** `heightIn(max = 400.dp)` fjernet fra `LazyColumn`.
- **Fravalgt i selve implementeringen: `Modifier.weight(1f)`.** Det ville tvinge listen til at tage
  al resterende plads og dermed åbne et halvtomt ark for en løfter med to sessioner i historikken.
  Uden både cap og weight vokser listen med sit indhold op til arkets egen grænse — kort indhold
  giver et kort ark, langt indhold et højt. Det er den adfærd Templates allerede har, hvilket er
  hele pointen med at ensrette dem.
- **Verifikation:** 673 tests grønne, `assembleDebug` SUCCESS. Installeret og set på enheden
  2026-08-13 13:15: arkets titel flyttede fra y=1005 til **y=249**, og alle seks sessioner er
  synlige uden scroll.
- **Bivirkning værd at kende:** ruden skjulte ikke bare rækker, den skjulte **hele "Older"-
  sektionen**, som stod som "aldrig set" i handoffens state-gaps. Den har ligget i koden på
  `:130` hele tiden. En højdegrænse på en liste kan skjule en sektion, ikke bare halen af en.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`

---

## [2026-08-13] - Ejerønsker uden for handoffen: `modelsheet-loggings` (#O1, #O2, #O3)

Tre direkte ønsker fra ejeren, ikke fund fra en audit. Skrevet her fordi de ændrer skærmen lige så
meget som et ID gør, og fordi den næste agent ellers vil læse dem som uforklarede afvigelser.

**Acceptkriterierne står i `owner_decisions.md`, ikke her.** `ux-qa` læser denne log sidst og med
vilje — som builderens ræsonnement, ikke som spec. En O-dom der hviler på afsnittene herunder, ville
kontrollere om jeg var konsekvent, ikke om jeg havde ret. Evidensfilerne er registreret i
`review-evidence.md` under "Fase 3".

### O1 — udstyr skal ikke stå med caps

`QuickExercisePickerSheet` skrev `equip.name.replace("_", " ")` i øvelsesrækken, altså enum-konstanten
som den står i koden: "MACHINE", "BARBELL". Filter-chippen for samme værdi tre rækker over skrev
"Machine". Samme ord, to kasser, på én skærm.

Begge går nu gennem `EquipmentType.displayLabel()`. Fravalgt: at rette kun rækken — de to ville
kunne drifte igen næste gang nogen rører den ene.

**Ikke rørt:** tomlistens `"No ${...lowercase()} exercises in this group"`. Den står midt i en
sætning, hvor små bogstaver er korrekt engelsk. `displayLabel()` ville give "No Barbell exercises".

Verificeret: `Machine`, `Barbell`, `Cable` i dumpet, ingen versaler.

### O2 — dagtypen under datoen: maks syv tegn

Strimlen viste "LOWER 2 - HI…" og "UPPER 2 - VO…", breddebestemt. Nu "LOWER 2…" og "UPPER 2…".

**Det er ikke `take(5)` der kommer tilbage.** LX18 fjernede netop en `take(5)` fordi den klippede
lydløst og gjorde `Ellipsis` til død kode. Her følges de syv tegn af et synligt "…" når de har
klippet noget, og `maxLines` + `Ellipsis` bliver stående til den smallere sag hvor otte glyffer
alligevel ikke er plads til.

Syv rammer godt på ejerens data: "UPPER 2 - VOLUME" bliver til "UPPER 2…", altså den halvdel der
identificerer dagen. Det er held, ikke design — hedder en dagtype "LOWER/UPPER SPLIT A", er de syv
tegn ikke nødvendigvis den informative del.

Logikken ligger i `capDayTypeLabel()` med fem tests frem for tre linjer inde i composablen, fordi
netop denne linje har været forkert før. Testen med "FULLBODY" er den vigtigste: otte tegn, ét over
grænsen — præcis den sag der slap igennem sidst.

**Læsningen af "maks 7 tegn":** syv tegn INDHOLD, plus afkortningstegnet som ottende glyf. Alternativet
— seks tegn plus "…" for at ramme syv i alt — ville koste blok-nummeret ("UPPER…" i stedet for
"UPPER 2…"). Valget er skrevet ned og pinnet i en test, så en anden læsning bliver en bevidst ændring.

### O3 — datoen ud af topbaren

`IronLogScaffold` skrev "TODAY · Thu, Aug 13 · UPPER 3 - SPEED". Nu "TODAY · UPPER 3 - SPEED", og
på en anden dag bare "LOWER 2 - HINGE". `TOP_BAR_DATE`-formatteren er væk med sin sidste bruger.

**Der ligger en risiko her, og den er ejerens at bære — men den skal være set.** Kommentaren LX3 på
samme sted siger hvorfor datoen kom: datostrimlen kollapser når en øvelse foldes ud, så topbaren kan
være det eneste på skærmen der siger hvilken dag der logges i, og at logge i den forkerte dag kan
appen ikke fortryde.

Det der overlever er "TODAY": til stede i dag, fraværende alle andre dage. Fravær er en stillere
advarsel end en dato. **Fjern derfor ikke også "TODAY"-præfikset**, og hvis fejl-dag-hændelsen
nogensinde indtræffer, er det denne linje der skal ses på først.

Verificeret i begge tilstande: i dag "Intensification · Wk 2 / TODAY · UPPER 3 - SPEED", på
11. august "Intensification · Wk 2 / LOWER 2 - HINGE".

Topbarens dagtype er **ikke** cappet til syv. O2 gjaldt teksten under datoen i strimlen; topbaren
har plads og viser hele navnet.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/DateStrip.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`
Gemt i: `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/DayTypeLabelTest.kt`

---

## [2026-08-13] - FIX efter QA runde 1: `modelsheet-loggings` (#S1-fix, #O3-fix)

QA fandt fem forskelle. Tre var builderens. De to sidste er reviewer-arbejde og står i handoff v3
(AC5) og som en åben anmodning om ét lyst billede.

### S1-fix — `stickyHeader` var nøglet på et navn der ikke er unikt

**QA's fund, efterprøvet fra disk før det blev rettet.** `ProgramTemplate` (`ProgramDomain.kt:13-28`)
har `id` som primærnøgle og `name` som en bar `val name: String`. Der er intet unikt indeks på navnet
— hverken i entiteten eller andetsteds i `data/local` — og intet i program-builderen validerer det.
To programmer med samme navn ville derfor give to sticky headers med samme nøgle, og Compose kaster
`Key "…" was already used` når den ene scroller ind under den anden.

**Nøglen kom med denne runde.** Før S1 fandtes der ingen `LazyColumn` her, kun en `Column` med
`verticalScroll` — så det er en fejl jeg har indført, ikke en jeg har arvet.

Nu `key = "program-${program.id}"`. Præfikset er ikke pynt: `items(days)` og divideren står uden
nøgler i dag, men får de nøgler senere, ville en dags `id` og et programs `id` være to `Long`s fra
hver sin tabel, der kolliderer på samme værdi.

**Ejerens seks programmer har forskellige navne i dag**, så tilstanden kunne først opstå ved en
duplikering. Det gør fundet lettere at overse, ikke mindre rigtigt.

### O3-fix — den døde import

`IronLogScaffold.kt:80` importerede stadig `java.time.format.DateTimeFormatter` efter at
`TOP_BAR_DATE` — dens sidste bruger — blev slettet i O3. Fjernet. Kotlin advarer ikke om ubrugte
imports som fejl, så den ville være blevet stående.

### Tredje forskel: docs var utracket

`owner_decisions.md` og de fire dumps lå utracket i arbejdstræet, mens koden for O1–O3 var
committet. Den næste der klonede grenen, ville have fundet tre uforklarede ændringer uden
acceptkriterier og uden bevis. Committet i samme ombæring som denne log.

### Ikke rettet, med vilje

QA's note om den højre fade — brøkbaseret 0,08 × 1080 ≈ 86 px, som vasker den yderste chips etiket
fra 5,96:1 til 2,67:1 i mørkt og 9,37:1 til 2,73:1 i lyst — er **ikke** en regression fra denne
runde: før gjaldt samme fade plus den forkerte blandingsfarve, så tilstanden er bedre end den var.
LX20 tilføjede netop en `fadeWidth`-parameter for at kunne rette den slags, og den bruges ikke her.
Det er et ID til næste handoff, ikke en rettelse smuglet ind under en QA-fix.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`

---

## Verifikation for hele runden

- **Build:** `testDebugUnitTest installDebug` SUCCESS. **678 tests, 0 failures, 0 errors**, talt i
  `app/build/test-results/` (44 XML-filer, `tests`-attributterne lagt sammen). `docs/baseline.md`
  opdateret i samme ombæring.

  Tallet stod på **673** her indtil 14:12 — det var korrekt efter S5 og forkert efter O2, som lagde
  `DayTypeLabelTest`'s fem til. Rettet ved at tælle på disk frem for at huske. Baseline havde 678
  hele tiden; det var denne linje der var bagud, og det er præcis den drift `docs/baseline.md` blev
  oprettet for at fange.
- **Enheden:** bygget og installeret fra `C:\IronLog\modelsheet-loggings` på
  `agents/modelsheet-loggings`. Ingen skrivninger til ejerens data: arkene blev åbnet og scrollet,
  aldrig bekræftet. En dato-vælger blev åbnet ved et fejltryk og lukket med Cancel.
- **Kun mørkt tema.** Appens `theme_mode` står på `DARK` i dens egen datastore, så `cmd uimode`
  kan ikke længere fremkalde lyst tema — det kunne den i morges. Lyse efter-billeder kræver at
  ejerens temaindstilling ændres, og det er ikke gjort. Se handoffens åbne punkt.
