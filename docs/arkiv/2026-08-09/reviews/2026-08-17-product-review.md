# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-17, i worktree'et `agents/delta-2` (cuttet fra `ux/fase-1` @ `44d720e`).
Baseline er `2026-08-14-product-review-delta.md`, som står urørt.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.claude/skills/training-product-review/SKILL.md` er **læst fra disk og fulgt derfra** —
sessionen begyndte før skillen blev ændret, så et `Skill`-kald ville risikere `Unknown skill`.
Fravalgt: `ux-review` / `ui-builder` / `ux-qa` (enkeltskærms-pipeline, og denne kørsel skriver ikke
kode), `ui-measure` (dens pixel- og kontrasthalvdel kræver en enheds-capture; målingerne herunder
er på kildekonstanter og på backup-JSON'en), `run-ironlog` (enheden er forbudt for denne rolle).

**Verificerede tal, ikke huskede.** `docs/baseline.md:70` → `:89`: **708 → 793 tests** siden
delta-rapportens merge, altså **+85** (ikke 86). Nitten agentgrene merget i samme spænd.

---

## Status på hvert tidligere ID

| ID | Status | Evidens |
| --- | --- | --- |
| **PR-01** | `LUKKET` | Uændret. `grep -rln "Calculatefatiguewarningusecase\|SuggestLoadUseCase" app/src --include=*.kt` → ét hit, en kommentar i `WorkoutDao.kt`. Ingen use-case, ingen kalder |
| **PR-02** | `LUKKET` | Samme søgning. Fravalgt af ejeren, ikke bygget |
| **PR-03** | `LUKKET` **på kæden, `ÅBEN` på tærsklen** | Bygget og nåelig: `WellnessSignal.compute` kaldes `AnalyticsViewModel.kt:583` fra `setupReadinessFlow`, lander på `_wellness` (`:586`), går ind i `combine`(`:944`) → `loadInsights` → `verdictFor(wellnessElevated, wellnessReliable)` (`:1034-1035`) → `ReadinessAdvisor.kt:95,98,185`. **Men grenen har aldrig kunnet fyre på ejerens data — se PR-13** |
| **PR-04** | `LUKKET` | Bygget og nåelig: `BlockOutcome.line(tally(readings))` (`AnalyticsViewModel.kt:1103`) → `uiState.blockOutcome` → `AnalyticsScreen.kt:485-493`, øverst på **Whole Body**-fanen (flyttet dertil af BTB-01). Programmet kommer fra `_activeProgramId`, som **skrives** `:404` fra `trainingProgramRepository.getActiveProgramFlow()` — ikke et flag uden skriver |
| **PR-05** | `LUKKET` | Ejerbeslutning 2026-08-14. Ikke rørt |
| **PR-06** | `LUKKET` **— men se PR-15** | `BackupAgeLine` (`WorkoutSessionComponents.kt:1653`) renderes `:1776`, nu med `BACK UP`-knap efter ejerens omgørelse (`docs/postsessionsheet-metrics/owner_decisions.md`). Linjen måler backuppens **alder**, aldrig dens **gyldighed** |
| **PR-07** | `LUKKET` | `RelativeStrengthCard`, `AnalyticsScreen.kt:454`. Den stiplede kropsvægtslinje er godkendt uden forbehold 2026-08-17 (`2026-08-17-ejersvar.md` sp. 2) |
| **PR-08** | `BORTFALDET` | Trukket tilbage 2026-08-14. Genrejses ikke |
| **PR-09** | `LUKKET` — **må ikke genrejses** | Ejeren valgte **A alene** 2026-08-14, B og C `[FRAVALGT FOR NU]` (`docs/analytics/owner_decisions.md:520-538`). Efterprøvet i kilden: `ReadinessAdvisor.kt:199-203` er WARN, og deload-ordene står der stadig. **Den uoverensstemmelse er ejerens valg, ikke et overset punkt** |
| **PR-10** | `LUKKET` | Bygget (`a1d1423`): `ProgramBuilderViewModel.kt:223` kalder nu `computeEffectiveTarget(m, baselines[m], multiplier)`. Tilsidesættelsen af *"Spørg. Ret ikke."* er godkendt (`docs/program-builder/owner_decisions.md`, `[LUKKET 2026-08-17]`). **Ejeren har besluttet at seede `muscle_group_targets`** — `[EJER-BESLUTTET]`, implementeringen udtrykkeligt ikke udført. Efter seeding bortfalder grenen helt |
| **PR-11** | `LUKKET` | `grep -rn "weeklySets\|estimatedTonnage" app/src --include=*.kt` → **0 hits**. Begge subqueries slettet |
| **PR-12** | `LUKKET` | Linjen når frem, og swap-tilstanden er nåelig. Skriveren findes: `swappingPlannedExerciseId = plannedExId` (`WorkoutCalendarScreen.kt:669`) i `onSwap`, som kommer fra rækkemenuen (`WorkoutSessionComponents.kt:464` → `WorkoutSessionScreen.kt:228`). `grep "swapping_planned_id"` → **0 hits**, den døde nøgle er væk. E5 gav linjen til **begge** tilstande (`QuickExercisePickerSheet.kt:357`) |

**Alle tolv er lukkede.** Ingen regressioner fundet. Det er første kørsel uden en eneste `ÅBEN`
fra forrige rapport — og derfor den kørsel, hvor værdien ligger i det nye, ikke i optællingen.

---

## 1. Dom

**B — et træningsværktøj, med den ene fod i C. Uændret placering, uændret optælling.**

Fase 4b's optælling går fra 7 `STØTTET` / 3 `DELVIST` / 0 `UNÅELIG` / 3 `USTØTTET` til
**7 / 3 / 0 / 4**. De tre bevægelser bag det uændrede tal er dog reelle: *"byt en øvelse ud?"* er
rykket fra `DELVIST` til `STØTTET`, *"virker blokken?"* har fået sin dom-halvdel gjort programbred,
og der er kommet **én ny beslutning ind i tabellen, som appen svarer forkert på** — *"kan jeg
gendanne min historik?"* (PR-15).

Den ærlige læsning af tolv runder: **appen er blevet mere præcis, ikke mere kapabel.** Det er ikke
en kritik — hver runde lukkede noget, der var åbent. Men den ene runde, der tilføjede en *ny*
domskanal (PR-03, wellness som input til dommen), er **målt inert på ejerens egne data**: tærsklen
er aldrig blevet nået i hele den besvarede historik (PR-13). Kategorien `UNÅELIG` er stadig tom, og
det er den rigtige måde at sige det på — men PR-13 er dens nabo: en gren der er fuldt nåelig i
koden og alligevel aldrig fyrer.

**Undersøgt i denne kørsel:** alle ti `owner_decisions.md`; `2026-08-17-ejer-koe.md` og
`2026-08-17-ejersvar.md`; hele diffen `150a99c..HEAD` i `app/src/main/java` (27 filer);
`WellnessSignal`, `BlockOutcome`, `ReadinessAdvisor`, `ReadinessTrend`, `FormGapCalculator` i deres
helhed; kaldsvejene for PR-03, PR-04 og PR-12 fra skærm og ned; `BackupRepository`,
`BackupViewModel`, `BackupScreen`; `tools/reach_sweep.py` kørt og de otte mest lovende hits efterprøvet i
kilden; backup-JSON'en analyseret programmatisk.

**`ui/components` + `ui/theme` — og et tal, der skal rettes.** Antagelsen i opgaven var +270
uundersøgte linjer. **Målt mod commits frem for mod rapportteksten er det +80:** ved
delta-rapportens egen commit (`150a99c`) stod de på 3.076 / 1.021, i dag på 3.117 / 1.060.
De 190 øvrige linjer landede *mellem* rapportens måling og dens commit. Jeg har læst alle 80 nye
linjer (`formatRecencyBucket` og `lastPerformanceLabel` i `Formatters.kt`, `Modifier.footerTopEdge()`
i `Theme.kt`) og kørt den samme målrettede søgning som 14.-august-kørslen over **hele** de to mapper:
domæne-imports er tre (`ExerciseDao`, `MuscleGroup`, `ReadinessTone`), og de eneste numeriske
tærskler er `formatRecencyBucket`s 7/30 (visningsbuckets, én definition delt af to skærme) og
farveramperne `Theme.kt:767` og `:814`. **Samme konklusion som sidst: indkodning, ikke capability.**
Det er en søgning, ikke en fuld læsning.

**Ikke undersøgt:** `AiReportEngine` er kun søgt i (`sleep`/`stress`/`fatigue`/`bodyweight`), ikke
læst — den er uændret siden delta-rapporten. Migrationer er ikke læst. Ingen fund er verificeret på
enheden.

### Fase 3 — datatilgængelighed

**Backuppen er den samme fil som forrige kørsel brugte** (`ironlog-backup-2026-08-13.json`, 6,2 MB,
`exportedAtMillis` = 2026-08-14T09:09 UTC, nyeste sæt 2026-08-13). **Udfyldningsgraderne kan derfor
ikke give et delta**, og gengives kun så tallene står ét sted:

| Felt | Hele historikken | Seneste 8 uger |
| --- | --- | --- |
| `bodyweightKg` | 355/453 (78,4 %) | 35/36 (97,2 %) |
| `sleepQuality` / `lifeStress` / `sessionFatigueRating` | 72/453 (15,9 %) | 36/36 (100 %) |
| Gennemførte sæt med RPE | 895/7.633 (11,7 %) | — |

**Tre målinger er derimod nye**, fordi de måler gates der ikke fandtes 14. august:

- **`WellnessSignal`s pålidelighedsgate klares let.** De otte trailende sessioner (02.–13. august)
  bærer alle tre svar; 8 ≥ `MIN_ANSWERED_SESSIONS = 3` og andelen er 100 %.
- **`ELEVATED_THRESHOLD = 6,5` klares aldrig.** Se PR-13.
- **Form Gap'ens RPE-compliance holder på de aktuelle løft.** Pr. øvelse, top-sæt pr. session,
  trailende 8: **28 af 30 løft trænet inden for de sidste otte uger (93 %) klarer
  `RPE_RELIABLE_THRESHOLD = 50`**. Over alle 67 løft med et vindue er det 40 (60 %) — forskellen er
  historik, ikke nutid. `fatigueReliable` er altså **sand** på det, der faktisk trænes, og
  `formGapLow`/`fatigueCorroborated` er levende grene. Det er forudsætningen for at PR-13 betyder
  noget: wellness-siden er den halvdel der er død, ikke Form Gap-siden.

---

## 2. Kerne-loop

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──╳─► ADJUST ──╳─► PROGRESS
 │                                │                          ▲
 │                                └── nu program-bredt ───────┘
 └── manuel blokvalg ◄────────────────╳──── ingen vej fra dommen tilbage
 │
 └──► BACKUP ──╳─► RESTORE          (nyt brud, PR-15)
```

