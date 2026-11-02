# Delrapport C — Program: liste, builder, progression/periodisering, Volume Cockpit

Startcommit: `b6c8c9c8` (gren `redesign`). Kun læsning; ingen Gradle. Alle stier under `app/src/main/java/com/example/mymenuapp/` medmindre andet står. Goldens under `app/src/test/screenshots/`.

Skills: `ui-measure` læst fra disk (`.agents/skills/ui-measure/SKILL.md`) og brugt via `uimeasure.py`; fravalgt `ux-review`/`ux-qa` (skriver handoff/QA-filer, i strid med "kun egen delrapport"), `verificer-paastand` (ingen ekstern påstand at efterprøve).

Åbnet: alle 41 C-tilstande i begge temaer (82 PNG; `volume-cockpit-fit-*-large-font` og `volume-cockpit-light-large-font` findes kun i de varianter, der står i navnet). Lys og mørk er set side om side i sammensatte billeder; målinger er taget på de originale PNG'er.

---

## 1. Områdeafsnit (§4 C)

**Programliste.** Listen er rolig og læsbar: ét kort pr. program, aktivt program øverst med `Active`-pille og primær `Continue`, øvrige med sekundær `Activate`, menu med `Edit program · Rename · Delete` (Delete er dødt på det aktive program, `TrainingProgramListScreen.kt:569-579`). At skifte program kræver bekræftelse, og at slette kræver bekræftelse med navnet. Der er huller: en mislykket indlæsning ligner en tom database (LOGIC-C06), og listen regner rotationslængden anderledes end cockpittet (LOGIC-C04). Ved stor skrift æder status-pillen bredden af hele tekstkolonnen (A11Y-C01). `Continue` navigerer blot til Today-fanen (UX-C09). Skelettet ligner ikke kortet (DS-C04).

**Builder (flow 2).** Kliktælling for "nyt program med én øvelse": FAB `Create program` → navn → `Add day` → `Add exercise` → vælg i biblioteket → (tilbage) → tryk kortet → ret Reps/kg/RPE via numpad. Det er 6–7 tryk + tekst, og autosave fjerner Gem-trinnet ("Saved 07:24" i toppen, `ProgramBuilderHeader.kt:94-107`). Det er godt. Til gengæld bruger topområdet 287 dp, før første øvelse vises (UX-C05), øvelseskortet skærer netop vægten af (UX-C06), og redigeringsarket viser to forskellige rep-tal for samme instruktion (UX-C08). Progressionsvalget er reduceret til fire rækker (`ProgressionUtils.kt:69-74`), men taksonomien er svær at gennemskue: `Straight sets` ændrer vægten automatisk uden at sige det, `HIT` og `Double progression` er gemt inde i `Custom`, og hjælpeteksten sender brugeren til `Manual`, som fjerner præcis det, brugeren ville justere (UX-C02, UX-C03). `Custom` tillader et top-sæt på RPE 6.5, hvor back-off-sættene bliver hårdere end top-sættet (LOGIC-C05).

**Periodisering og blok/uge-fremrykning (§4.3).** Cyklussen er fast: ACC 4 → INT 3 → PEAK 2 → DELOAD 1 = 10 "uger" (`domain/BlockType.kt:24-83`). Ugen kan sættes to steder: efter et pas (område B, med bekræftelse) og i cockpittet via `Set as current` (uden bekræftelse, med Undo-snackbar, `VolumeCockpitScreen.kt:414-427` → `ProgramBuilderViewModel.kt:257-260` → `ProgramBuilderPresets.kt:120-155`). Ved skiftet bliver RPE og back-offs på alle `Block sync`-øvelser omskrevet i baggrunden. Det står forklaret i én grå linje ("Only Block sync exercises change: …"), og det er gennemskueligt nok. Den egentlige brist er domænet: blokkens volumenfaktor (×0.40–×1.50) flytter kun målet, ikke planen. Når back-offs forsvinder i Peak, bliver de til ekstra sæt på top-vægt ved RPE 8.5–9 (LOGIC-C01). I deload tæller de planlagte sæt nul, fordi RPE 6.5 ligger under hard-set-grænsen 7 (LOGIC-C02). Ordet "week" bruges om noget, der i praksis er en rotation på N dage (UX-C01). `ProgramBuilderViewModel.advancePeriodization` er død produktionskode (LOGIC-C09).

**Back-off-beregning.** Formlen er synlig og korrekt i både redigeringsarket og Custom-arket: `85% → 85, rounded down` (`ProgramBuilderExerciseCard.kt:623-632`; afrunding nedad til `smallestIncrementKg`, `ProgressionEngine.kt:228-232`). Back-off-RPE = top − 2, men aldrig under 7 (`ProgressionEngine.kt:47-48`). Det er gennemskueligt. Svagheden er gulvet ved lav top-RPE (LOGIC-C05), og at teksten `85% → 85` læses som en gentagelse, når procent og kg tilfældigvis har samme tal (indgår i UX-C08).

**Volume Cockpit og volumendefinitioner.** Én beregningsfunktion fodrer cockpit, Today-bjælke, baseline-ark og AI-eksport: baseline × blokfaktor × rotationsfaktor (længde/7), afrundet og begrænset til 2–36 (`domain/volume/EffectiveWeeklyTarget.kt:21-37`; kaldt med rotationsfaktor i `WorkoutSessionObservers.kt:330-335`, `MuscleTargetEditorSheet.kt:251`, `AiExportDataLoader.kt:258`, `AiReportEngine.kt:247`). Dermed gælder *vindue vs. uge* ens alle steder, og det er en reel styrke. Kun den primære muskel tæller, med et fuldt sæt pr. sæt (`PlannedVolumeCalculator.kt:68`), og baseline-arket siger det ("Only primary muscles count."). Det matcher DESIGN.md regel 12, bortset fra at Core er en tiende muskel, og at øvelser uden primær muskel lydløst krediteres Core (LOGIC-C07). Fladen er tung på jargon og dubletter (UX-C04, UX-C07, UX-C10), har fire forskellige stepper-designs (DS-C01), og rest-days-stepperen er død, når programmet har hviledage i dagslisten (LOGIC-C03). Hvis man retter "Planned sets" på en `Block sync`-øvelse, bliver den omdannet til `Custom`. Det sker kun med en snackbar som besked (`ProgramBuilderViewModel.kt:913-925`) og er en del af LOGIC-C01.

