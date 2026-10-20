# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-19, i hovedtræet `repo/` på `ux/fase-1` @ `879a8f9`. Baseline er
`2026-08-17-product-review.md`, som står urørt.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.claude/skills/training-product-review/SKILL.md` er **læst fra disk og fulgt derfra**.
To agenter blev sat på opgaven først og døde begge på en session-grænse ved Fase 0; ejeren bad
derefter kørslen foregå i hovedsessionen. Fravalgt: `ux-review` / `ui-builder` / `ux-qa`
(enkeltskærms-pipeline; `postsessionsheet-metrics` kører netop nu en sådan runde i
`agents/postsession-runde2` og er derfor ikke vurderet her), `ui-measure` (ingen capture at måle
på), `run-ironlog` (enheden er forbudt for denne rolle).

**Testtal, læst fra den fil der ejer det:** `docs/baseline.md:125` → **876 tests / 69 suites** på
`ux/fase-1`. Ikke citeret fra en rapport.

---

## Denne kørsels rækkevidde — læs den før tallene

Det er en **smal delta**. Den efterprøver forrige rapports seksten ID'er i kilden og kører Fase 3
forfra på en friskere backup. Den **re-deriverer ikke Fase 1 og 2.**

**Fase 4b ER genudledt — men i tillægget nederst, skrevet efter resten.** Sektion 1's optælling
herunder er stadig den bårne fra 17. august; den målte står i tillægget, og de to er ikke
sammenlignelige. Læs begge, eller læs tillægget.

Grunden er ærlig frem for principiel: budgettet gik til at efterprøve de fund, der stod åbne, og
til at måle det, ingen havde målt. En optælling, jeg ikke har genudledt, ville se ud som evidens
uden at være det.

**Undersøgt:** alle seksten tidligere ID'er i kilden med søgning pr. stk.; `BackupRepository`,
`BackupViewModel`, `BackupScreen`; `WellnessSignal.compute` og `ReadinessTrend`s to skalaer i deres
helhed; `BlockOutcome` + kaldsvejen til `AnalyticsScreen`; `MuscleGroupTargetSeed`;
`durationMinutes`' skrive- og læsesti; `ironlog-backup-2026-08-17.json` analyseret programmatisk.

**Ikke undersøgt:** `AiReportEngine` (uændret siden 14. august, hverken læst eller søgt i denne
gang). Migrationer. `ui/components` og `ui/theme`. Fase 2's afhængighedskort. `tools/reach_sweep.py` er
ikke kørt. Ingen fund er verificeret på enheden.

---

## Status på hvert tidligere ID

| ID | Status | Evidens |
| --- | --- | --- |
| **PR-01, PR-02, PR-05, PR-08, PR-09** | `LUKKET` | **Båret uændret fra 17. august, ikke efterprøvet igen.** Alle fem er ejerbeslutninger eller fravalg, ikke kode der kan drive |
| **PR-03** | `LUKKET` | Kæden var lukket i forvejen, og tærsklen blev afgjort 2026-08-17. Se PR-13 |
| **PR-04** | `LUKKET` | Uændret. Se dog PR-17: konstantens KDoc påstår stadig at PR-04 er åben |
| **PR-06** | `LUKKET` | Uændret. Linjen måler backuppens alder — men stemplet er nu et bevis, se PR-15 |
| **PR-07, PR-11, PR-12** | `LUKKET` | Båret uændret fra 17. august |
| **PR-10** | `LUKKET` | `a1d1423` uændret. Seedingen ejeren besluttede er **bygget** (`MuscleGroupTargetSeed.kt:15`, registreret `DatabaseModule.kt:41`). Se PR-18 for hvad den ikke dækker |
| **PR-13** | **`LUKKET 2026-08-17 — ejerens tal`** | **Denne kørsel kaldte den først `ÅBEN`, og det var forkert.** Efterprøvningen gik på om konstanten var rørt i koden — det er den ikke — frem for på `docs/analytics/owner_decisions.md:882-911`, som skillens Fase 0 kræver læst FØRST. Ejeren afgjorde 2026-08-17 at tallet **bliver** 6,5, og målingen står allerede i KDoc'en. Min måling på den friskere backup er derfor en uafhængig reproduktion, ikke en genåbning — se sektion 3 |
| **PR-14** | **`LUKKET`** | Bygget og nåelig hele vejen: `BlockOutcome.kt:27` `data class BlockLift`, `:129-132` `liftIds.zip(readings)` → `AnalyticsViewModel.kt:1093` `blockLifts = block.lifts` → `uiState.blockLifts` (`:142`) → `AnalyticsScreen.kt:528` → `:2056` `if (blockLifts.isNotEmpty())` → `:2072` `BlockLiftRow(onClick = { onSelectLift(lift.exerciseId) })`. Præcis det greb fundet foreslog, og med samme mønster som `RecentPrsCard`. **+23 tests** (`docs/baseline.md:123`) |
| **PR-15** | **`LUKKET` — hele vejen** | Alle tre led bygget, og det vigtigste er verifikationen: `BackupRepository.kt:55` `openOutputStream(uri, "wt")`; `:57` `verifyWritten(uri, text)`, som både sammenligner længden (`:72`) og **parser filen tilbage** (`:78`); `BackupScreen.kt:42` filnavn med `yyyy-MM-dd-HHmmss` og `Locale.US`. `BackupViewModel.kt:39-44`: `setLastBackupAt` ligger i `onSuccess` og intet andet sted. **Målt på ejerens friske fil:** `ironlog-backup-2026-08-17.json` (6.270.229 bytes) parser rent — ét dokument, ingen hale |
| **PR-16** | **`LUKKET 2026-08-19 — ejerens valg: slet alle tre`** | `defaultCues`, `movementPattern`, `sledWeightKg` — 2, 2 og 6 hits uden for `ExerciseSeedData`, alle i entitet eller migration. Ejeren er oplyst om at de to første er tomme på 152/152 øvelser mens `defaultCues` bærer rigtig tekst på 62, og har valgt alle tre. Se `2026-08-19-ejersvar.md` |

**Ingen af forrige rapports ID'er er åbne længere.** To lukket ved bygning (PR-14, PR-15), én
(`PR-13`) var lukket af ejeren allerede 2026-08-17 og blev fejlagtigt genåbnet af denne kørsel, og
`PR-16` er afgjort i dag. Ingen regressioner fundet i det, der blev efterprøvet.

**Denne kørsels egne fund er også afgjort.** `PR-18` og `PR-19` er besvaret af ejeren 2026-08-19 —
begge *"lad det stå"*, begge med den risiko der følger skrevet ned. `PR-17` er en kommentarrettelse
uden ejerbeslutning. Svarene står i `docs/product-review/2026-08-19-ejersvar.md`; en beslutning der
kun er sagt, findes ikke.

---

## 1. Dom

**B — et træningsværktøj, med den ene fod i C. Uændret placering.**

Fase 4b's optælling — 7 `STØTTET` / 3 `DELVIST` / 0 `UNÅELIG` / 4 `USTØTTET` — **er den bårne fra
17. august.** Den bør ikke citeres som denne kørsels måling. **Den målte står i tillægget nederst:
7 / 4 / 0 / 1 på tolv beslutninger**, udledt forfra af de seks horisonter, og den flytter ikke
bogstavet — men den navngiver præcis hvad der holder appen på `B`. Se `PR-19`.

To bevægelser er derimod målt, og de trækker samme vej:

**PR-15 flyttede *"kan jeg gendanne min historik?"* fra forkert svar til rigtigt.** Det var forrige
rapports eneste `Critical`, og den halvdel der betød mest — at kvitteringen bliver et bevis frem
for en formodning — er den, der er bygget. Ejerens egen friske eksport parser rent. Beslutningen er
`STØTTET` nu, og den var det ikke.

**PR-14 flyttede *"skal en øvelse ud af programmet?"* fra `USTØTTET` mod `DELVIST`.** Blokdommen
navngiver nu de faldende løft og gør hver af dem klikbar til sin egen fane. Værdien var allerede
beregnet; runden kostede en visning, ikke en beregning.

Den ærlige læsning står uændret: **appen er blevet mere præcis, ikke mere kapabel** — men to af de
tre runder siden sidst lukkede noget, der ramte en navngiven beslutning, og det er den rigtige
slags runde.

### Fase 3 — datatilgængelighed

**Grundlaget er nyt.** `ironlog-backup-2026-08-17.json` (6,3 MB, `exportedAtMillis` =
2026-08-17T17:26 UTC, 466 sessioner / 7.841 sæt / 152 øvelser) — fire dage friskere end den fil,
begge tidligere kørsler brugte, og den første der parser rent i ét stykke.

Målt på de 455 gennemførte sessioner; "8 uger" er `scheduledDate >= 2026-06-22`:

| Felt | Hele historikken | Seneste 8 uger |
| --- | --- | --- |
| `bodyweightKg` | 357/455 (78,5 %) | 35/36 (97,2 %) |
| `sleepQuality` / `lifeStress` / `sessionFatigueRating` | 74/455 (16,3 %) | 36/36 (100 %) |
| Gennemførte sæt med RPE | 920/7.658 (12,0 %) | **504/504 (100 %)** |
| `durationMinutes` | 10/455 (2,2 %) | 10/36 (27,8 %) |

**RPE-kolonnen for de seneste otte uger er ny — den stod tom i begge tidligere rapporter, og den
ændrer hvad der må bygges på feltet.** 12,0 % over hele historikken er ikke et fundament; 100 % på
det, der faktisk trænes, er. Forskellen er ikke disciplin, det er historik: feltet er udfyldt på
hvert eneste gennemført sæt i den aktuelle blok. En anbefaling, der hviler på RPE i *nutiden*, er
altså båret — mens enhver anbefaling, der kræver RPE *bagud* over år, ikke er det. Det er to
forskellige svar, og de er blevet behandlet som ét.

**`durationMinutes` på 2,2 % er ikke en defekt, og jeg efterprøvede hvorfor frem for at
rapportere det.** `MIGRATION_32_33` tilføjede kolonnen uden backfill (`WorkoutDao.kt:615` siger det
selv), og sammenligningsopslaget filtrerer `AND pw.durationMinutes IS NOT NULL` (`:623`). Kortet
"+29 MIN vs same workout" sammenligner altså kun mod sessioner, der faktisk har et tal.

---

## 2. Kerne-loop

Bæres uændret fra 17. august. Ét led har flyttet sig, og det er verificeret:

```
PLAN → TRAIN → MEASURE → UNDERSTAND → ADJUST → PROGRESS
                                          ↑
                    PR-14 lukkede hullet mellem dommen og løftet:
                    "2 down" kan nu navngives og åbnes