1. **UNDERSTAND → ADJUST** — uændret, og fortsat *accepteret* (PR-05, PR-09). Dommen konstaterer;
   handlingen er manuel. Det er ejerens valg og ikke et fund.
2. **MEASURE → UNDERSTAND** — den ene halvdel, der blev bygget siden sidst (PR-03), er koblet
   korrekt hele vejen, men **måler aldrig noget** på ejerens data (`WellnessSignal.kt:57` mod den
   målte fordeling, PR-13).
3. **UNDERSTAND er ikke længere kun per-øvelse** — `BlockOutcome` dømmer program-bredt
   (`AnalyticsScreen.kt:485`). Men dommen er en **optælling uden navne**: hvilke løft der er i
   fremgang og hvilke der er tilbage, beregnes og kasseres i samme funktion (PR-14).
4. **NYT BRUD: DATA → BACKUP → RESTORE.** Appen fortæller hvor gammel backuppen er, aldrig om den
   kan læses. Den ene fil, der findes, kan ikke parses (PR-15).

### Decision Mapping (Fase 4b)

| Beslutning | Horisont | Klass. | Evidens |
| --- | --- | --- | --- |
| Hvilken vægt på stangen? | Nu | `STØTTET` | `buildTargetDisplay`, `WorkoutPageBuilders.kt:104` → `WorkoutSessionComponents.kt`. `Plan:`-linjen bærer nu selve vægten når anchor'en kendes (`:124`, BUG-006) |
| Hvad løftede jeg sidst? | Nu | `STØTTET` | `completedSummary`, `WorkoutPageBuilders.kt:48`; `buildNextSessionDisplay`, `:81` |
| Er jeg for træt til dette sæt? | Nu | `USTØTTET` | Logikken slettet efter ejerens valg (PR-01). Uændret |
| Hvor lang pause? | Nu | `DELVIST` **og sådan bliver det** | Én global værdi. Ejerbekræftet 2026-08-14 |
| Kør som planlagt, skalér ned, eller aflys? | I dag | `USTØTTET` | Wellness spørges efter sessionen. Bevidst fravalgt (PR-02) |
| Byt en øvelse ud? | I dag | `STØTTET` **(var `DELVIST`)** | Rækkemenu → `onSwap` → `swappingPlannedExerciseId` (`WorkoutCalendarScreen.kt:669`) → `QuickExercisePickerSheet` med muskelfaner, udstyrsfilter og `"Last: 100×5 · 12d ago"` (`:357`). Restgabet er substitutions-*ligheden*, ikke historikken — se PR-16 |
| Er jeg på pace i rotationen? | Denne uge | `STØTTET` | Uændret |
| Skal vægten op eller ned på dette løft? | 4-8 uger | `STØTTET` | `ProgressionEngine` → `targetDisplay`. BUG-006 gav cellen forrang, så dommen måles mod det tal skærmen viser |
| Skal jeg deloade nu? | 4-8 uger | `DELVIST` **og sådan bliver det** | `ReadinessAdvisor.kt:199-203`; handlingen manuel. Accepteret pris (PR-05, PR-09) |
| Leverer mit program nok volumen pr. rotation? | Flere måneder | `STØTTET` | `PlannedVolumeSummary`. PR-10 gav de tre kaldere én definition (`computeEffectiveTarget`) |
| Virker blokken? | Flere måneder | `DELVIST` | **Dom-halvdelen er nu programbred** (`BlockOutcome`, `AnalyticsScreen.kt:485`). Handlings-halvdelen er manuel og ejerens valg |
| Skal en øvelse ud af programmet? | Flere måneder | `USTØTTET` | Ingen rangering. **Delene beregnes nu og kasseres** — se PR-14 |
| Er jeg blevet stærkere? | Langsigtet | `STØTTET` | `RelativeStrengthCard` + `StrengthCard` + `RecentPrsCard` |
| **Kan jeg gendanne min historik?** | Langsigtet | `USTØTTET` **(ny)** | `BackupAgeLine` siger alder, ikke gyldighed. Den eneste backup på disk parser ikke — PR-15 |