**Fejl og tomme tilstande.** Cockpittet har gode, ærlige tilstande (`Failed to load volume targets` + Retry, `No muscles visible` + `Edit baselines`). To ting skæmmer dog: "0 muscles in band" står stadig over den tomme tilstand, og `Baselines · 10 of 10 muscles` står under en indlæsningsfejl (UX-C10). Builderens tomme tilstande (`No days yet`, `Upper A has no exercises yet` + `Add exercise`) giver en klar første handling.

---

## 2. Fundregister

### LOGIC-C01 · P1 · Planen følger ikke blokkens volumen, og Peak bliver tungere i stedet for lettere
- **Goldens:** `volume-cockpit-deload-{light,dark}.png` (×0.50), `cycle-strip-13-*.png` (søjler ×0.40–×1.50), `volume-cockpit-fit-*.png` (`Back 21 / 16 · Above band`).
- **Kode + kaldsvej:** Cockpit `Set as current` / post-session-fremrykning → `ProgramRepository.advanceProgramToWeek` (`data/repository/ProgramRepository.kt:124-170`) → `BlockWeekSync.targetsFor` (`domain/BlockWeekSync.kt:29-37`: back-off-sæt bliver lagt over i `targetSets`, når ugen ikke har back-offs) → `LoggingRepository` genererer `targetSets` sæt på `baseWeight` ved blokkens RPE (`data/repository/LoggingRepository.kt:505-508, 546-556`; kommentar: "Brugeren justerer selv ved deload/peak"). Målet skaleres derimod (`EffectiveWeeklyTarget.kt:31`). `ProgressionEngine.isMainLift` (`domain/ProgressionEngine.kt:58-66`) bekræfter: "Periodisering styrer RPE og back-offs, ikke antal sæt." Brugerens eneste vej til at følge målet er stepperen i cockpittet. På en `Block sync`-øvelse omdanner den slottet til `Custom` (`ProgramBuilderViewModel.kt:913-925` → `withBackoffCount`, `ProgramBuilderPresets.kt:186-206`), så øvelsen er koblet af blokken fra da af.
- **Sikkerhed:** Påvist (kode). At Peak er tungere end ACC 4 i belastning er `[SKØN]` ud fra den genererede plan: 3 × top-vægt @8.5 mod 1 × top @8 + 2 × 85 % @7.
- **Observation / problem / konsekvens:** Målet svinger 3,75× hen over cyklussen (×0.40–×1.50), men det planlagte antal sæt ligger fast. Fra INT uge 3 bliver `1 top + 2 back-offs @85 %` til `3 sæt på top-vægt @8.5–9`. Netop i tapering-ugerne får løfteren altså mere tung belastning, mens cockpittet melder `Above band` for alle Block sync-muskler. I ACC 3–4 melder det samtidig `Under band`. Ledgeren blinker dermed fejl hver uge, uden at planen er forkert efter appens egne regler. Følger brugeren målet med stepperen, ødelægger det Block sync.
- **Løsning:** Lad `BLOCK_DEFAULT` skalere back-off-antallet med `volumeMultiplier` (fx `round(baseBackoffs × multiplier)`, gulv 0), og lad Peak/INT 3 *droppe* back-offs i stedet for at omdanne dem til top-sæt. Fjern omdannelsen i `BlockWeekSync.targetsFor`-grenen `producesBackoffs(previous)`. Indtil da: vis i cockpittet "Planned sets don't follow the block multiplier" og lad supplier-stepperen redigere en *uge-override* uden at koble fra blokken.
- **Omfang:** M.

### LOGIC-C02 · P1 · Deload-målet kan ikke nås, fordi deload-sæt aldrig tæller
- **Goldens:** `volume-cockpit-deload-{light,dark}.png`: "×0.50 · RPE 6.5", "Deload week — sets under RPE 7 are not counted", "0 muscles in band", "10 muscles with no volume".
- **Kode:** `BlockType.DELOAD` = `WeekConfig(0.50f, 6.5f, 0f, 0)` (`domain/BlockType.kt:79-82`); hard-set-grænsen er `RPE_THRESHOLD = 7f` (`domain/HardSetConstants.kt:8,18`); planen tæller 0, når `topRpe < 7` (`domain/volume/PlannedVolumeCalculator.kt:118-129`); målet = baseline × 0.50 > 0 (`EffectiveWeeklyTarget.kt:31-36`). Teksten er hardcodet som undskyldning: `DELOAD_NOT_COUNTED` (`ui/screens/training/volume/VolumeCockpitPanels.kt:194`). Today-bjælken bruger samme grænse for loggede sæt (`HardSetConstants.kt:18`) og samme ×0.50-mål (`WorkoutSessionObservers.kt:330-335`).
- **Sikkerhed:** Påvist (golden + kode).
- **Observation / problem / konsekvens:** Appen beder om 50 % volumen og definerer samtidig hvert deload-sæt som 0 volumen. Ledgeren viser alle muskler som "no volume", og i Today viser muskelbjælken 0/x hele ugen. Det er forkert træningsdata, der ligner manglende træning, og det er præcis den uge, hvor løfteren skal have ro i hovedet.
- **Løsning:** Vælg én af to. (a) Deload sænker belastningen, ikke RPE-grænsen: RPE 7 med `deloadLoadPercent` (fx 85–90 %) i stedet for RPE 6.5. Eller (b) deload-ugen tæller sæt ≥ 6 som volumen, og målet vises som "Deload — target ×0.50, all completed sets count". Uanset valget skal ledger og Today bruge samme regel.
- **Omfang:** M.

### LOGIC-C03 · P2 · Rest-days-stepperen er død, når programmet har hviledage i dagslisten
- **Goldens:** ingen med rest-day-faner (Test-hul); stepperen ses i `volume-cockpit-*.png` ("Auto · 6", "3").
- **Kode + kaldsvej:** Day-menu `Mark as rest day` (`ProgramBuilderDayTabs.kt:264`) → `isRestDay=true` → `ProgramVolumeInputs.restDaysInList` (`domain/volume/VolumeLedger.kt:45`) → `RotationCalculator.rotationLength`: `restDaysInList > 0 -> restDaysInList` vinder over `restDaysPerRotation` (`domain/RotationCalculator.kt:171-175`). Stepperen skriver alligevel `setRestDaysPerRotation` (`VolumeCockpitScreen.kt:698-716` → `ProgramBuilderViewModel.kt:267-277`) og viser den *gemte* værdi (`restDaysValueLabel(s.restDaysPerRotation, …)`, `VolumeCockpitScreen.kt:752`), ikke den effektive.
- **Sikkerhed:** Påvist (kode).
- **Observation / problem / konsekvens:** Brugeren trykker `+`, tallet stiger, men `Rotation 8 days` og alle mål står stille. Det ligner en fejl og underminerer tilliden til hele cockpittet.
- **Løsning:** Når `restDaysInList > 0`: vis rest days som skrivebeskyttet "2 · from day list" med linket "Edit in Program Builder" (teksten findes allerede, `VolumeCockpitScreen.kt:791`), og skjul stepperen. Alternativt: fjern én af de to mekanismer.
- **Omfang:** S.