```

Det led, der er svagt uden at være i stykker, er PR-13's: en gren der er fuldt nåelig og aldrig har
kunnet fyre. Ejeren har afgjort at den bliver stående som værn — og målt igen her på en anden
eksport holder begrundelsen. Se sektion 3.

---

## 3. Fund

Fire, to af dem båret fra sidst. Ingen nye `Critical`.

| ID | Titel | Evidens | Hvorfor det betyder noget | Forslag | Prio |
| --- | --- | --- | --- | --- | --- |
| **PR-13** | Wellness-tærsklen er aldrig nået — reproduceret på en anden eksport. **Afgjort, ikke åbent** | `WellnessSignal.kt:92` `ELEVATED_THRESHOLD = 6.5f`, urørt. **Målt på `ironlog-backup-2026-08-17.json`**, med sessionsmidlen replikeret præcis som `compute` (`:104-118`): middel af de **besvarede** kanaler, `lifeStress × 2` og `(6 − sleepQuality) × 2` fra `ReadinessTrend.kt:53,56`, `sessionFatigueRating` råt. 74 sessioner med mindst ét svar (2026-02-21 … 2026-08-16). **Trailende 8 = 5,58. Alle 67 rullende 8-vinduer: max 6,04, middel 5,32, 0 over 6,5.** Enkeltsessioner over 6,5: 7 af 74 | Rammer *"skal jeg deloade nu?"*. Kæden er bygget, testet og nåelig — og har aldrig kunnet ændre et ord på skærmen. Det er ikke et flag uden skriver; det er en nåelig gren bag en tærskel, data ikke når op til, og ingen test fanger den, fordi testene med rette bruger konstruerede værdier | **Ingen handling — beslutningen er truffet.** `docs/analytics/owner_decisions.md:882-911`, 2026-08-17: tallet bliver 6,5. p95 (6,00) blev udtrykkeligt **fravalgt**, fordi en tærskel fittet til ejerens egen fordeling måler *"værre end du plejer"* frem for belastning og per konstruktion ville fyre ~5 % af tiden for altid. Denne kørsels måling på en anden eksport rammer samme fordeling og **bekræfter** valget frem for at rejse det. Skal noget ændres, er det udfyldningsgraden — ikke tærsklen | **Lukket** |
| **PR-17** | `ReadinessTone.ERROR`s begrundelse er nu faktuelt forkert og peger den næste agent forkert | `ReadinessAdvisor.kt:8-15`. KDoc'en beholder konstanten fordi *"the scale it was reserved for does not exist yet — a verdict across lifts"* og fordi *"`detectStagnation` is per-exercise and nothing aggregates (open finding PR-04)"*. Begge påstande er falske: PR-04 er bygget og lukket, og `BlockOutcome` **er** dommen på tværs af løft — den bærer bare med vilje ingen tone. Eneste reference til konstanten er `Theme.kt:821` | Ikke et produktfund. Men det er en kommentar, der aktivt instruerer den næste læser i noget usandt, i en fil der ellers er omhyggeligt begrundet — og repoets egen regel er, at en kommentar bærer *hvorfor*. En forældet begrundelse er værre end ingen, fordi den bliver troet | Ret de to sætninger, så de siger det, der nu er sandt: dommen på tværs af løft findes, og `ERROR` er stadig uden producent. Om konstanten så skal blive eller slettes, er et selvstændigt valg — men det bør træffes på den rigtige præmis. Én kommentar, ingen adfærdsændring | Low |
| **PR-16** | **`BYGGET 2026-08-19` — se `docs/exercise-library/implementation_log.md`.** Øvelsesmodellen bar tre felter uden læsere — og ét af dem har rigtige data | Uændret fra 17. august. `Exercise.kt:20` `defaultCues`, `:22` `movementPattern`, `:25` `sledWeightKg`. Efterprøvet igen: 2, 2 og 6 hits uden for `ExerciseSeedData` — alle entitet eller migration. Målt i den friske backup: 152 øvelser | Rammer *"byt en øvelse ud?"*. `movementPattern` er præcis den akse, en substitution burde matche på, og kolonnen har stået tom siden skema 25 | Uændret: tre forskellige svar, ikke ét. `movementPattern` og `sledWeightKg` — ingen skriver, ingen data, **slet dem**. `defaultCues` er et produktvalg, og den billige udgave er at spørge, om cues overhovedet skal blive i modellen | Low |
| **PR-18** | Seedingen ejeren besluttede, kan ikke fyre på ejerens egen database | `MuscleGroupTargetSeed.kt:15` `seedMuscleGroupTargets` bruger korrekt `INSERT OR IGNORE` og læser fra `getDefaultTarget`, så defaults har én definition. Men `:28-32` er `MuscleGroupTargetSeedCallback : RoomDatabase.Callback()` med **kun `onCreate`** — og KDoc'en forklarer hvorfor `onOpen` blev fravalgt (den ville genskabe rækker, en restore lige havde fjernet). Ejerens database går tilbage til 2024, så callbacken har aldrig kørt og kommer ikke til det. Ingen migration seeder tabellen: `grep -rn "seedMuscleGroupTargets" app/src/main` → to hits, begge i filen selv, plus registreringen `DatabaseModule.kt:41` | Beslutningen fra `2026-08-17-ejersvar.md` sp. 1 var at fjerne tilstanden *"muskel uden gemt baseline"*, så PR-10's gren ikke kan nås af nogen. **Målt i backuppen: alle 11 muskelgrupper HAR en række** (CHEST=8, BACK=11, SHOULDERS=8, BICEPS=6, TRICEPS=6, QUADS=8, HAMSTRINGS=8, GLUTES=6, CALVES=5, CORE=5, FOREARMS=6). Tilstanden findes altså ikke i dag — men den er lukket **ved et tilfælde**, ikke af seedingen, og en restore fra en ældre backup kan genåbne den | Ingen hastesag, og **ikke** "kald seed'en fra `onOpen`" — den fravalgte begrundelse er rigtig. Det, der mangler, er at det skrives ned: enten en migration, der seeder én gang for eksisterende databaser, eller en note om at beslutningen kun dækker friske installationer. Som det står nu, læser den næste agent beslutningen som gennemført | Low |

---

## 4. Findes allerede, når aldrig frem

Listen er kortere igen. Den dyreste post fra sidst er bygget.

| Hvad | Hvor | Vurdering |
| --- | --- | --- |
| Per-løft-status bag blokdommen | `AnalyticsViewModel.kt:1093` → `AnalyticsScreen.kt:2072` | **Lukket.** Var forrige rapports billigste værdi; er nu en klikbar række pr. faldende løft |
| `defaultCues` | — | **Slettet 2026-08-19** sammen med `movementPattern` og `sledWeightKg` (PR-16, `MIGRATION_39_40`) |
| `getBlockPRForExercise` | `WorkoutDao.kt:678` | Uændret, ét hit i `main/` — deklarationen. Ejerbeslutning R7 står stadig i vejen |
| `getExerciseUsageCount` | `ExerciseDao.kt:78` | Uændret, ét hit i `main/` — deklarationen |
| `comparePeriods.stagnationLevel` | `AnalyticsRepository.kt:348`, `:582` | **Afgjort 2026-08-19: den bliver liggende.** Sat to steder, læst nul steder i produktionskode, ti tests beskriver adfærden. Ejerens valg. **Rejs den ikke som fund igen** |

---

## 5. Do Not Build

Uændret fra 17. august. Listen gentages ikke her — den står i
`2026-08-17-product-review.md` sektion 5 og er stadig gældende i sin helhed, inklusive de to
tilføjelser (teknik-cues; automatisk baggrundsbackup) og skærpelsen om en fjerde wellness-kanal.

Én bortfalder: **"automatisk backup i baggrunden"** var betinget af *"ret skrivningen og verificér
den først"*. Den betingelse er nu opfyldt (PR-15). Punktet står stadig som *ikke bygget endnu*,
men begrundelsen er ikke længere "forkert rækkefølge" — den er blevet et almindeligt produktvalg.

---

## 6. Spørgsmål til ejeren

Forrige rapports fire spørgsmål: **ét er besvaret af data frem for af ejeren.**

1. **BESVARET.** *"Har du en anden backup end `ironlog-backup-2026-08-13.json`?"* — ja, tre filer
   findes i `Downloads`, og den nyeste (`ironlog-backup-2026-08-17.json`) parser rent. Sammen med
   PR-15's bygning er den akutte del af det fund lukket. Ejeren har desuden bekræftet 2026-08-19 at
   backup-situationen er i orden.
2. **BESVARET 2026-08-17, og denne kørsel stillede den igen ved en fejl.** `ELEVATED_THRESHOLD`
   bliver 6,5; p95 blev fravalgt med begrundelse. Min uafhængige måling på
   `ironlog-backup-2026-08-17.json` giver 0 af 67 vinduer over 6,5, maksimum 6,04 og trailende otte
   på 5,58 — samme fordeling som ejerens egen, altså en **bekræftelse**. Spørgsmålet er lukket og
   skal ikke stilles en tredje gang.
3. **BESVARET og bygget.** *"Skal blokdommen kunne navngive de løft, den tæller?"* — ja; BL-Q1 og
   BL-Q2 afgjorde desuden at kun faldende løft får en række, og at listen er foldet.
4. **BESVARET 2026-08-19 og bygget.** `defaultCues` slettes — sammen med `movementPattern` og
   `sledWeightKg` (PR-16). `MIGRATION_39_40` dropper alle tre kolonner.

**Nyt spørgsmål:**

5. **Skal seedingen dække din egen database, eller kun friske installationer?** (PR-18) I dag har
   alle elleve muskler en række hos dig, så spørgsmålet er ikke akut — men beslutningen står
   skrevet som gennemført, og den er det kun for en ny installation.

---

*Gemt i: `docs/product-review/2026-08-19-product-review.md`*

---

## Tillæg — Fase 4b, Decision Mapping (målt, ikke båret)

Skrevet efter rapporten ovenfor, som udtrykkeligt bar optællingen videre fra 17. august uden at
genudlede den. **Det gør dette afsnit.** Fasen afgør dommen i sektion 1, så en båret optælling er
en båret dom.

**Metode.** Beslutningerne er opstillet efter Fase 4's seks horisonter, ikke efter skærme. Hver
klassifikation bærer `fil:linje` og et rækkeviddebevis: for `STØTTET`/`DELVIST` en kaldsvej fra en
skærm og ned, for `USTØTTET` den søgning der ikke finder noget.

| # | Horisont | Beslutning | Klass. | Evidens |
| --- | --- | --- | --- | --- |
| 1 | Nu | Hvilken vægt på stangen? | `STØTTET` | `WorkoutPageBuilders.kt:94` bygger `"Next: 125×5"`, renderet `WorkoutSessionComponents.kt:518` på log-skærmen, før sættet |
| 2 | Nu | Et sæt mere, eller stop? | **`USTØTTET`** | Søgningen er beviset: `grep -rn "readiness\|fatigue" ui/screens/training/log/*.kt` → **ét hit, og det er en prosakommentar** om sved og kridt (`WorkoutSessionComponents.kt:215`). Log-skærmen bærer ingen belastningsdom under sættet |
| 3 | Nu | Hvor lang pause? | `STØTTET` | `WorkoutSessionViewModel.kt:276-277` (`isRestTimerRunning`, `restTimerSeconds`), på log-skærmen |
| 4 | I dag | Kør som planlagt, skalér ned, eller aflys? | **`DELVIST`** | Dommen findes og er nåelig — men **kun** `AnalyticsScreen.kt:450`, og den handler om det **valgte** løft (`AnalyticsViewModel.kt:133`). Se søgningen i #2: nul readiness på loggen. Løfteren skal forlade den skærm beslutningen træffes på, gå til Analytics og vælge et løft |
| 5 | I dag | Byt en øvelse ud? | `STØTTET` | Sidste præstation i loggens `QuickExercisePickerSheet.kt:357`, nåelig via rækkemenuen (`WorkoutSessionComponents.kt:464`). Lukket som SWP-01 |
| 6 | Denne uge | Er jeg på vej mod volumenmålet? | `STØTTET` | Muskelstrimlen øverst på loggen, gjort/mål pr. muskel. Display-koden er `Formatters.kt:83`; set på enheden i dag som `CHE 8/8`, `BCK 7/11` |
| 7 | 4–8 uger | Skal jeg deloade nu? | **`DELVIST`** | `ReadinessAdvisor.kt:136` *"Consider a deload."* — men kun på Analytics, og wellness-grenen der kunne blokere modsigelsen har aldrig kunnet fyre (PR-13, målt to gange) |
| 8 | 4–8 uger | Skal vægten op eller ned på dette løft? | **`DELVIST`** | Dommen står på Exercise-fanen; ændringen laves i program-builderen. **En dom uden en handling er halv støtte** |
| 9 | Flere måneder | Virker blokken? | `STØTTET` | `BlockOutcome` øverst på Whole Body, `AnalyticsScreen.kt:485-493` |
| 10 | Flere måneder | Skal en øvelse ud af programmet? | **`DELVIST`** | PR-14 gav de faldende løft navn og et klik (`AnalyticsScreen.kt:2072`) — men klikket går til Exercise-fanen, ikke til programmet. Samme halve støtte som #8 |
| 11 | Langsigtet | Er jeg blevet stærkere, og på hvad? | `STØTTET` | `StrengthCard` (`:458` → `:762`, "Estimated 1RM (kg)") og `RelativeStrengthCard` (`:482`) |
| 12 | Langsigtet | Kan jeg gendanne min historik? | `STØTTET` | PR-15: skrivningen afkorter (`BackupRepository.kt:55`) og verificeres ved at læses tilbage og parses (`:57`, `:72`, `:78`) før stemplet sættes |

**Optælling: 7 `STØTTET` · 4 `DELVIST` · 0 `UNÅELIG` · 1 `USTØTTET`, på 12 beslutninger.**

**Tallene er ikke sammenlignelige med de bårne 7/3/0/4, og det skal siges frem for at skjules:**
den optælling stod på 14 beslutninger, og listen bag den er ikke itemiseret i den rapport jeg
læste. Min liste er udledt forfra af de seks horisonter. Sammenlign derfor mønstret, ikke tallene.

### Det mønster optællingen viser — nyt fund

| ID | Titel | Evidens | Hvorfor det betyder noget | Forslag | Prio |
| --- | --- | --- | --- | --- | --- |
| **PR-19** | Alle fire `DELVIST` er den samme fejl: dommen står på Analytics, handlingen ligger et andet sted | #4, #7, #8, #10 ovenfor. Fire forskellige beslutninger, fire forskellige horisonter, **én form** — signalet er beregnet, korrekt og nåeligt, og det står på en anden skærm end den hvor løfteren handler. Ingen af dem er `UNÅELIG`; kategorien er tom, og det er den rigtige måde at sige det på | Det er ikke fire fund der skal lukkes hver for sig, og det er derfor de aldrig er blevet lukket: hver enkelt ser ud som en placeringsdetalje, og tilsammen er de forskellen mellem `B` og `C`. Appen **ved** hvad løfteren skal gøre i alle fire tilfælde. Den siger det bare et sted, hvor beslutningen ikke træffes | **Ikke en ny skærm og ikke en ny beregning.** Den billigste prøve er #4 alene: dagens readiness-dom findes allerede, og log-skærmen er hvor sessionen begynder. Om den hører hjemme der er ejerens valg — `Do Not Build` forbyder udtrykkeligt *"et andet fatigue-tal på log-skærmen"*, og den regel må ikke omgås ved at kalde det noget andet. **Spørg, byg ikke** | **High** |

### Dommen, målt

**Fortsat `B` — men den ene fod i `C` kan nu navngives præcist.** Nul `UNÅELIG` og kun én
`USTØTTET` er et stærkt system; det der holder den på `B`, er ikke manglende capability, men at
fire af de mest konsekvensfulde beslutninger får deres svar på en anden skærm end den, de træffes
på. Det er PR-19, og det er én beslutning for ejeren frem for fire runder.

**Fase 1 og 2 er stadig ikke re-deriveret.** Dette tillæg dækker Fase 4b alene.