---

## 3. Fund

| ID | Titel | Evidens | Hvorfor det betyder noget | Forslag | Prio |
| --- | --- | --- | --- | --- | --- |
| **PR-15** | Backup-eksporten trunkerer ikke filen, og den eneste backup kan ikke læses | `BackupRepository.kt:42`: `context.contentResolver.openOutputStream(uri)` — **uden mode**, altså `"w"`, som for SAF-dokumenter ikke er garanteret at afkorte. `BackupScreen.kt:101` foreslår **samme filnavn hele dagen** (`ironlog-backup-${LocalDate.now()}.json`). **Målt på filen:** `ironlog-backup-2026-08-13.json` indeholder ét gyldigt JSON-dokument (tegn 0–6.234.981: 152 øvelser, 463 sessioner, 7.801 sæt, 11 muskelmål) efterfulgt af **11.161 tegn rest** fra en anden, længere eksport (21 sæt-rækker, id 911017–911061, hvor det læsbare dokuments højeste er 911025). `json.load` fejler med `Extra data` ved tegn 6.234.988 | Rammer *"kan jeg gendanne min historik?"* — den beslutning hele CLAUDE.md regel 3b findes for. `importBackup` (`:51`) bruger `Json.decodeFromString`, som kræver EOF efter topniveau-værdien; filen ville altså **fejle ved restore**, og fejlen ville først vise sig den dag den skulle bruges. `lastBackupAt` stemples når `write` ikke kaster (`BackupViewModel.kt:36`) — ikke når filen kan læses. PR-06's linje siger derfor "Last backup 4 days ago" om en fil, der ikke kan gendannes | **Først, uden en runde:** ejeren bør tage en frisk backup **til et nyt filnavn** i dag. **Data er ikke tabt:** de første 6.234.981 tegn er et komplet dokument og kan skæres fri med en teksteditor — men resten kan indeholde sæt, der ikke er i det. **Rør ikke filen automatisk.** Derefter tre ting, i den rækkefølge: (1) `openOutputStream(uri, "wt")`; (2) læs filen tilbage og parse den efter skrivning, før `setLastBackupAt` stemples; (3) et filnavn med klokkeslæt, så to backups samme dag ikke er samme dokument. **(2) er den vigtige** — den gør stemplet til et bevis frem for en formodning | **Critical** |
| **PR-13** | Wellness-tærsklen er aldrig blevet nået, så PR-03's gren har aldrig kunnet ændre en dom | `WellnessSignal.kt:57` `ELEVATED_THRESHOLD = 6.5f`; `ReadinessAdvisor.kt:95` `wellnessBlocks = wellnessReliable && wellnessElevated`; `:98` `fatigueContradicted = formGapLow && !wellnessBlocks`; `:185` den nye gren. **Målt på `ironlog-backup-2026-08-13.json`:** sessionsmiddel = middel af de besvarede kanaler på 0-10-skalaen (`ReadinessTrendCalculator.stressOnScale` / `sleepDebtOnScale`). De trailende 8 giver **5,48**. Over hele den besvarede historik: **65 rullende 8-vinduer, max 6,04, middel 5,31 — 0 af 65 ville have klaret 6,5.** Enkeltsessioner over 6,5: 7 af 72 | Rammer *"skal jeg deloade nu?"*. Kæden er bygget, testet (11+6 tests) og fuldt nåelig — og har aldrig kunnet ændre et ord på skærmen. Det er ikke SWP-01's fejlform (et flag uden skriver); det er den næste: **en nåelig gren bag en tærskel, data ikke når op til.** Den bliver ikke fanget af nogen test, fordi testene med rette bruger konstruerede værdier | **Ikke "sænk tærsklen".** Tallet er ejerens (D2), og både `WellnessSignal.kt:52-57` og `owner_decisions.md:836` siger allerede ligeud at det er et gæt, aldrig målt mod data — **dette er den måling, forbeholdet efterlyste, ikke gættet læst tilbage som et fund.** Beslutningen er ejerens: enten flyttes tærsklen ned mod den observerede fordeling (max 6,04), eller også accepteres grenen som et værn mod en tilstand ejeren endnu ikke har været i — og så bør det stå skrevet, så næste runde ikke tror den virker | **High** |
| **PR-14** | Blokdommen beregner hvert løfts udfald og smider identiteterne væk | `AnalyticsViewModel.kt:1096-1102` kører `detectStagnation` for **hvert distinkt løft** i det aktive program og har dermed en `List<StagnationReading>` med både status og løft-id. `BlockOutcome.tally` (`BlockOutcome.kt:52-66`) reducerer den til tre `Int`. `uiState.blockOutcome` er en `String?` (`:134`). Løft-identiteten forlader aldrig funktionen | Rammer *"skal en øvelse ud af programmet?"* (`USTØTTET`) og *"virker blokken?"* (`DELVIST`). Løfteren læser "4 of 6 lifts progressing, 2 down" og kan ikke se **hvilke to** — svaret skal samles ved at bladre gennem hvert løft på Exercise-fanen og huske. Det er den dyreste kategori i denne rapport: værdien er allerede beregnet | **Ikke en ny beregning, en ny visning — og mønsteret findes allerede på samme fane.** `RecentPrsCard`s `onSelectPr` (`AnalyticsScreen.kt:549-566`, A3) vælger løftet og swiper til Exercise-fanen. Samme greb på de løft, der tælles som "down", ville lukke afstanden uden ny logik og uden en ny skærm. **Det er stadig en konstatering, ikke en foreskrivning** — ejerens stående regel fra 2026-08-14 er ikke i vejen for at navngive, kun for at anbefale. Kræver en handoff: BTB-01 viste, at netop dette korts placering og scope er ejerens | **High** |
| **PR-16** | Øvelsesmodellen bærer tre felter uden læsere — og ét af dem har rigtige data | `Exercise.kt:20` `defaultCues`, `:22` `movementPattern`, `:25` `sledWeightKg`. `grep -rn "defaultCues" app/src/main` → 126 hits: 124 i `ExerciseSeedData.kt`, ét i entiteten, ét i `Migration_24_25`. **Nul i `ui/`, nul i `data/repository/`, nul i tests.** `movementPattern` og `sledWeightKg`: 2 og 6 hits, alle i entitet + migrationer — **ingen skriver dem.** Målt i backuppen: **62 af 152 øvelser bærer rigtige cues**, `movementPattern` er null på 152/152, `sledWeightKg` er 0 på 152/152 | Rammer *"byt en øvelse ud?"*. `movementPattern` er præcis den akse, en substitution burde matche på — og kolonnen findes, tom, siden skema 25. `defaultCues` er den modsatte fejl: rigtige data på 62 øvelser, som ingen skærm nogensinde har vist | **Tre forskellige svar, ikke ét.** `movementPattern` og `sledWeightKg`: ingen skriver, ingen data, **slet dem** — jf. husreglernes §4, søgningen står ovenfor. `defaultCues` er et produktvalg og **ikke oplagt at vise**: målgruppen er erfarne løftere, og "Bulldog grip" på Bench Press er præcis den slags linje regel 26 fjerner. Den billige udgave er at spørge, om cues overhovedet skal blive i modellen | Low |

