# Start her — læs før du rører noget

Skrevet 2026-08-13. Denne fil findes fordi projektet flyttede samme dag, og fordi
enhver agent starter uden samtalens kontekst. Alt der kun blev sagt, findes ikke.

---
---

## 0. Status ved sessionsskifte, 2026-08-21

**Læs dette afsnit først. Det er hvor processen står, ikke hvad den handler om.**

**Målt 2026-08-24 aften (nyeste status — det meste nedenfor er forældet):**

- **`main` er på `4010e1b`** — både `volume-cockpit-audit-r2` og `fusion-volume-cockpit` er **merget** (fast-forward, 2026-08-24, ejerens "Go"). Grenene findes stadig lokalt (enheds-QA afventer).
- Testtal: **1037 tests / 97 suites** (`printTestCount`, `results just now`, failures=0 — se `docs/baseline.md`).
- **Alle tre porte grønne i dag:** `testDebugUnitTest`, `assembleDebug`, `verifyDesign` (inkl. `verifyRoborazziDebug`).
- **Fusion Program Builder ↔ Volume Cockpit er implementeret** (`d6f99d0`..`0b66bb1`, ét FUS-commit pr. WP): pre-flight P-1…P-13, MuscleTargetEditorSheet flyttet til volume-pakken, Zone 4 → Rest days-række + RestDaysSheet + Baselines-række med hostet editor, tomtilstand → EDIT MUSCLES, SET WEEK AS CURRENT, Volume-navigationsrække, 3-rækket Command Center, Periodization på Block Status-sprog, legacy-sletning (ark, flag, BaselinesFold, frysemaskine, undo, openTargetEditor), navne-sweep (buildVolumeSummary/VolumeSummary). Svar: `docs/volume-fusion-response.md`. QA-matrixen er enhedsverificeret; live-tjek på enheden efter `installDebug` udestår.
- **Volume Cockpit — Audit Runde 2 er færdig og committet** (`1bd83aa`..`a4516f3`): alle 8 audit-fund adresseret (statuslabels i sæt, delta mod Week 1, Block Status-dekodning, tomtilstand, synlighedslinje, Auto med resolvede hviledage, chevron) — svar i `docs/volume-cockpit-audit-r2-response.md`; 8 goldens genoptaget; live-verifikation på enheden (UI-dump i `docs/screenshots/volume-cockpit-r2/dump-app.xml`).
- **Volume Cockpit runde 1 er færdig og committet** (`fa28ce4`): seks besluttede UX-fund (#VC-10…#VC-15) implementeret + testet; handoffens §7 er flippet til `[LUKKET 2026-08-24]`. Review-køen var lukket 23-08 på ejerens anmodning; den nye handoff v1 er rundens spec og ligger i `docs/volume-cockpit/handoffs/`.
- **postsessionsheet-metrics runde 3 er færdig og committet** (`d070133`): PSM-18 lukket på ejerbeslutning (form A, loftet bærende — AC-18/§11 præciseret; rummet ligger nu ovenover, +243,6dp / +237,1dp ført som resterende risiko), PSM-19 punktum fjernet + dækningstest. QA-dommen `PARTIAL` er afsluttet; evidensfilerne omdøbt `-foer`/`-efter`.
- **Åbent, dokumenteret:** supplier-arkets skrivevej (`updateSlotSets`) er `[UMÅLT]`-dækket i JVM-tests — afventer manuel enhedsverifikation. Mørkt tema på post-session-rapporten forbliver `[UMÅLT]` (transitivt målt, ikke direkte). Enheds-QA-matricen (planens §6) er kun delvist gennemført — tekst/layout verificeret live via UI-dump, skærmbilleder udestår (brugeren afbrød optagelsen).
- **Note:** 13 gamle `docs/program-builder/screenshots/*.png` er slettet i arbejdstræet (ekstern oprydning, ikke committet).

Forrige udgave var dateret 2026-08-19 og var forældet på to punkter, begge målt i dag: den
påstod at beslutningskøen var tom, og at `postsessionsheet-metrics` lå i Runde 2 i et worktree
der ikke findes mere.

### Grenene og træerne

`ux/fase-1` er integrationsgrenen, står på `e2adc91`, og er merget til `main`.

**`git worktree list` gav i dag fem træer** — hovedtræet plus fire agenttræer, som alle arbejder
samtidig:

```
C:/IronLog/repo                      e2adc91 [ux/fase-1]                     <- hovedtræ, ejeren
C:/IronLog/configure-volume-footer   e2adc91 [agents/configure-volume-footer]
C:/IronLog/hovedboeger-runde3        e2adc91 [agents/hovedboeger-runde3]
C:/IronLog/pb-kontrast-settingrow    e2adc91 [agents/pb-kontrast-settingrow]
C:/IronLog/settings-about-dbversion  e2adc91 [agents/settings-about-dbversion]
```

Alle fire er cuttet fra `ux/fase-1` @ `e2adc91`. **Kommandoen er facit, ikke denne blok** — den
har været forældet tre gange nu. Opret et nyt træ med `bash tools/new-worktree.sh <slug>`.

Grenen `agents/postsession-runde2` findes stadig lokalt og på origin, men **dens worktree er
væk, og arbejdet er merget** (`5989e0f`; selve runden er `e19711c`, som er ancestor til
`ux/fase-1`). Der er intet at genoptage der.

### `postsessionsheet-metrics` — runde 2 er færdig, QA er kørt

Runden er implementeret og **QA'et 2026-08-21**. Dommen er **PARTIAL**, og fordelingen er værd at
kende: **alle sytten acceptkriterier PASS, nul fund i implementeringen.** De fem forskelle lå i
**specen og i grenens tilstand**, ikke i det builderen byggede.

- Tre af dem — selvmodsigelser i `review-evidence.md` og en uopfyldelig AC-11c — er **rettet
  2026-08-21** af hovedbogsrunden, sammen med handoffens §17, der påstod tolv ID'er åbne som alle
  var lukket.
- **PSM-03 er lukket på begge halvdele:** semantik-halvdelen er asserteret, og den hørbare
  halvdel er frafaldet endeligt af ejeren 2026-08-24 (regel 30 — kan ikke måles på ejerens
  telefon; aldrig PASS).
- Den femte forskel er `verifyDesign`, se nedenfor.

**Advarsel til den næste agent:** `docs/postsessionsheet-metrics/qa-report.md` er **ukommitteret**
i hovedtræet (`git status` viser den som `??`). Den findes ikke i noget agenttræ og ikke i
historikken. Den skal committes, ellers forsvinder skærmens eneste QA-dom ved den første
oprydning.

### `verifyDesign` er RØD på grenen — og det er ingen skærms runde — `[LUKKET 2026-08-24]`

Målt 2026-08-21 på `e2adc91`. Seks Roborazzi-goldens fejlede, alle uden for enhver kørende runde:
`AiCoachStudioScreenshotTest` (3: import tab empty dark, with diff card light/dark),
`OverallCardScreenshotTest` (2), `LargeFontWrapScreenshotTest > overall card at font scale 1_3` (1).

**Lukket:** goldensene er genoptaget samme dag (baseline 919-rækken melder `verifyDesign` grøn
2026-08-21), og `verifyDesign` er grøn i dag (1037 tests, inkl. `verifyRoborazziDebug`).
`docs/baseline.md:127` bærer diagnosen (`0791f0a`: AiCoachStudio manglede sine goldens helt,
Overall-kortet voksede 802→898 px).

### Beslutningskøen: `[AUTO-BESLUTTET]` er tom igen, resten er det ikke

Forrige udgave kaldte hele køen tom. Det holdt ikke: fem `[AUTO-BESLUTTET]`-poster stod åbne i
`docs/postsessionsheet-metrics/owner_decisions.md` fra 2026-08-19 og blev først set af QA to dage
senere. Ejeren bekræftede alle fem 2026-08-21, og de er lukket i dag — så **netop den kø er tom
nu**, efterprøvet: `grep -rn "^- \*\*Status:\*\*" docs/analytics/ docs/postsessionsheet-metrics/`
giver nul åbne `[AUTO-BESLUTTET]`.

**Det er ikke det samme som at der ikke er noget at beslutte.**

### `open-items.sh` er et udgangspunkt, ikke et facit

**Kør den altid — og åbn så kildefilen.** Et hit er en kandidat. Værktøjet læser statuslinjer, og
statuslinjer forældes; det er præcis dét, det ikke kan skelne.

Målt i dag: `bash tools/open-items.sh` gav **36 kandidater i hovedtræet** og **24 i dette træ**.
Forskellen på 12 er ikke støj og ikke to forskellige sandheder — den er nøjagtigt gjort op: 5
`[AUTO-BESLUTTET]` + 2 analytics-statuslinjer som denne runde lukkede, plus 5 rækker fra
`postsessionsheet-metrics/qa-report.md`, som er ukommitteret og derfor kun findes i hovedtræet.
**Samme kommando, samme dag, to tal.** Citer aldrig antallet som en tilstand.

**Mindst tre af dagens kandidater var døde**, og alle tre nåede at blive lagt frem for ejeren som
åbne beslutninger, før nogen åbnede koden:

| Kandidat | Hvad kilden sagde | Hvordan den døde |
| --- | --- | --- |
| `A18` (analytics) | Kortet er en `LazyRow` (`AnalyticsScreen.kt:3337`); intet kap tilbage i filen | Ejeren fangede den med ét spørgsmål |
| `BLD-10` (program builder) | `MenuBorder` (`Theme.kt:494`) giver `BorderStroke(1.dp, SlateGray)` i mørkt og `null` i lyst; brugt på `ProgramBuilderScreen.kt:1244` | Statuslinjen stod `BLOCKED — afventer ejeren` i otte dage. Lukket nu af `agents/pb-kontrast-settingrow` |
| `IronLogSettingRow`-manglen i program builderen | **Manglen findes ikke.** Fire af fem rækker har `onClick` (`:666`, `:702`, `:765`, `:788`); den femte (`:722`, "Rotation length") er en stepper, som ikke skal være klikbar | Komponentens dokkommentar siger den blev skrevet **til** program builderen og forfremmet til settings. Settings-handoffens §6 antog den omvendte retning og var forkert allerede da den blev skrevet |

Den sidste er den vigtigste at forstå: **at et kaldsted eksisterer, er ikke det samme som at
manglen er der.** Posten blev skrevet ud fra en antagelse om hvem der arvede komponenten fra hvem,
og ingen åbnede filen. Dokkommentaren stod der hele tiden.

### Hvad der reelt er åbent

Efterprøvet i kilden 2026-08-21, hver række med sin søgning:

| Punkt | Hvor | Status |
| --- | --- | --- |
| Analytics `Q4`, `Q5` | `docs/analytics/qa-report.md:164-165` | `[LUKKET 2026-08-24 — ejerens beslutning: enheds-efterbillederne udgår (optagelse afsluttet); dommene i qa-reporten står]` |
| `A17`s TalkBack-ordlyd | `docs/ai-studio/qa-report.md` | `[LUKKET 2026-08-24 — ejerens beslutning: verificeret i accessibility-træet; oplæsning kan ikke måles på ejerens telefon (regel 30), kravet frafaldt]` |
| `PSM-03`s hørbare halvdel | `postsessionsheet-metrics` §17 | `[LUKKET 2026-08-24 — ejerens beslutning: frafaldt endeligt (regel 30); aldrig PASS]` |
| `docs/settings/` | `owner_decisions.md:37,41,97,101` | `[LUKKET 2026-08-24 — rækken var forældet: alle fire punkter er allerede [LUKKET 2026-08-21] i kilden (S4, BK-Q3, BK-Q4)]` |
| `verifyDesign`s seks goldens | se ovenfor | `[LUKKET 2026-08-24 — genoptaget; verifyDesign grøn siden 2026-08-21 (baseline 919-rækken)]` |
| `logging` `L6` | `docs/logging/implementation_log.md:225` | `[LUKKET 2026-08-21 — præmissen modsiges af kilden; efterprøvning i implementation_log.md:442]` |
| `program-builder` `BLOCKED` | `docs/program-builder/implementation_log.md:255` | `[LUKKET 2026-08-24 — BLD-10 lukket 2026-08-13, flippet 2026-08-21; filen har ingen øvrige åbne statuslinjer]` |
| `modelsheet-loggings` | `qa-report.md:312-319` | **HELT LUKKET** — historiske domme, uændret med rette |
| `modelsheet-program-builder` | `qa-report.md:253,258` | `[LUKKET 2026-08-24 — AC2 begge temaer + dumpet findes (08-21); AC6 led 2's hensigt anset opfyldt — kriteriet var skrevet mod View-systemet (ejerens beslutning)]` |

**`modelsheet-loggings` er færdig.** Alle fem forskelle er lukket, hver med sin søgning, i
skærmens egen appendede efterprøvning nederst i `qa-report.md`: forskel 1
(`stickyHeader(key = "program-${program.id}")`, `WorkoutCalendarComponents.kt:288`), forskel 2
(`grep -n "DateTimeFormatter" nav/IronLogScaffold.kt` → nul), forskel 3
(`git ls-files docs/modelsheet-loggings/` → alt tracked), forskel 4 + `S5` (omskrevet i handoff
v3 den 13. august). **Rækkerne `:312-319` som `open-items.sh` flager, er de historiske domme**,
og de står med rette uændret — de forklarer hvorfor hvert ID blev åbnet. Det er lærebogseksemplet
på hvorfor værktøjet ikke kan skelne: en append-only hovedbog SKAL beholde sin gamle dom.

**`modelsheet-program-builder` er længere fremme end både opgørelsen og jeg selv troede.**
Evidensporten er lukket — `review-evidence.md` findes (310 linjer, `e322840`), og `MS-03`/`AC3`
er lukket gennem text-overloaden i `IronLogButtons.kt:203`, hvis dokkommentar navngiver MS-03.
De to punkter der blev meldt tilbage som resterende, holder **ikke** ved eftersyn:

1. **AC2 led 2 er allerede lukket i BEGGE temaer** — `review-evidence.md:27` siger det
   (`5757a56`, 2026-08-13 14:34), og begge optagelser ligger på disk:
   `configurevolume-{lys,moerk}-bund-efter-runde2.png`.
2. **Dumpet findes.** `docs/modelsheet-program-builder/dump-autosyncrow-efter-tryk-runde3.xml`
   er tracked og 44.216 bytes ægte hierarki-XML. `review-evidence.md:124`s påstand om at
   *"der findes ingen `dump-*.xml` for denne skærm overhovedet"* er **forældet**.

   **Men AC6 led 2 kan ikke opfyldes som skrevet.** Kriteriet kræver en knude med
   `class="android.widget.Switch"`. Den findes ikke i dumpet og kommer aldrig til det: Compose
   eksporterer ikke den gamle widget-klasse. Til gengæld ligger kriteriets *hensigt* der —
   præcis én knude har `checkable="true" checked="true" clickable="true"`, på bounds
   `[88,726][992,858]`, og tekstknuden `"Auto-update weights"` (`[166,769][547,815]`) ligger
   inden i den. Det ER rækken, og den annoncerer sin tilstand. **AC'et er skrevet mod
   View-systemet og skal omskrives af skærmens reviewer** — det er ikke en manglende optagelse.

Ingen af de to `modelsheet`-skærme er efterprøvet af mig ud over det der står her, og jeg har
ikke skrevet i deres mapper.

### Kandidatfundet om Configure Volume

`MuscleTargetEditorSheet.kt:344` har slet ingen fodbjælke — knapperne er en almindelig `Row` i
indholdsstrømmen uden `Surface` og uden `shadowElevation`, mens de tre andre ark er
`Surface(shadowElevation = 8.dp).footerTopEdge()`. Der findes en plausibel grund (muskellisten
scroller i sin egen 450dp-boks), men den står ingen steder. **Worktreet
`configure-volume-footer` arbejder på det nu.**

## 1. Hvor du er

Projektet ligger nu på `C:\IronLog\`. Det lå indtil 2026-08-13 under
`C:\Users\thyge\OneDrive\Skrivebord\123\IronLog`. **Den gamle sti findes ikke mere.**
Har du en instruks, et script eller en note der peger derhen, er den forældet — ret den
frem for at genskabe mappen.

```
C:\IronLog\
    repo\                         <- hovedtræet. Gren: ux/fase-1. Integration + ejeren.
    training-product-review\      <- gren: agents/training-product-review
    readiness-tone\               <- gren: agents/readiness-tone
```

Alle tre er rigtige git-worktrees af samme repo. **`git worktree list` er facit, ikke denne
liste** — den er nu blevet forældet to gange, og en agent der stoler på den frem for på
kommandoen, leder efter en mappe der ikke findes.

**Opdateret 2026-08-14.** De seks agenttræer der stod her — `analytics`, `program-builder`,
`ai-studio`, `modelsheet-loggings`, `modelsheet-program-builder` og `settings` — er slettet fra
disk. **Deres grene lever stadig**, både lokalt og på origin, så intet arbejde er tabt: et slettet
worktree er en fjernet arbejdsmappe, ikke en fjernet gren. Skal du tilbage i en af dem, er det
`git worktree add C:\IronLog\<navn> agents/<navn>` og derefter `local.properties` kopieret ind fra
`repo\`, som er gitignoreret og maskinspecifik.

Et nyt træ **cuttes fra `ux/fase-1`**, ikke fra `origin/main` eller fra en søstergren. Det er
integrationsgrenen, og en forældet base er præcis det der efterlod `projekt-visibility-check` 193
commits bagud — se afsnittet nedenfor.

`projekt-visibility-check\` stod her indtil 2026-08-13 og findes ikke mere. Dens brugbare
halvdel — fire skærme der lukker åbne paneler ved scroll — blev skrevet af på toppen som
`8d51f5c` frem for merget, fordi grenen var 193 commits bagud og kaldte en viewmodel-metode
der siden var slettet. Grenen er væk fra origin; commit'en er bevaret som tagget
`arkiv/projekt-visibility-check`.

## 2. Arbejd i DIN worktree, ikke i `repo\`

Det er hele pointen med opsætningen, og den er ikke kosmetisk.

Indtil 2026-08-13 kørte alle agenter i ét arbejdstræ. Det gik galt to gange på én time,
i hver sin retning: en agents `git commit` tog en andens filer med, fordi et arbejdstræ
har **ét index** — og et `git push` publicerede en andens commits, fordi det har **én
gren**. Begge agenter fulgte reglerne i CLAUDE.md korrekt. Reglerne var ikke nok, fordi
problemet ikke var disciplin men delt tilstand.

Din worktree har sit eget index og sin egen gren. Så længe du bliver i den, kan du ikke
komme til at committe eller publicere en andens arbejde.

**Find din:** `git worktree list`, og gå til den der matcher din opgave. Er der ingen,
så spørg ejeren frem for at arbejde i `repo\`.

## 3. Regler du ikke kan gætte dig til

**Hvem gør hvad, og med hvilken skill, står i `AGENTS.md` under "Agent-modellen".** Læs den før du
planlægger — den er den eneste fil der ejer rollerne og rækkefølgen, og uden den udleder
hver session dem forfra. Rækkefølgen er: `AGENTS.md` → denne fil
→ `docs/arkitektur/PROJEKTKORT.md` → din skill.

`CLAUDE.md` i roden af din worktree er autoritativ og skal læses. Den følger med
checkouten, så den er der allerede. Fire ting derfra er værd at fremhæve, fordi de hver
især har kostet noget rigtigt:

- **Kør ALDRIG `connectedAndroidTest`.** Den afinstallerer appen bagefter og slettede
  ejerens fulde træningshistorik 2026-08-12 — 7.799 sæt tilbage til 2024. Regel 3b.
- **Rør ikke telefonen uden at spørge.** Den er ejerens fysiske enhed med rigtige data.
  Capture er læsning og er ok; tryk, scroll og navigation er ikke.
- **Kør både `testDebugUnitTest` og `assembleDebug`** efter enhver ændring i
  produktionskode. Unit-tests kompilerer kun `test`-kildesættet og beviser intet om
  ressourcer, manifest eller pakning.
- **Kør ikke to `./gradlew` samtidig på maskinen.** Separate worktrees fjerner
  cache-kollisionen, men ikke at tolv kerner skal deles. Tre samtidige builds er loftet
  her.

## 4. Efter et træk fra en anden agent

Grenene divergerer med vilje. Det er en fordel lige indtil de skal samles igen.

Merges tilbage til `ux/fase-1` sker i `repo\`, og **inspicér diffen før du stoler på
den** — CLAUDE.md regel 2 findes fordi en skødesløs merge her engang slettede en hel
værktøjsmappe uden at nogen opdagede det før længe efter.

## 5. Hvad der er i gang lige nu

| Skærm | Status |
| --- | --- |
| `ai-studio` | `[LUKKET 2026-08-24 — rækken var forældet]` Runde 1 implementeret, alle 11 ID'er lukket; A3/A6-efter-screenshots og den deaktiverede chippes kontrast er målt og lukket i `docs/ai-studio/handoffs/ai-studio-handoff.md` (A3 132 px = 48 dp begge temaer, A6 7 hele rækker ved faktor 0,65, A14-label 9,37:1 lyst / 5,96:1 mørkt; 13 ID'er lukket på måling eller dump). |
| `analytics` | Se `docs/analytics/`. |
| `program-builder` | Se `docs/program-builder/` — flyttet fra `docs/screens/` 2026-08-13. |
| `create-exercise`, `exercise-library`, `logging` | Handoffs findes, se de respektive mapper. |

**Alle skærmmapper hedder nu det samme:** `docs/<skærmnavn>/` i lowercase kebab-case.
`docs/screens/` findes ikke mere. Peger noget på den, er det forældet.

### Produktreviewet, 2026-08-14

Ved siden af skærmrunderne kører en analyse af appen som ét system:
`docs/product-review/`. Den er ikke en UX-runde og skriver aldrig kode — den spørger om
featurene hænger sammen, og hvor feedback-loopet knækker.

Nyeste er `2026-08-14-product-review-delta.md`. **Læs den før du kalder noget manglende** —
men læs den som den dagbog den er: rapporten er en dateret opgørelse og opdateres ikke
bagud, så dens statusfelter er allerede overhalet. Sådan står det ved dagens slutning:

| Lukket siden deltaet blev skrevet | Hvordan |
| --- | --- |
| `PR-09` | `ReadinessTone.ERROR` → `WARN`, ingen ordlyd rørt |
| `FGC-01` | Form Gap-**grafen** fjernet, tallet beholdt. A10 markeret SUPERSEDED |
| `PR-03` | `WellnessSignal` bygget; wellness kan nu blokere `fatigueContradicted` |
| `PR-12` | Sidste præstation når swap-mode — i **loggens** `QuickExercisePickerSheet`, ikke i biblioteket. Se `SWP-01` nedenfor |
| `PR-11` | `weeklySets` og `estimatedTonnage` slettet fra `ProgramDao` |
| `SWP-01` | Bibliotekets swap-mode begravet, PR-12's linje flyttet til loggens picker |
| `MB-01` | På en maskine erstatter mærket ordet "Machine" i swap-arket |
| `PR-04` | Blokkens udfald som optælling af løftene, i Coach's Corner |

**`SWP-01` er værd at læse, også hvis du aldrig rører de skærme.** PR-12 blev bygget, testet med
seks grønne tests og merget — bag en gate der aldrig kunne være sand. `ExerciseLibraryScreen`s
`isSwapMode` afhang af nøglen `swapping_planned_id`, som ingen skriver. Fejlen var at koden blev
efterprøvet i kilden og ikke i sin kørselsvej. **Efterprøv derfor ikke bare at en gren findes,
men at noget når den** — `grep` efter hvem der *sætter* flaget, ikke kun hvem der læser det.
`docs/exercise-library/handoffs/exercise-library-handoff-swap-path.md` bærer hele forløbet.

**`PR-10` er lukket** af `a1d1423` — `ProgramBuilderViewModel.kt:223` kalder nu
`computeEffectiveTarget`, som lægger default'en ind *før* multiplieren. Alle ni kaldsteder
går gennem den ene definition.

Fundets forudsætning blev afgjort i koden, ikke mod data, og svaret var ikke det man gik ud
fra. Spørgsmålet var om nogen muskel overhovedet kan mangle en baseline. Det kan de, og på
ejerens telefon gjaldt det formentlig dem alle: `seedMuscleGroupTargets` skriver én række pr.
muskel, men **kun i `onCreate`**, og `MIGRATION_12_13` oprettede tabellen tom for databaser
der allerede fandtes. Ejerens base går tilbage til 2024, så den fik ingen rækker — de opstår
først når man selv gemmer i target-editoren. Antagelsen om at fundet ikke bed i praksis holdt
altså ikke; det bed på hver muskel der aldrig var redigeret i hånden.

**`comparePeriods.stagnationLevel` er afgjort 2026-08-19: den bliver liggende, som den er.**
Ejerens valg, og evidensen bag det er værd at have, så den ikke bliver genrejst hver runde.
Feltet SÆTTES to steder (`AnalyticsRepository.kt:348` og `:582`) og LÆSES ingen steder i
produktionskode — den sidste læser forsvandt da Exercise-fanen fik ét reading til at fodre
både ordet, prosaen og de to delta-fliser, og kommentaren på `AnalyticsViewModel.kt:1030`
forklarer hvorfor: fallbacken skiftede statistik præcis i den tilstand hvor data er tyndest.
En sletning ville være sikker — `evaluateStagnationStatus` bruges uafhængigt af
`detectStagnation` på `:543`, så intet ville blive forældreløst — men ti tests i
`AnalyticsRepositoryTest` beskriver feltets adfærd, og ejeren har valgt at beholde begge dele.
**Rejs den ikke som et fund igen.**

**PR-04's placering er OK 2026-08-19 — og var allerede lukket.** Denne linje sagde indtil nu at
den stod `[AUTO-BESLUTTET]` og manglede et efter-screenshot. Begge dele var forældet: placeringen
i Coach's Corner blev **omgjort 2026-08-17 af `#BTB-01`**, hvor dommen flyttede til Whole Body som
sit eget kort og `Block:`-præfikset udgik. Tilbagerulningen kostede præcis den ene `if`-blok og
den ene parameter posten havde forudsagt — første gang `[AUTO-BESLUTTET]`-køen faktisk fangede
noget. Ejeren har nu bekræftet den nuværende placering. **Analytics har ingen åbne
ejerbeslutninger tilbage.**

**`settings` havde to, og de blev overset indtil 2026-08-19** — BK-Q1 (ordlyden når en backup
ikke kan verificeres) og BK-Q2 (fuld typet afkodning, allerede afgjort på en måling). Begge er
nu godkendt af ejeren. **Hele `[AUTO-BESLUTTET]`-køen er dermed tom på tværs af alle skærme.**

To punkter i `docs/settings/owner_decisions.md` står stadig under "Ikke besluttet", og de er
udskudt med vilje, ikke glemt: **BK-Q3** — hvad en import skal gøre ved en ældre `dbVersion`;
feltet skriver det rigtige tal og har fortsat ingen læser. **BK-Q4** — ejerens fil af 2026-08-13
findes kun i repareret form ved siden af originalen.

**Læs køen på tværs af ALLE skærme, ikke én mappe.** Netop den fejl gjorde at settings-posterne
blev rapporteret som "ingenting tilbage" en hel dag: `grep -rn "AUTO-BESLUTTET - Kræver"
docs/*/owner_decisions.md` er søgningen, og et hit i prosa er ikke det samme som et i en
Status-linje.

`2026-08-14-ejersvar.md` bærer ejerens svar på de spørgsmål rapporten stillede; en beslutning
der kun er sagt, findes ikke for dig.

`reach_sweep.py` i repoets rod finder logik der beregnes og aldrig når UI. Den er en
**kandidatliste, ikke evidens** — efterprøv hvert hit i kilden. Rapporten forklarer hvorfor
den regel står der: et fund blev engang skrevet, testet og committet på en udledning ingen
havde efterprøvet, og måtte rulles helt tilbage.

## 6. Én ting der ikke er løst

Captures i `docs/*/screenshots/` er PNG, men flere af dem er **konverteret fra JPG**, og
en konvertering gendanner ikke det JPEG smed væk. Det er efterprøvet: fire punkter probet
i både den gamle JPG og den nye PNG gav identiske værdier.

Skal du måle pixels, så hent nye med `adb exec-out screencap -p` direkte fra enheden — og
spørg ejeren først, jf. punkt 3. En konverteret fil ser ud som om kravet er opfyldt uden
at være det.
