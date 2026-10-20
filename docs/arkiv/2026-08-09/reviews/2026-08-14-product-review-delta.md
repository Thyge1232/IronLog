# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-14, **anden kørsel samme dag**. Baseline er
`2026-08-14-product-review.md`, som står urørt — filnavnet her bærer et `-delta`-suffiks
netop for ikke at overskrive det grundlag, deltaet måles imod.

Denne kørsel bygger på to filer skrevet tidligere samme dag:
`2026-08-14-ejersvar.md` (ejerens svar på alle fire åbne spørgsmål) og
`2026-08-14-fase1-fund.md` (den færdiggjorte Fase 1 med F1-01…F1-04).

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

---

## Status på hvert tidligere ID

| ID | Status | Evidens |
| --- | --- | --- |
| **PR-01** | `LUKKET` | Begge fatigue-implementationer er væk. `Calculatefatiguewarningusecase.kt` findes ikke længere; `fatigueStatus` optræder hverken i `WorkoutPageLoader.kt` eller `WorkoutSessionViewModel.kt`. `domain/` er gået fra 20 til 19 filer |
| **PR-02** | `LUKKET` | `Suggestloadusecase.kt` slettet. Det besvarer også forrige rapports åbne spørgsmål 7 ("slet eller behold med begrundelse") uden at nogen behøvede svare |
| **PR-03** | `ÅBEN` | Uændret. `AnalyticsViewModel.kt:1085-1095` sender fortsat kun `fatiguePercent` og `fatigueReliable` til `verdictFor`. Søvn, stress og session-RPE er stadig ikke input til nogen dom |
| **PR-04** | `ÅBEN` | Uændret. `detectStagnation` kaldes ét sted, `AnalyticsViewModel.kt:1004`, pr. øvelse. Ingen flade aggregerer |
| **PR-05** | `LUKKET` | Ejerbeslutning 2026-08-14: ét løfts regression må ikke udløse en programbred deload. Restspørgsmålet om ordlyden er nu besvaret og videreført som **PR-09** |
| **PR-06** | `LUKKET` | Bygget. `BackupAgeLine` (`WorkoutSessionComponents.kt:1635`) renderes i `PostSessionFlashScreen` (`:1679`, kaldt `:1758`) med en `onBackup`-handling — ejerens valgte placering |
| **PR-07** | `LUKKET` | Bygget. `RelativeStrengthCard` renderes på Exercise-fanen, `AnalyticsScreen.kt:458` |
| **PR-08** | `TRUKKET TILBAGE` | Uændret. Genrejses ikke. Den ene gren der stadig afviger, er et *nyt og snævrere* fund — se **PR-10**, som ikke er PR-08 om igen |

**Fem af otte er lukket på én dag.** Det er værd at sige, fordi tre af dem blev lukket ved
sletning frem for ved bygning — se dommen nedenfor.

---

## 1. Dom

**B — et træningsværktøj, med den ene fod i C. Uændret placering, ændret karakter.**

Fase 4b's optælling er gået fra 6 `STØTTET` / 4 `DELVIST` / 1 `UNÅELIG` / 2 `USTØTTET` til
**7 / 3 / 0 / 3**. `UNÅELIG` er tømt: den eneste beslutning i den kategori — *"er jeg for træt
til dette sæt?"* — blev ikke gjort tilgængelig, den blev **slettet** (PR-01). Og *"er jeg blevet
stærkere?"* er rykket fra `DELVIST` til `STØTTET`, fordi relativ styrke nu står på skærmen.

Den ærlige læsning af dagen: **appen er blevet renere, ikke mere kapabel.** Ureachable
domænelogik er væk, hvilket er den rigtige beslutning hver gang den blev truffet — men to af de
tre `USTØTTET` er beslutninger, appen tidligere havde delene til. Kategorien `UNÅELIG` er ikke
løst; den er konverteret.