---

## 4. Findes allerede, når aldrig frem

Listen er kortere end sidst — tre af fem poster er lukket ved bygning eller sletning.

| Hvad | Hvor | Vurdering |
| --- | --- | --- |
| Per-løft-status bag blokdommen | `AnalyticsViewModel.kt:1096-1102` → `BlockOutcome.kt:52` | **Rapportens billigste værdi.** Beregnet ved hver indlæsning, kasseret i samme funktion (PR-14) |
| `defaultCues` | `Exercise.kt:20`, `ExerciseSeedData.kt` | 62 øvelser bærer rigtig tekst; nul læsere (PR-16) |
| `maxCreatedAt` | `ExerciseDao.kt:34` | **Lukket.** Selectes nu ud som `lastPerformedAt` og bærer `"· 12d ago"` i pickeren |
| `getBlockPRForExercise` | `WorkoutDao.kt:678` | Uændret, nul kaldere. Ejerbeslutning R7 står stadig i vejen for at vise et estimat som PR |
| `getExerciseUsageCount` | `ExerciseDao.kt:78` | Uændret, nul kaldere |
| `comparePeriods.stagnationLevel` | `AnalyticsRepository.kt:47` | Uændret: seks hits i `main/`, alle deklaration/beregning/tilskrivning, **nul læsere**, ti tests. Venter stadig på ejeren — PR-04's handoff sagde udtrykkeligt *"rør det ikke i denne runde"* |
| `ReadinessTone.ERROR` | `ReadinessAdvisor.kt:17` | **Begrundelsen er udløbet.** KDoc'en `:8-15` beholder konstanten fordi *"den skala den var reserveret til, findes ikke endnu — en dom på tværs af løft"* og henviser til *"open finding PR-04"*. PR-04 er bygget; `BlockOutcome` **er** dommen på tværs af løft, og den bærer med vilje ingen tone. Eneste reference er `Theme.kt:821`. Ikke et produktfund — men en kommentar, der nu vil vildlede den næste agent |