### LOGIC-C04 · P2 · Programlisten og cockpittet viser forskellig rotationslængde for samme program
- **Goldens:** `program-list-populated-*.png` ("7-day rotation, 4 training days") over for `volume-cockpit-*.png` ("Rotation 8 days").
- **Kode:** `programMeta` kalder `RotationCalculator.rotationLength(trainingDays, restDaysPerRotation)` *uden* `restDaysInList` (`ui/screens/training/program/create/TrainingProgramListScreen.kt:101-112`). `ProgramSummary` har kun `daysCount` for træningsdage (`data/local/ProgramDao.kt:36,49-51`). Cockpittet kalder med `restDaysInList` (`VolumeCockpitViewModel.kt:216-220`).
- **Sikkerhed:** Påvist (kode). Fixturerne rammer ikke forskellen.
- **Observation / konsekvens:** Et program med 4 træningsdage, 1 rest-day-fane og auto (-1) står som "7-day rotation" i listen og som "Rotation 5 days" i cockpittet. Brugeren ved ikke, hvilket skema kalenderen følger.
- **Løsning:** Tilføj `restDaysInList` (COUNT `isRestDay = 1`) til `ProgramSummary`, og send den med til `rotationLength`.
- **Omfang:** S.

### LOGIC-C05 · P2 · Custom tillader et top-sæt, der er lettere end back-off-sættene
- **Goldens:** `program-builder-custom-progression-discard-{light,dark}.png`: "Top set 1 × 6 @6.5 · 102.5 kg" / "Back-offs 2 × 6 @7 · 85 kg" / "Back-offs run 2 RPE under the top set, never below 7".
- **Kode:** `RPE_PRESETS = 6.5…9.0` (`CustomProgressionBottomSheet.kt:69`); `backoffRpe = (top − 2).coerceAtLeast(7)` (`domain/ProgressionEngine.kt:47-48`); top-sættet tæller 0 under 7 (`PlannedVolumeCalculator.kt:118-129`).
- **Sikkerhed:** Påvist (golden + kode).
- **Konsekvens:** En opsætning, der modsiger sig selv: back-offs ved 85 % af vægten skal føles hårdere (@7) end top-sættet (@6.5). Top-sættet forsvinder samtidig fra volumen. Den forklarende tekst ("2 RPE under") er forkert i netop dette tilfælde.
- **Løsning:** Når back-offs > 0, deaktivér top-RPE < 7, eller begræns back-off-RPE til højst top-RPE (`min(max(top − 2, 7), top)`). Vis linjen "Top set under RPE 7 doesn't count as volume", når 6.5 er valgt.
- **Omfang:** S.

### LOGIC-C06 · P2 · En fejl ved indlæsning af programlisten vises som "No programs created" plus en rå exception-tekst
- **Goldens:** `program-list-empty-*.png` (samme flade som fejlvejen); ingen golden for fejlen (Test-hul).
- **Kode:** `catch` sætter `isLoading=false` med tom liste og sender `throwable.message ?: "Unknown error"` (`TrainingProgramListViewModel.kt:60-63`) → skærmen viser `EmptyStateCompact("No programs created", "Create program")` (`TrainingProgramListScreen.kt:272-281`) og snackbaren `showSnackbar(effect.message)` (`:153-155`).
- **Sikkerhed:** Påvist (kode).
- **Konsekvens:** En løfter med 3 programmer ser "No programs created" og en SQLite-tekst i 4 sekunder. Det er risikabelt: brugeren tror, data er væk, og opretter måske et nyt program, eller restorer en backup.
- **Løsning:** Tilføj `loadError: Boolean` til state og vis samme mønster som cockpittet ("Failed to load programs · Check storage and retry" + Retry, `VolumeCockpitScreen.kt:546-555`). Lad aldrig `throwable.message` nå UI'et.
- **Omfang:** S.

### LOGIC-C07 · P2 · Core er en skjult tiende muskel, og øvelser uden primær muskel tæller som Core
- **Goldens:** `volume-cockpit-zero-volume-expanded-*.png` (Core-rækken), `volume-cockpit-*.png` ("Baselines 10 of 10 muscles").
- **Kode:** `MuscleGroup` har 10 værdier inkl. `CORE` (`data/models/Exercise.kt:40-43`); `primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }` (`domain/volume/PlannedVolumeCalculator.kt:68`). DESIGN.md regel 12 nævner 9 muskler uden Core.
- **Sikkerhed:** Påvist (kode). DS-uoverensstemmelse.
- **Konsekvens:** En egen øvelse, oprettet uden muskelvalg, giver Core-volumen. Fx bliver 3 sæt "Machine row (custom)" til Core 3/5 "In band", og ryggen står "Under band".
- **Løsning:** Kreditér ingen muskel for en tom liste, og vis i stedet "1 exercise has no primary muscle" med et link til at redigere øvelsen. Opdatér DESIGN.md regel 12 til 10 muskler.
- **Omfang:** S.

### LOGIC-C08 · P3 · "Remove from day" bekræftes som "Delete exercise?", selvom builderen har Undo
- **Goldens:** `program-builder-edit-sheet-*.png` (footer `Remove from day`); ingen golden for dialogen.
- **Kode:** footer → `showDeleteConfirm` → `IronLogConfirmDialog("Delete exercise?", "Remove X from this day?", "Delete")` (`ProgramBuilderExerciseCard.kt:328-339`). Builderen har en undo-stak (`ProgramBuilderViewModel.kt:279-285`). DESIGN.md regel 1: "Fortryd frem for bekræft".
- **Konsekvens:** Tre ord for én handling (Remove / Delete exercise / Delete). "Delete exercise" kan læses som "slet øvelsen fra biblioteket".
- **Løsning:** Fjern dialogen, og fjern slottet med snackbaren "Bench Press removed from Push A · Undo".
- **Omfang:** S.