Og den fyldes allerede op igen fra et andet lag. Sidste kørsel fandt unået logik i `domain/`, ét
fund ad gangen. En maskinel sweep (`tools/reach_sweep.py`, i repoets rod) af 615 erklæringer viser, at
**datalaget systematisk kan mere, end skærmene spørger om**: 107 symboler når aldrig `ui/`, 51
har ingen reference overhovedet. Fire af dem er produktrelevante og bliver til PR-11 og PR-12.

**North Star, som ejerens mål — ikke som produktstrategi.** Ejeren har 2026-08-14 bekræftet:
IronLog er én brugers app med én brugers historik. Google Play er et ønske på sigt, ikke en
beslutning om at bygge til flere brugere nu. North Star står uændret:
*"Fortæl mig, inden jeg løfter, hvad mine egne data siger jeg skal gøre i dag."*
Arkitekturen understøtter den; leveringstidspunktet gør stadig ikke, og ejeren har fravalgt
belastningshalvdelen (PR-02).

**Undersøgt i denne kørsel:** alle ni `owner_decisions.md`; `ui/screens/training/program/create/`
(6 filer, 5.301 linjer); `ui/screens/training/exercises/library/` (4 filer, 2.057 linjer);
`ExerciseDao`, `ProgramDao`, `WorkoutDao`, `AnalyticsDao`; `ReadinessAdvisor` i sin helhed;
`MuscleGroupTarget`, `RotationCalculator`; migrationer gennemsøgt for droppede kolonner; plus
den maskinelle sweep af `domain`, `data/local`, `data/models`.

**`ui/components` og `ui/theme` — undersøgt efter ejerens ønske, intet fund.** Ikke gennemlæst
linje for linje, men målrettet søgt for domænebærende logik. `ui/components` (2.963 linjer, 19
filer): nul træffere på `RPE_THRESHOLD`, `HardSetConstants`, `isHard` eller nogen numerisk
tærskel — ren præsentation. `ui/theme` (944 linjer) bærer betydning, men som *indkodning*, ikke
som capability: `volumeRampColor` (`:720`) og heat-funktionen (`:776`) afbilder et tal på en farve
med et knæk ved 0,5. Ingen af dem beregner noget, der kunne nå brugeren og ikke gør.
**Det er en målt negativ, ikke en antagelse** — men det er en søgning, ikke en fuld læsning.

**Ikke undersøgt:** migrationer før 36 er søgt i for droppede kolonner, ikke læst.
**Ingen fund er verificeret på enheden.**

**Fase 3 er IKKE kørt på ny.** Tallene nedenfor er målt 2026-08-14 af forrige kørsel, mod en
read-only databasekopi med ejerens tilladelse. De er gengivet med kilde, ikke genmålt — denne
kørsel har ikke rørt enheden.

| Felt | Hele historikken | Seneste 8 uger |
| --- | --- | --- |
| `bodyweightKg` | 355/453 (78,4 %) | 35/36 (97,2 %) |
| `sleepQuality` / `lifeStress` / `sessionFatigueRating` | 72/453 (15,9 %) | 36/36 (100 %) |
| Sæt med RPE | 895/7.633 (11,7 %) | — |

---

## 2. Kerne-loop

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──╳─► ADJUST ──╳─► PROGRESS
 │                                │                          ▲
 │                                └── (kun pr. øvelse) ───────┘
 └── manuel blokvalg ◄────────────────╳──── ingen vej fra dommen tilbage