---

## 5. Do Not Build

Uændret fra delta-rapporten, med to tilføjelser og én skærpelse:

- **Et andet fatigue-tal på log-skærmen.** Stadig den klareste.
- **Streaks, badges, XP, "workouts denne måned".** Goodhart i ren form.
- **Én samlet "readiness score".** `ReadinessTrend.kt:36-41` argumenterer for tre adskilte kanaler.
- **En LLM-coach inde i appen.** AI-fanen blev fjernet med den rigtige begrundelse.
- **Sæt-niveau noter igen.** `MIGRATION_36_37` fjernede dem.
- **Hypertrofi-volumenanbefalinger (12-20 sæt/uge).** Afvist i `MuscleGroupTarget.kt:17-21`.
- **Automatisk blokfremrykning.** Bekræftelsesdialogen er billig.
- **`getBlockPRForExercise` som synlig "block PR".** Den returnerer et estimat; R7 fjernede dét.
- **En dublér-knap eller programsammenligning på programlisten.** Enkeltbruger-app.
- **NYT — teknik-cues på log-skærmen eller i pickeren.** `defaultCues` findes og er fristende at
  koble til (PR-16). Men målgruppen er erfarne løftere, linjen ville stå på hver række uden at
  ændre en beslutning, og regel 26's test — *ville denne linje overleve at blive slettet?* — svarer
  ja. Vis den kun hvis ejeren beder om det.