### LOGIC-C09 · P3 · `ProgramBuilderViewModel.advancePeriodization` er død produktionskode
- **Kode:** `ProgramBuilderViewModel.kt:523-525` → `ProgramBuilderPresets.kt:104-115`. Søgning: `grep -rln "advancePeriodization" app/src` → kun `ProgramBuilderPresets.kt`, `ProgramBuilderViewModel.kt` og `ProgramBuilderViewModelTest.kt`. Ingen UI-kalder. `AdvancePeriodizationDialog` kaldes kun fra `PostSessionFlashScreen.kt:191`.
- **Sikkerhed:** Påvist (søgning).
- **Løsning:** Slet metoden og dens tests, eller flyt dem til den post-session-vej, der rent faktisk bruges.
- **Omfang:** S.

### UX-C01 · P2 · "Week", "rotation" og "sets/week" blandes for samme tidsenhed
- **Goldens:** `program-list-populated-*.png` ("Accumulation week 1/4"), `volume-cockpit-*.png` ("Rotation 8 days" + "Accumulation · Week 3/4"), `configure-volume-footer-*.png` ("12 sets/week · target 14 per rotation").
- **Kode:** baseline er pr. uge og målet pr. rotation (`domain/volume/RotationFactor.kt:5-9`, `EffectiveWeeklyTarget.kt`). Blokkens "week" rykkes manuelt én gang pr. … det står ingen steder (post-session eller `Set as current`).
- **Sikkerhed:** Påvist (golden/kode). Forståelsen er `[SKØN]`.
- **Konsekvens:** Med en 8-dages rotation varer "Week 3/4" ikke en uge, og løfteren kan ikke se, hvornår ugen skifter. Baseline-arket viser to enheder i samme linje.
- **Løsning:** Omdøb blok-enheden til "Rotation 3/4" (eller "Cycle week" med forklaringen "advances when you finish a rotation"). Vis baselines kun i én enhed ("14 per rotation (12/week)").
- **Omfang:** S.

### UX-C02 · P2 · Progressionsteksterne sender brugeren den forkerte vej
- **Goldens:** `program-builder-edit-sheet-*.png` ("Change Progression to Manual to set them yourself."), `redesign-progression-sheet-*.png` ("Straight sets — Same weight on every set · no back-offs"; "Manual — Fixed weight and reps · no automatic change").
- **Kode:** `setsFollowText` (`ProgramBuilderExerciseCard.kt:642-650`); `Manual` = `NONE` → strategi `null` (`ProgramBuilderPresets.kt:62`); `Straight sets` = `RpeAuto` med 0 back-offs, som øger vægten ved `PROGRESS` (`ProgressionUtils.kt:30-39`, `ProgressionEngine.kt:203-205`); `pickerRowDescription` (`ProgramBuilderSheets.kt:425-431`).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Den, der vil ændre *antallet af back-offs*, bliver sendt til `Manual`, som fjerner back-offs *og* den automatiske vægtprogression. Den rigtige vej er `Custom…` (eller cockpit-stepperen). `Straight sets` og `Manual` ser ens ud, men den ene øger vægten og den anden ikke.
- **Løsning:** Ret teksten til "Change Progression to Custom to set the back-offs yourself." Beskriv `Straight sets` som "Same weight on every set · +2.5 kg when every set hits reps and RPE".
- **Omfang:** S.

### UX-C03 · P2 · Double progression vises som "Custom…" i vælgeren, men som "Double progression" på kortet
- **Goldens:** `progression-pair-360-*.png` (radio på `Custom…` med Min/Max reps inde i rækken); `program-builder-custom-progression-*.png` (SHORTCUTS: `HIT`, `Double progression`).
- **Kode:** `pickerChoice()` mapper HIT/DP → CUSTOM (`ProgressionUtils.kt:77-81`); kortets tag bruger `tagLabel()` = "Double progression" (`ProgressionUtils.kt:58-66`, `ProgramBuilderExerciseCard.kt:215-219`); `HIT` = RPE 9 + 2 back-offs @85 % (`ProgressionUtils.kt:19-28`).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Kortet siger én ting, og arket markerer en anden. `HIT` betyder i styrketræning ét sæt til failure, men her giver det 2 back-offs. Termen vildleder.
- **Løsning:** Gør `Double progression` til en femte række under "Fixed scheme" (den har sin egen logik i `calculateDoubleProgressionTarget`), med Min/Max reps i rækken. Omdøb `HIT` til "Heavy top set (RPE 9)", eller fjern genvejen.
- **Omfang:** S–M.

### UX-C04 · P2 · Cycle & block-kortet gentager tal og skjuler blokkenes grænser
- **Goldens:** `volume-cockpit-*.png`, `cycle-strip-13-*.png`, `volume-cockpit-deload-*.png`.
- **Kode:** `StatColumn("Volume ×", formatMultiplier(...))` (`VolumeCockpitScreen.kt:351-355`) + `cycleWeekLineText` "×1.40 · RPE 7.5 · 3 × 85%" (`:441-445`); søjlerne har én farve (`CycleStrip.kt:66-67,111-116`), og blok-navnet står kun i pillen (`:205-219`). Pillen ligner en chip/knap (border + 50 %-runding), men er ikke interaktiv.
- **Sikkerhed:** Påvist.
- **Konsekvens:** Multiplikatoren står to gange i samme kort, "×1.40" er rå intern aritmetik, og løfteren kan ikke se, hvor ACC slutter og Peak begynder, uden at bladre uge for uge. Kortet fylder ca. 175 dp `[SKØN ud fra golden]` for at sige "uge 3 af akkumulering".
- **Løsning:** Fjern `Volume ×`-kolonnen. Skriv linjen som "Volume +40 % · RPE 7.5 · 3 back-offs at 85 %". Tegn en tynd blok-etiket (ACC / INT / PEAK / DEL) under søjlegrupperne i stedet for tallene 1–10. Giv pillen udseende som ren tekst (ingen ramme).
- **Omfang:** S.