```

Loopets form er uændret. To af de tre brud har fået en afklaring frem for en lukning:

1. **UNDERSTAND → ADJUST** — lukket som *accepteret* (PR-05). Ejeren har afvist broen, fordi
   dommen er per-øvelse og handlingen programbred. Det er stadig et brud; det er bare valgt.
   **Nyt 2026-08-14:** ejeren har derudover fastslået at dommen ikke må *foreskrive* deload.
   `ReadinessAdvisor.kt:111`, `:160` og `:164-165` gør det stadig — se PR-09.
2. **MEASURE → UNDERSTAND, på det forkerte tidspunkt** — uændret. Wellness spørges efter
   sessionen (`WorkoutCalendarScreen.kt:423`). Fravalgt på belastningssiden (PR-02), åbent på
   domssiden (PR-03).
3. **UNDERSTAND er per-øvelse på styrkesiden** — uændret på udfaldssiden
   (`AnalyticsViewModel.kt:1004`). Volumensiden er dækket program-bredt af `PlannedVolumeSummary`.

### Decision Mapping (Fase 4b)

| Beslutning | Horisont | Klass. | Evidens |
| --- | --- | --- | --- |
| Hvilken vægt på stangen? | Nu | `STØTTET` | `WorkoutPageBuilders.kt:37` → `WorkoutSessionComponents.kt:491` |
| Hvad løftede jeg sidst? | Nu | `STØTTET` | `WorkoutSessionComponents.kt:496` |
| Er jeg for træt til dette sæt? | Nu | `USTØTTET` **(var `UNÅELIG`)** | Logikken er slettet, ikke vist. PR-01 lukket ved sletning efter ejerens valg |
| Hvor lang pause? | Nu | `DELVIST` **og sådan bliver det** | Én global værdi, `SettingsScreen.kt:123`. Ejeren bekræftede 2026-08-14 at det er bevidst |
| Kør som planlagt, skalér ned, eller aflys? | I dag | `USTØTTET` | Readiness måles først bagefter. Bevidst fravalgt (PR-02) |
| Byt en øvelse ud? | I dag | `DELVIST` | `LoggingRepository.kt:89` bytter. Biblioteket åbnes i swap-mode (`ExerciseLibraryViewModel.kt:152-159`) med navn og udstyr alene — se PR-12 |
| Er jeg på pace i rotationen? | Denne uge | `STØTTET` | `WorkoutCalendarComponents.kt:190`; `AnalyticsScreen.kt:1622` |
| Skal vægten op eller ned på dette løft? | 4-8 uger | `STØTTET` | `ProgressionEngine.kt:207` → `targetDisplay` |
| Skal jeg deloade nu? | 4-8 uger | `DELVIST` **og sådan bliver det** | Dommen `ReadinessAdvisor.kt:164`; handlingen manuel. Accepteret pris (PR-05) |
| Leverer mit program nok volumen pr. rotation? | Flere måneder | `STØTTET` | `PlannedVolumeSummary` (`ProgramBuilderScreen.kt:2562`). Kæden verificeret mod ejerens definition, se `2026-08-14-ejersvar.md` |
| Virker blokken? | Flere måneder | `DELVIST` | Volumensiden dækket. Udfaldssiden kun pr. øvelse — og delene til den programbrede halvdel ligger ubrugte, se PR-11 og sektion 4 |
| Skal en øvelse ud af programmet? | Flere måneder | `USTØTTET` | Ingen sammenligning på tværs af løft findes. To *ingredienser* findes ubrugte (`getExerciseUsageCount`, `getBlockPRForExercise`) — men ingen af dem rangerer, så beslutningen er fortsat ustøttet |
| Er jeg blevet stærkere? | Langsigtet | `STØTTET` **(var `DELVIST`)** | Absolut: StrengthCard. Relativt: `RelativeStrengthCard`, `AnalyticsScreen.kt:458` (PR-07) |

---

## 3. Fund

| ID | Titel | Evidens | Hvorfor det betyder noget | Forslag | Prio |
| --- | --- | --- | --- | --- | --- |
| **PR-09** | Dommen foreskriver stadig deload, tre steder | `ReadinessAdvisor.kt:111`, `:160`, `:164-165`. Tonen `:163` er filens **eneste** `ReadinessTone.ERROR`; de tretten andre grene er WARN/GOOD/NEUTRAL | Rammer *"skal jeg deloade nu?"* (`DELVIST`). Ejeren fastsatte 2026-08-14 at dommen skal konstatere stagnation på øvelsesniveau og **ikke** anbefale deload — og indvendte at det er aggressivt at dømme på ét løft. Ordlyden modsiger nu en stående regel | Forslag A-C står i `docs/analytics/owner_decisions.md`. **A alene** (`ERROR` → `WARN`) rammer indvendingen uden at røre et ord. Overskriften må ikke påstå fatigue: gren 3 nås når fatigue er høj **eller upålidelig**. Budgetterne 35/115 tegn er testhåndhævede | **High** |
| **PR-10** | Én gren springer blok-multiplieren over | `ProgramBuilderViewModel.kt:222-224`. Elvis-operatoren fanger hele `?.times(multiplier)`, så en muskel uden gemt baseline får sin **uskalerede** default — mens planen den måles imod *er* skaleret (`ProgramBuilderScreen.kt:2553`). Tre andre steder gør det rigtigt, inkl. den testede `MuscleGroupTarget.computeEffectiveTarget:57-61` | Rammer *"leverer mit program nok volumen?"* (`STØTTET`). Ejeren nedskrev kæden 2026-08-14: baseline → × multiplier → × rotation. Denne gren følger den ikke, så en muskel uden baseline kan læse `UNDER` på en plan der er proportionalt rigtig | **Ikke rørt, og må ikke røres på eget initiativ** — samme kort og samme linjer som PR-08. Rettelsen *ligner* ét kald til `computeEffectiveTarget`, men det er ejerens beslutning. Afgør først om nogen muskel i dataene mangler en baseline; uden det rammer fundet aldrig noget | Medium |
| **PR-11** | Programlisten beregner volumen og tonnage, som blev fjernet fra skærmen i juli | `ProgramDao.kt:50-51`, `:66`, `:73`. **Historikken afgør fundet:** begge felter blev vist på programlisten fra `9d589f7` (2026-04-19) som `"${summary.weeklySets}s/wk"` og tonnage i tusinder. `estimatedTonnage` fjernet fra UI i `3542106` (07-23), `weeklySets` i `95b114c` (07-24). Ved fjernelsen stod labelen som `"…s"` — **"/wk"-suffikset var allerede droppet** | **Ikke et unået fund. Et levn.** Ejerens egen læsning bekræftet: appen er gået fra uge- til rotationsenheder (`RotationVolumeBar`, `WorkoutCalendarComponents.kt:124`; `scaleWeeklyTarget`, `RotationCalculator.kt:215`). Nogen ramte enhedsproblemet i juli og fjernede *enheden* frem for at rette tallet — og fjernede så hele chippen dagen efter | **Genopliv den ikke.** Anbefalingen er at fjerne de to subqueries fra `ProgramDao`, ikke at vise felterne igen. De har kørt ved hver indlæsning i fire måneder uden læser. **Forbehold:** fjernelsen er ikke registreret i `docs/program-list/owner_decisions.md` — den skete i store "Overhaul"-commits før beslutningsloggen begyndte 2026-08-12, så den er udokumenteret snarere end besluttet | Low |
| **PR-12** | Biblioteket henter sidste præstation og viser den ikke | `ExerciseDao.kt:13-19`, `:22-43`; `ExerciseLibraryViewModel.kt:103`. `lastWeight`, `lastReps`, `hasLastPerformance`: nul læsere. `maxCreatedAt` beregnes `:33` og selectes ikke ud | Rammer *"byt en øvelse ud?"* (`DELVIST`). Biblioteket åbnes i swap-mode og man vælger erstatning ud fra navn og udstyr alene — mens tallene er hentet i samme query | **Ikke PR-01 om igen.** Dér var *slet* det rigtige, fordi visning ville give to definitioner af fatigue. Her findes ingen konkurrerende definition: logskærmen viser allerede "Last: …" (`WorkoutSessionComponents.kt:496`), så samme streng i biblioteket er samme konvention | Medium |
| **PR-03** | Målt recovery bruges aldrig som dom | `AnalyticsViewModel.kt:1085-1095` sender kun `fatiguePercent` og `fatigueReliable`. `PlannedWorkout.kt:24-26` gemmer søvn/stress/session-RPE; `ReadinessTrend.kt:51` plotter dem | To uafhængige signaler der aldrig bekræfter eller modsiger hinanden er halvdelen af værdien smidt væk. Overlever PR-02's fravalg: dette er en dom *mellem* sessioner, ikke en foreskrivning før én | Lad de målte kanaler korroborere `fatigueCorroborated`/`fatigueContradicted` som `fatigueReliable` allerede gør. **Ikke længere blokeret på data:** wellness er 100 % udfyldt de seneste otte uger. Kun 1-årsvinduet er tyndt | **High** |
| **PR-04** | Der findes en programdom om volumen, men ingen om udfald | `detectStagnation` pr. øvelse, `AnalyticsViewModel.kt:1004`. `PlannedVolumeSummary` dækker volumensiden program-bredt | Rammer *"virker blokken?"*. Løfteren skal bladre gennem hvert løft og integrere domme i hovedet | Uændret fra sidste kørsel: den rigtige diskussion er om udfaldsdommen hører ved siden af plandommen. **Nyt:** delene ligger nu delvist klar — `getBlockPRForExercise` giver PR pr. blok pr. løft (se sektion 4) | Medium |

---

## 4. Findes allerede, når aldrig frem

Sidste kørsel havde fem poster her, alle fra `domain/`. Tre er siden slettet, to bygget.
**Listen er fyldt op igen fra `data/local/`** — et andet lag, samme mønster.

| Hvad | Hvor | Vurdering |
| --- | --- | --- |
| `weeklySets`, `estimatedTonnage` | `ProgramDao.kt:50-51` | **Slet.** Ikke unået logik — et levn fra uge-æraen, fjernet fra skærmen i juli (PR-11) |
| `lastWeight`, `lastReps`, `hasLastPerformance` | `ExerciseDao.kt:13-19` | **Kobl til** — samme konvention som logskærmens "Last: …" (PR-12) |
| `maxCreatedAt` | `ExerciseDao.kt:33` | Beregnet i subqueryen, **ikke selectet ud**. "Hvornår trænede jeg sidst dette løft" kasseres i samme query |
| `getBlockPRForExercise` | `WorkoutDao.kt:667-681` | **Vis den ikke som den er.** Returnerer `MAX(estimated1RM)` — et estimat. Ejerbeslutning R7 kræver at et PR-tal altid er et *målt* 1RM. Kodens egen kommentar `:666` påstår at den bruges i session-rapporten; den bruges ingen steder |
| `getExerciseUsageCount` | `ExerciseDao.kt:69-70` | Tæller planlagte forekomster, **ikke** programmedlemskab — `planned_exercises` er sessionstabellen. Filtrerer ikke på `isDeleted` |

**Ikke på listen, med vilje:** over tyve query- og update-metoder i `WorkoutDao` og `ProgramDao`
uden kaldere (`markWorkoutComplete`, `updateSet`, `getWorkoutForDate`, m.fl. — efterprøvet i
kilden). Det er vedligeholdsgæld efter repository-omlægningerne mellem skema v25 og v39, ikke
produkt. Det hører i en oprydningsrunde. Og `getActualPR` står fortsat urørt efter
ejerbeslutningen 2026-08-13.

---

## 5. Do Not Build

Uændret fra sidste kørsel, med to tilføjelser:

- **Et andet fatigue-tal på log-skærmen.** Stadig rapportens klareste. PR-01 blev lukket ved
  sletning netop for at undgå to definitioner af ét ord, én skærm fra hinanden.
- **Streaks, badges, XP, "workouts denne måned".** Goodhart i ren form.
- **Én samlet "readiness score".** `ReadinessTrend.kt:97` argumenterer for tre kanaler.
- **En LLM-coach inde i appen.** AI-fanen blev fjernet med den rigtige begrundelse.
- **Sæt-niveau noter igen.** `MIGRATION_36_37` fjernede dem, fordi intet kunne skrive dem.
- **Hypertrofi-volumenanbefalinger (12-20 sæt/uge).** `MuscleGroupTarget.kt:15-27` afviser dem
  med en begrundelse specifik for denne app.
- **Automatisk blokfremrykning.** Bekræftelsesdialogen er billig og forhindrer utilsigtet skift.
- **NYT — `getBlockPRForExercise` som en synlig "block PR".** Den returnerer et estimat. R7
  fjernede præcis dét fra Strength-kortet. Vis den ikke uden først at afgøre hvad tallet må hedde.
- **NYT — en dublér-knap eller programsammenligning på programlisten.** Fristende, fordi
  `ProgramSummary` allerede bærer tallene (PR-11). Men appen har én aktiv bruger med ét aktivt
  program; sammenligning mellem programmer er et flerbruger-problem, og ejeren har netop
  bekræftet at det ikke er der, appen er.

---

## 6. Spørgsmål til ejeren

### Besvaret 2026-08-14 (alle fire fra sidste kørsel)

| # | Spørgsmål | Svar | Konsekvens |
| --- | --- | --- | --- |
| 1 | Én bruger eller flere? | **Én. Play Store på sigt, ikke en beslutning nu** | Fase 8 står som ejerens mål. Flerbruger-anbefalinger skal spørges om, ikke udledes |
| 4 | Er "deload recommended" for bred? | **Ja. Konstatér stagnation på øvelsesniveau, anbefal ikke deload** | Stående regel, nedskrevet i `docs/analytics/owner_decisions.md`. Blev til PR-09 |
| 5 | Er én global hviletid bevidst? | **Ja** | `DELVIST` på "hvor lang pause?" er en accepteret pris, ikke et hul |
| 6 | Blok-multiplieren på Planned Volume? | **Ja — baseline (ugentlig) → × multiplier → × rotationstid** | Kæden verificeret trin for trin. Afslørede PR-10 |
| 7 | `SuggestLoadUseCase`: slet eller behold? | **Besvaret af disken** — den er slettet | PR-02 helt lukket |

### Nye, åbne

1. **Mangler nogen muskel en gemt baseline?** — **Ejerens svar 2026-08-14: "det tror jeg ikke."**
   Noteret som ejerens formodning, ikke som en måling: det er ikke efterprøvet mod data, og denne
   kørsel har ikke rørt enheden. Holder formodningen, rammer PR-10 aldrig noget i praksis, og
   fundet er en latent uoverensstemmelse frem for en fejl på skærmen. **PR-10 er derfor nedgraderet
   til Low.** Den lukkes ikke, fordi grenen stadig modsiger ejerens egen nedskrevne kæde, og fordi
   en ny muskel uden baseline ville aktivere den lydløst. Måles billigst ved næste backup-eksport.
2. **Skal `weeklySets` betyde pr. uge eller pr. program?** — **Bortfaldet.** Ejerens hypotese om et
   levn er bekræftet i historikken, og spørgsmålet er dermed erstattet af PR-11's anbefaling om at
   slette de to subqueries. Det eneste der står tilbage: vil ejeren have planlagt volumen tilbage
   på programlisten i rotationsenheder? Det er et nyt ønske, ikke en genoplivning.
3. **Vil du have PR-09 som A alene, eller A+B+C?** A er én linje og rører ingen copy. B og C
   fjerner ordene. Din indvending handlede om aggressivitet; A rammer den mest direkte.
4. **Skal `ui/components` og `ui/theme` med i næste kørsel?** 3.907 linjer, begge
   præsentationslag. Jeg har udeladt dem bevidst og siger det her frem for at lade rapporten
   fremstå fuldstændig.