- **NYT — automatisk backup i baggrunden, som svar på PR-15.** Fristende og forkert rækkefølge: en
  automatik, der skriver via den samme utrunkerede sti, producerer bare flere ulæselige filer
  hurtigere. **Ret skrivningen og verificér den først.** Om der derefter skal automatiseres, er en
  separat beslutning.
- **SKÆRPET — en ny "wellness score" eller en fjerde kanal, som svar på PR-13.** Problemet er ikke
  for få kanaler; det er én tærskel, der aldrig nås. En ny beregning ville skjule det.

---

## 6. Spørgsmål til ejeren

Ejer-køen var tom ved kørslens start (22 → 6 → 4 → 0, `2026-08-17-ejersvar.md`). Disse fire er nye.

1. **Har du en anden backup end `ironlog-backup-2026-08-13.json`?** Det er det eneste, der afgør,
   om PR-15 er en akut sag eller en fejl i en sti. Jeg har kun kigget i `Downloads`. **Uanset svaret:
   tag en frisk backup til et nyt filnavn, før noget andet.**
2. **`ELEVATED_THRESHOLD = 6,5` — flytte den, eller lade den stå som et værn?** Målingen er nu
   lavet: 0 af 65 vinduer over hele din besvarede historik når 6,5, og maksimum er 6,04. Begge svar
   er forsvarlige; det tredje — at lade den stå uden at vide det — er det ikke.