### UX-C05 · P2 · Builderen bruger en tredjedel af skærmen, før første øvelse vises
- **Goldens:** `program-builder-*.png`, `program-builder-day-tabs-large-font-*.png`, `program-builder-header-large-font-*.png`.
- **Kode:** header (back-række 48 dp + navn `headlineLarge`, `ProgramBuilderHeader.kt:60-140`) + `DayTabsRow` som FlowRow med `+` og `⋮` (`ProgramBuilderDayTabs.kt`) + `VolumeRotationCard` (`ProgramBuilderScreen.kt:461-470`).
- **Måling:** første øvelseskort starter ved y = 789 px = 287 dp af 873 dp (33 %) i `program-builder-dark.png` (kolonneskan x=300, 2,75 px/dp). Dagfanerne er 132 px = 48 dp pr. række. Volumenkortet er 596–767 px = 62 dp. Ved stor skrift fylder 4 dagfaner 583 px = 212 dp alene (`program-builder-day-tabs-large-font-*.png`). Med 80 dp bundnavigation på en telefon `[SKØN]` er der plads til ca. 4 øvelseskort.
- **Konsekvens:** Med 2 dage havner `+` alene på en ny række. Hver ny dag kan koste en række mere, og øvelseslisten, som er det man redigerer, skubbes ned.
- **Løsning:** Lav dagfanerne til én vandret scrollbar række (`LazyRow` med fade), og placér `+ Add day` i `⋮`-menuen eller som sidste chip. Gør volumenkortet til én linje under fanerne ("Volume: 2 of 6 in band ›").
- **Omfang:** M.

### UX-C06 · P2 · Øvelseskortet skærer netop vægten af
- **Goldens:** `program-builder-{light,dark}.png` ("Barbell · 1 × 6 + 2 back-off @8 · 1…").
- **Kode:** `maxLines = if (fontScale >= 1.3f) 2 else 1`, `TextOverflow.Ellipsis`; udstyr står først, og vægten sidst (`ProgramBuilderExerciseCard.kt:198-213`). Tagget `Block sync` tager ca. 52 dp `[SKØN ud fra golden]` af rækken.
- **Konsekvens:** Kg er det tal, løfteren oftest leder efter i en plan, og det er det første, der forsvinder.
- **Løsning:** Prioritér rækkefølgen sæt-skema · kg · RPE, og flyt udstyr til titellinjen i dæmpet farve (som log-kortet gør, `progression-preset-tag-*.png` "Squat Barbell"). Tillad 2 linjer ved alle skriftstørrelser.
- **Omfang:** S.

### UX-C07 · P3 · Hjælpedialogen forklarer forkert og nævner et tal, der ikke findes
- **Goldens:** `volume-target-calculation-*.png`.
- **Kode:** `VolumeCockpitPanels.kt:92-110`: "Block multiplier: Progression intensity based on current cycle week" (det er en *volumen*-faktor, `BlockType.kt:7`); "Total targets: The sum of the per-muscle targets listed in the ledger". Søgning `grep -rn -i "total target"` giver kun denne linje, så tallet vises ingen steder. "the stepper edits this baseline": cockpittets stepper redigerer planlagte sæt, ikke baseline (`VolumeCockpitPanels.kt:176`).
- **Løsning:** Omskriv til tre linjer: Baseline (din ugentlige volumen pr. muskel), Block (volumen ±% i denne uge), Rotation (rotationslængde/7). Slet "Total targets". Formlen skal ikke stå i `primary`-blå, for den er ikke en handling (DESIGN.md "blå kun til fokus/handling").
- **Omfang:** S.

### UX-C08 · P3 · Redigeringsarket viser to rep-tal for samme instruktion
- **Goldens:** `program-builder-slot-edit-next-reps-*.png`: felt `Reps 6`, preview "Top set 1 × 8 @8 · 102.5 kg · From last session", "Back-offs 2 × 6 @7 · 85 kg", "85% → 85, rounded down".
- **Kode:** `displayReps = nextSessionReps ?: slot.reps` (`ProgramBuilderExerciseCard.kt:397`); back-off-reps = `strategy.targetReps` (`ProgressionEngine.kt:183-185`); `getNextSessionRepsForSlot` (`ProgramBuilderViewModel.kt:99-103`).
- **Sikkerhed:** Påvist i golden. Hvor ofte det kan nås i praksis er `[SKØN]`: det kræver en carry-over på et back-off-slot.
- **Konsekvens:** Feltet siger 6, top-sættet 8 og back-offs 6. Brugeren kan ikke se, hvilket tal der vinder, eller hvordan man fjerner carry-over.
- **Løsning:** Vis carry-over i selve feltet ("8 · next session" under tallet), og giv back-offs samme reps som top-sættet, eller skriv hvorfor de ikke har det. Skriv back-off-detaljen som "85 % of 102.5 = 87.1 → 85 kg".
- **Omfang:** S.

### UX-C09 · P3 · "Continue" på programlisten er en kopi af Today-fanen
- **Goldens:** `program-list-populated-*.png` ("Trained today" + `Continue`).
- **Kode:** `onStartWorkout = { navController.navigate(Screen.WorkoutUnified) … }` (`nav/TrainingProgramNavHost.kt:102-110`). Program-id'et ignoreres (`_ ->`).
- **Konsekvens:** Den største knap på fanen gør det samme som bundnavigationen, og ordet "Continue" lover et pas, der måske ikke er i gang.
- **Løsning:** Erstat den med en sekundær `Edit`, eller lad knappen åbne dagens planlagte pas ("Start Lower 1"). Ellers skal den fjernes.
- **Omfang:** S.

### UX-C10 · P3 · Baselines har tre indgange og tvetydige tællere
- **Goldens:** `volume-cockpit-*.png` (`Edit baselines` i toppen + rækken `Baselines 10 of 10 muscles ›` + "All programs · saved on Save all"), `volume-cockpit-all-hidden-*.png` ("0 muscles in band" over den tomme tilstand; `0 of 10 muscles`), `volume-cockpit-load-error-*.png` (`10 of 10 muscles` under fejlen).
- **Kode:** `VolumeCockpitScreen.kt:186-200, 530, 536, 561, 802-824`. "hidden in Program Builder" (`:536`), selvom skjul sker i baseline-arket i cockpittet (`MuscleTargetEditorSheet.kt:282`).
- **Løsning:** Behold kun rækken (fjern toppens `Edit baselines`). Skriv tælleren som "10 visible". Skjul `InBandLine`, når `rows.isEmpty()`. Ret "hidden in Program Builder" til "hidden under Baselines". Slet "saved on Save all".
- **Omfang:** S.

### UI-C01 · P3 · Titlen på volumenkortet er dæmpet, fordi `Surface` vælger `onSurfaceVariant`
- **Goldens:** `program-builder-*.png`, `program-builder-volume-card-*.png`.
- **Kode:** rå `Surface(color = surfaceContainer)` uden `contentColor` (`ProgramBuilderVolumeCard.kt:58-90`). DESIGN.md: kortet skal sætte `contentColor = onSurface`.
- **Måling:** titlens mørkeste pixel er `#555D6B` i lys og `#A3AAB5` i mørk (= `onSurfaceVariant`), mens øvelsestitlerne er `#14171C`/`#E6E8EC` (scan af `program-builder-*.png`).
- **Løsning:** `contentColor = MaterialTheme.colorScheme.onSurface`, eller brug `IndustrialSectionCard`.
- **Omfang:** S.

### UI-C02 · P3 · Den valgte Block sync-række har ingen synlig fyldforskel
- **Goldens:** `redesign-progression-sheet-*.png`, `progression-pair-360-*.png`.
- **Kode:** valgt `secondaryContainer` / ikke-valgt `surfaceContainerHighest` (`ProgramBuilderSheets.kt:216`); `FixedSchemeRow` skifter aldrig fyld (`:448-452`).
- **Måling:** `#D3DEEE` mod `#D5DBE3` = 1,03:1 (lys); `#2E3542` mod `#30363F` = 1,01:1 (mørk). Radioringen bærer valget (outline 3,23:1 / 3,49:1).
- **Løsning:** Brug én valgt-stil for alle fire rækker: 2 dp `SelectedOutline` (DESIGN.md regel 8), eller fjern fyldskiftet.
- **Omfang:** S.

### DS-C01 · P2 · Fire stepper-designs i ét flow
- **Goldens:** `volume-cockpit-*.png` (rest days: pille med − 3 +), `volume-supplier-set-editor-*.png` og `program-builder-custom-progression-*.png` (cirkulære knapper i rammet felt), `configure-volume-footer-*.png` og `muscle-target-*.png` (delte firkanter 24/6 dp), `program-builder-edit-sheet-*.png` (swipe-felter uden knapper).
- **Kode:** inline `RepeatablePressBox` (`VolumeCockpitScreen.kt:726-770`); `IndustrialStepperCard` (`VolumeCockpitPanels.kt:176`, `CustomProgressionBottomSheet.kt:377,385`, `ProgramBuilderSheets.kt:389,398`); håndbyggede delte knapper (`MuscleTargetEditorSheet.kt:329,348,406,425`).
- **Konsekvens:** Samme handling (±1 sæt) ser forskellig ud på tre skærmbilleder i træk (cockpit → baseline-ark → set-editor), og knapstørrelsen varierer.
- **Løsning:** Ét `IronLogStepper` i `ui/components/` (pille, 48 dp knapper, tal i `titleLarge`/650), og brug det de fire steder.
- **Omfang:** M.

### DS-C02 · P3 · Rå radier og en falsk DESIGN.md-henvisning
- **Kode:** dialoger med `RoundedCornerShape(20.dp)` (`TrainingProgramListScreen.kt:365`, `VolumeCockpitPanels.kt:55`, `ProgramBuilderDayTabs.kt:467`, `ProgramBuilderGridAndSheets.kt:76`) mod `DialogShape` 28 i DESIGN.md. Feltceller har 24 dp-ender med kommentaren "DESIGN.md §Spacing & radius" (`ProgramBuilderExerciseCard.kt:350-356`), men DESIGN.md siger `InputShape` 8 til celler. `DayChipShape = RoundedCornerShape(24.dp)` (`ProgramBuilderDayTabs.kt:300`); status-pillen er `RoundedCornerShape(percent = 50)` i stedet for `PillShape` (`TrainingProgramListScreen.kt:605`).
- **Løsning:** Brug `DialogShape`/`PillShape`/`InputShape`, og ret kommentaren eller DESIGN.md.
- **Omfang:** S.

### DS-C03 · P3 · Bekræftelse af program- og ugeskift er inkonsekvent
- **Goldens:** `program-list-switch-active-*.png` (dialog), `program-builder-*.png` (`Make active` uden dialog).
- **Kode:** listen bekræfter (`TrainingProgramListViewModel.kt:96-103`); builderens `Make active` aktiverer straks (`ProgramBuilderViewModel.kt:107-127`); cockpittets `Set as current` flytter programmets uge uden dialog, med Undo (`VolumeCockpitScreen.kt:414-427`), selvom DESIGN.md regel 1 lister "block advance" under bekræftelse.
- **Løsning:** Vælg undo-mønstret begge steder (snackbar "Push Pull Legs is now active · Undo"), og ret DESIGN.md regel 1.
- **Omfang:** S.

### DS-C04 · P3 · Skeletterne ligner ikke skærmene
- **Goldens:** `program-list-loading-*.png` (3 chip-felter, som kortet ikke har), `volume-cockpit-loading-*.png` (to halve fliser, som cockpittet ikke har).
- **Kode:** `ProgramListSkeleton` (`ui/components/Skeleton.kt`, kaldt `TrainingProgramListScreen.kt:267`); `VolumeCockpitSkeleton` (`VolumeCockpitScreen.kt:307-312`). DESIGN.md regel 9: "samme layout som skærmen".
- **Løsning:** Programkort-skelet: titel, 2 metalinjer, knap + ⋮. Cockpit-skelet: 1 høj blok, 3 rækker, 1 blok.
- **Omfang:** S.

### A11Y-C01 · P2 · Ved stor skrift æder status-pillen bredden af hele tekstkolonnen
- **Goldens:** `program-list-status-pills-large-font-*.png` ("Upper/ Lower B…", "Accumulation week 1/4 · Tr…"), `program-list-populated-large-font-*.png` ("Bench Specializ…").
- **Kode:** `Row { Column(weight 1f) { navn; meta; uge+recency }; ProgramStatusPill }` (`TrainingProgramListScreen.kt:449-480`); navn og uge har `maxLines = 2` + `Ellipsis`.
- **Konsekvens:** Netop "Trained today" og programnavnet forsvinder på det aktive kort.
- **Løsning:** Læg kun navnet i rækken med pillen. Meta- og ugelinjerne skal ligge under rækken i fuld bredde. Ved `fontScale ≥ 1.3` flyttes pillen under navnet.
- **Omfang:** S.