3. **Skal blokdommen kunne navngive de løft, den tæller?** PR-14. Din stående regel forbyder
   anbefalinger, ikke navne — men BTB-01 viste, at kortets scope er dit valg, ikke en runde-detalje.
4. **`defaultCues`: vise, beholde eller slette?** 62 af dine 152 øvelser bærer rigtige cues, som
   ingen skærm har vist nogensinde.

**Én kandidat, ikke et fund — som koordinatoren bad om at få vurderet.** Projektet har fem
Roborazzi-goldens, men **kun én test måler en bredde** (`BlockOutcomeLineTest.kt:100`, 328,7dp målt
på det rendrede layout). En golden fanger at et billede ændrer sig, ikke at et tal er udledt
forkert; 327dp-fejlen overlevede præcis dér. **Det er ikke et fund i denne rapports forstand** — det
rammer ingen navngiven beslutning i Fase 4b, og de to budgetter, det kunne have ramt, er efterprøvet
i orden: 35 og 115 er målt på enheds-captures (`docs/baseline.md:83`, `ReadinessAdvisor.kt:62-72`) og
håndhævet af `ReadinessAdvisorTest.kt:419` og `:453`. Eksponeringen er den *næste* streng, ikke en
nuværende fejl. Hører i en værktøjs-runde, ikke her.

---

**Rapporteret ærligt:** jeg har ikke rørt enheden, ikke kørt et build og ikke skrevet kode. Fase 3's
udfyldningsgrader er de samme tal som forrige kørsel, mod den samme fire dage gamle fil — kun de tre
gate-målinger er nye. PR-15's årsagsforklaring (manglende `"wt"`) er **stærkt indiceret, ikke
bevist**: jeg kan ikke køre eksporten, og jeg kan ikke udelukke at filen er blevet beskadiget uden
for appen. Det, der **er** målt, er at filen ikke parser, og at skrivestien ikke beder om
afkortning. `AiReportEngine` er søgt i, ikke læst. Migrationer er ikke læst.

Gemt i: C:\IronLog\delta-2\docs\product-review\2026-08-17-product-review.md