### A11Y-C02 · P2 · Custom-arket brækker ved 2× skrift
- **Goldens:** `program-builder-custom-progression-2x-*.png`: chippen "Double progression" brydes på to linjer med teksten klippet mod kanten; BACK-OFF INTENSITY scroller vandret, så 70/75 % er skjult; undertitlen er afkortet til "Bench Press · Push A…" (taber "independent of the block").
- **Kode:** `CustomProgressionBottomSheet.kt` (chip-rækker og header, `:198`).
- **Løsning:** Chips med `FlowRow` og `softWrap=false` + `minHeight`. Intensitet som segmenteret 5-knaps-række, der wrapper. "independent of the block" som egen linje.
- **Omfang:** S.

### A11Y-C03 · P3 · Progressions-tagget ligner en deaktiveret knap
- **Goldens:** `program-builder-*.png`, `progression-preset-tag-*.png`.
- **Kode:** `ProgressionPresetTag` = `surfaceContainerHighest` + `labelSmall` i `onSurfaceVariant` (`ui/components/ProgressionPresetTag.kt:30-49`). Den er klikbar (åbner progressionsarket).
- **Måling:** tekst 4,76:1 (lys) / 5,20:1 (mørk), OK. Tag-flade mod kortet 1,14:1 / 1,34:1, så der er ingen synlig grænse for et klikbart element.
- **Løsning:** Tekst i `onSurface` og 1 dp `outline`-kant (≥ 3:1), eller gør tagget til ren metadata og lad hele kortet åbne arket.
- **Omfang:** S.

### A11Y-C04 · P3 · Volumenbjælkens båndzone har under 3:1 mod kortet
- **Goldens:** `volume-cockpit-*.png`, `volume-cockpit-zero-volume-expanded-*.png`.
- **Måling:** båndzone `#8EA9D0` mod kort `#E6E9EE` = 1,98:1 (lys); `#405C81` mod `#1C2026` = 2,39:1 (mørk). Planlagt fyld mod båndzonen: 2,42:1 / 2,41:1. Status står også som tekst ("In band · −4 sets"), så betydningen bæres ikke kun af farve.
- **Løsning:** Tegn båndets grænser som 2 dp tick i `outline` (≥ 3:1) i stedet for en tonet zone.
- **Omfang:** S.

### A11Y-C05 · P3 · Ledger-rækker og ugesøjler mangler tilstand og fulde mål
- **Kode:** `LedgerRowView` er `clickable(onClickLabel = "Toggle … details")` uden `stateDescription` (expanded/collapsed) (`LedgerRowView.kt:280-284`), og "16 / 16" læses som tegn. Ugesøjlerne er `weight(1f)` af ca. 296 dp/10 ≈ 30 dp brede `[SKØN]` (`CycleStrip.kt:139-160`), men ‹ ›-knapperne er 48 dp (`:186-235`). TalkBack-oplevelsen er `[UMÅLT]`.
- **Løsning:** `stateDescription = if (expanded) "Expanded" else "Collapsed"`; `contentDescription = "Chest, 16 of 16 sets, in band"`.
- **Omfang:** S.

### Test-C01 · P3 · Mangler golden-dækning
Disse tilstande har kode, men intet golden. Søgning: `grep -rlE "captureRoboImage|captureScreenRoboImage" app/src/test | xargs grep -il "rename|Overwrite|custom RPE|BackoffSetsInfo|Inspecting"` fandt kun `onRenameDay = { _, _ -> }`.
- `RenameProgramDialog` (`TrainingProgramListScreen.kt:337-415`).
- Rename-day-dialog og dagens `⋮`-menu (`ProgramBuilderDayTabs.kt:205-300, 460-505`).
- "Use a custom RPE?" (`ProgramBuilderScreen.kt:326-336`).
- "Overwrite custom strategy?" (`ProgramBuilderSheets.kt:159-170`).
- `BackoffSetsInfoDialog` (`ProgramBuilderGridAndSheets.kt:70-125`).
- Fuldt cockpit i "Inspecting … (program is at …)"-tilstand (`VolumeCockpitScreen.kt:518-527`).
- Programlistens indlæsningsfejl (LOGIC-C06).
- Rest-day-faner i cockpittet (LOGIC-C03).
- **Omfang:** S.

---

## 3. Målinger

| Golden | Region | Kommando | Resultat |
|---|---|---|---|
| (tokens) | Progressions-tag tekst lys | `uimeasure.py contrast "#555D6B" "#D5DBE3"` | 4,76:1 |
| (tokens) | Progressions-tag tekst mørk | `contrast "#A3AAB5" "#30363F"` | 5,20:1 |
| (tokens) | Tag-flade mod kort lys / mørk | `contrast "#D5DBE3" "#E6E9EE"` / `"#30363F" "#1C2026"` | 1,14:1 / 1,34:1 |
| `volume-cockpit-light.png` | Fyld (200,1278), båndzone (920,1278), kort (150,1630) | `probe` | `#1560D0`, `#8EA9D0`, `#E6E9EE` |
| `volume-cockpit-dark.png` | samme punkter | `probe` | `#4C9AFF`, `#405C81`, `#1C2026` |
| (pixels ovenfor) | Fyld mod bånd lys / mørk | `contrast "#1560D0" "#8EA9D0"` / `"#4C9AFF" "#405C81"` | 2,42:1 / 2,41:1 |
| (pixels ovenfor) | Bånd mod kort lys / mørk | `contrast "#8EA9D0" "#E6E9EE"` / `"#405C81" "#1C2026"` | 1,98:1 / 2,39:1 |
| (tokens) | Valgt mod ikke-valgt progressionsrække lys / mørk | `contrast "#D3DEEE" "#D5DBE3"` / `"#2E3542" "#30363F"` | 1,03:1 / 1,01:1 |
| (tokens) | Radioring (`outline`) mod rækkeflade lys / mørk | `contrast "#6F7787" "#D5DBE3"` / `"#808A99" "#30363F"` | 3,23:1 / 3,49:1 |
| (tokens) | Valgt dagfane mod baggrund lys / mørk | `contrast "#D3DEEE" "#F9FAFB"` / `"#2E3542" "#121418"` | 1,30:1 / 1,50:1 (flueben bærer valget) |
| `program-builder-{light,dark}.png` | Volumenkort-titel, mørkeste/lyseste pixel i (90..480, 620..670) | Pillow-scan | `#555D6B` / `#A3AAB5` (= `onSurfaceVariant`) |
| `program-builder-{light,dark}.png` | Øvelsestitel (175..400, 825..870) | Pillow-scan | `#14171C` / `#E6E8EC` (= `onSurface`) |
| (tokens) | Volumenkort-titel mod kort lys / mørk | `contrast "#555D6B" "#E6E9EE"` / `"#A3AAB5" "#1C2026"` | 5,45:1 / 6,99:1 |
| (tokens) | "Open cockpit" mod kort lys / mørk | `contrast "#1560D0" "#E6E9EE"` / `"#4C9AFF" "#1C2026"` | 4,77:1 / 5,74:1 |
| `program-builder-dark.png` | Lodret skan x=300: første øvelseskort | Pillow-run-length | top y = 789 px = 287 dp (2,75 px/dp) af 873 dp |
| `program-builder-dark.png` | Dagfanerække / volumenkort | samme skan | 277–409 px = 48 dp / 596–767 px = 62 dp |
| `program-builder-day-tabs-large-font-*.png` | 4 dagfaner, stor skrift | billedhøjde | 583 px = 212 dp |

---

## 4. Input til samleren

**3 største styrker**
1. Én målformel for alle flader (baseline × blok × rotation, 2–36), der er kaldt fra cockpit, Today, baseline-ark og AI-eksport. Vindue og uge er dermed ens overalt (`EffectiveWeeklyTarget.kt`).
2. Back-off-beregningen er synlig og ærlig ("What the log will show", `85% → 85, rounded down`), og progressionsvalget er skåret ned til fire rækker med "Changes save as you pick".
3. Autosave + undo-stak + "Saved hh:mm" + bekræftelse ved destruktive skift: builderen taber ikke data, og ugeskift kan fortrydes.

**3 mest kritiske svagheder**
1. Periodiseringen flytter mål, men ikke plan. Peak bliver tungere, og ledgeren melder fejl hver uge (LOGIC-C01).
2. I deload tæller planen 0 sæt, mens målet er ×0.50 (LOGIC-C02).
3. Cockpittet er tungt på jargon og dubletter, med en død rest-days-stepper og fire stepper-designs (UX-C04, LOGIC-C03, DS-C01).

**Bevar:** "What the log will show"-previewen; fire-rækkers progressionsvælger med grupperne "Follows the block" / "Fixed scheme"; `IronLogConfirmDialog` med navn ved slet/skift; den fælles målformel; ærlige fejl- og tomme tilstande i cockpittet; "Edit back-offs makes this exercise Custom"-snackbaren (indtil LOGIC-C01 er løst).
**Fjern / sammenlæg:** `Volume ×`-kolonnen (dublet); toppens `Edit baselines` (tre indgange → én); "Total targets" i hjælpen; `Continue` på programlisten (dublet af Today); `HIT`-genvejen; den døde `advancePeriodization`; én af de to rest-days-mekanismer (dagsliste eller stepper).

**Score 1–5 set fra område C**
| # | Dimension | Score | Begrundelse |
|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | 4 | Rolige tonale kort og ens temaer. Trækkes ned af grå "deaktiverede" tags og en dæmpet korttitel. |
| 2 | Typografisk hierarki & læsbarhed | 3 | Klart titel/meta-hierarki, men vægten bliver afkortet på øvelseskortet, og stor skrift afkorter programnavn og status. |
| 3 | Farvesystem (mørk & lys) | 4 | Konsekvent blå = handling og grøn kun for "On target". Båndzonen og den valgte række ligger under det synlige (1,0–2,4:1). |
| 4 | Komponent- & designsystem-konsistens | 2 | Fire stepper-designs, rå radier, tre dialogvarianter og skeletter, der ikke matcher. |
| 5 | Layout, alignment & pladsbudget | 3 | 287 dp før første øvelse, og dagfanerne vokser i rækker. Ellers god venstrekant og rytme. |
| 6 | Navigation & informationsarkitektur | 3 | Cockpittet som overlay i builderen er logisk, men baselines har tre indgange, og `Continue` dublerer Today. |
| 7 | Træningskontekst & "træt hjerne" | 3 | Builderen bruges ikke under sæt, men cockpittet kræver forståelse af "in band, rounded outward" og ×-faktorer. |
| 8 | Forretningslogisk gennemskuelighed | 2 | Back-off-matematikken er gennemskuelig, men periodisering og volumentælling modsiger hinanden i Peak og deload. |
| 9 | Tilgængelighed (WCAG & targets) | 3 | 48 dp targets og semantik på faner, men tekst afkortes ved stor skrift, og expanded-tilstand mangler. |
| 10 | Produktets samlede modenhed | 3 | Robust gem/undo og fejltilstande. Domænemodellen for blok og volumen er ikke færdigtænkt. |

---

## 5. Til samleren (uden for område C)

- Område B/Today: Muskelbjælken i Today arver LOGIC-C02 (deload-sæt @6.5 tæller 0 mod et ×0.50-mål, `WorkoutSessionObservers.kt:330-335` + `HardSetConstants.kt:18`). Den bør dømmes sammen med C.
- Område B: Post-session-fremrykningen (`PostSessionFlashScreen.kt:189-197`) er den eneste UI-vej til "næste uge" ud over cockpittets `Set as current`. Kontrollér, at teksten forklarer LOGIC-C01-omdannelsen af back-offs.
- Område A/golden: `IronLogConfirmDialog` renderes kant til kant uden sidemargin i `program-list-switch-active-*`/`program-list-delete-confirm-*`, men med margin i `program-builder-custom-progression-discard-*`. Sandsynligvis forskellig test-host (dialog-vindue vs. inline) `[SKØN]`; bør afgøres, før nogen kalder det et UI-fund.
- Område A: Alle tre skærme i C bygger deres egen `Snackbar(containerColor = primaryContainer, shape = shapes.large)` (`TrainingProgramListScreen.kt:223-229`, `ProgramBuilderScreen.kt:374-380`, `VolumeCockpitScreen.kt:156-162`) i stedet for `IronLogSnackbar`.
- Område D: Øvelser uden primær muskel krediteres Core i volumen (LOGIC-C07). Opret/redigér-øvelse bør kræve mindst én primær muskel eller advare.
- Område E: AI-rapportens mål (`AiReportEngine.kt:247`) bruger samme formel som cockpittet, men skalerer blokfaktoren kun for nyeste vindue (`volumeMultiplier.takeIf { key == newestKey }`). Ældre vinduer måles mod et uskaleret mål. Det skal efterprøves i E.
