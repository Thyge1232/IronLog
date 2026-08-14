# Product review — IronLog som ét træningssystem

Kørsel: 2026-08-14. **Første kørsel** — ingen tidligere rapport i `docs/product-review/`, så intet
delta. ID'erne `PR-01`…`PR-08` er stabile og skal genbruges i næste kørsel, også når de lukkes.

**Revideret to gange samme dag efter ejer-gennemgang.** Ejeren indvendte at flere fund allerede var
dækket af `PlannedVolume`-arket i program builderen. Rigtigt for PR-04, delvist rigtigt for PR-01.
PR-02 er lukket som fravalgt.

**PR-08 er TRUKKET TILBAGE, og det er den vigtigste linje i denne note.** Fundet påstod at
volumenmålet var defekt i builderen. Det byggede på en antagelse om hvad kortet sammenligner, som
jeg aldrig verificerede med ejeren — og som var forkert. Rettelsen blev skrevet, testet og
committet før spørgsmålet blev stillet. Den er rullet helt tilbage (`agents/volume-target-ssot`
nulstillet til `7d00abf`); intet nåede enheden. **CLAUDE.md regel 16: et fund er ikke godkendelse
af den designbeslutning der ligger inde i rettelsen.** Kortets faktiske formål står nu i sektion 6
under "Besvaret" — det var ikke skrevet ned nogen steder, og det er derfor det kunne gættes forkert.

---

## 1. Dom

**B — et træningsværktøj, med den ene fod i C.**

Appen er langt fra et logværktøj: den foreskriver næste sessions vægt fra en RPE-regel der har
overlevet fire dokumenterede fejlrettelser (`ProgressionEngine.kt:207`), den skalerer volumenmål
efter blokken (`BlockType.kt:24`), og den skelner målt fra estimeret 1RM (`StrengthTrend.kt:191`).
Det der holder den fra C er ikke manglende intelligens, men **hvor intelligensen lander**: af de
tretten beslutninger i tabellen nedenfor er seks `STØTTET`, fire `DELVIST`, én `UNÅELIG` og to
`USTØTTET` — og de svageste ligger samlet på to horisonter, *i dag* og *flere måneder*. Appen er
stærkest på det enkelte sæt, på det enkelte løft over 4-8 uger, og på om planen leverer nok
volumen. Den er svagest på om planen **virker**.

**North Star, formuleret som ejerens mål frem for som produktstrategi:** *"Fortæl mig, inden jeg
løfter, hvad mine egne data siger jeg skal gøre i dag."* Arkitekturen understøtter den, men
leveringstidspunktet gør det ikke — og ejeren har 2026-08-14 fravalgt den halvdel der handler om
belastning (PR-02, "klarer brugen selv"). Se sektion 6.

**Undersøgt:** alle ni `docs/*/owner_decisions.md`, `docs/baseline.md`, `docs/START-HER.md`,
`CLAUDE.md`, hele `domain/` (20 filer), `data/models/`, `data/repository/AnalyticsRepository.kt`,
`LoggingRepository.kt`, `AnalyticsScreen.kt` + `AnalyticsViewModel.kt`, `AiReportEngine.kt` +
`AiExportScreen.kt`, log-skærmens pipeline (`WorkoutPageLoader`, `WorkoutPageBuilders`,
`WorkoutSessionViewModel`, `WorkoutSessionComponents`), `SettingsScreen.kt`,
`BottomNavDestination.kt`, `Migration_36_37`, og — tilføjet i revisionen —
`ProgramBuilderViewModel.kt`s target-flow plus `PlannedVolume`-arket i `ProgramBuilderScreen.kt`.

**Ikke undersøgt:** `create-exercise`, `exercise-library` og `program-list` som skærme (kun deres
`owner_decisions`); `ProgramBuilderScreen.kt` ud over periodiseringen og volumenarket; migrationer
før 36; hele `ui/theme/` og `ui/components/`. Ingen enhed rørt.
**Ingen af fundene er verificeret på enheden.** PR-08 forsøgte det modsatte — et udslag udledt af
kildekoden alene, skrevet op som en defekt og rettet før nogen havde set det på en skærm. Det holdt
ikke. Læs den fejl i revisionsnoten før du stoler på et tal i denne rapport der ikke har et
screenshot bag sig.

**Fase 3 er kørt 2026-08-14 — men ikke ad skillens foreskrevne vej.** Der fandtes ingen
backup-JSON på disk (søgt i hele `C:\IronLog\` og i `Downloads`, `Desktop`, `OneDrive`,
`Documents`). Med ejerens tilladelse blev databasen i stedet kopieret read-only fra enheden via
`run-as` — `.db`, `-wal` og `-shm`, alle tre, da de nyeste skrivninger ellers mangler. Skillen
siger "rør ikke enheden og hent ikke databasen"; **den afvigelse er ejerens valg og er noteret her
frem for skjult.** En backup-eksport er stadig den billigere vej næste gang.

**Målt på 453 gennemførte sessioner, 2024-07-30 til 2026-08-13, 7.633 gennemførte sæt:**

| Felt | Hele historikken | Seneste 8 uger |
| --- | --- | --- |
| `bodyweightKg` | 355/453 (78,4 %) | 35/36 (97,2 %) |
| `sleepQuality` | 72/453 (15,9 %) | 36/36 (100 %) |
| `lifeStress` | 72/453 (15,9 %) | 36/36 (100 %) |
| `sessionFatigueRating` | 72/453 (15,9 %) | 36/36 (100 %) |
| Sæt med RPE | 895/7.633 (11,7 %) | — |

**Tre konsekvenser, og den første er en rettelse af denne rapport:**

1. **PR-07 var ikke blokeret.** Rapporten gættede at `bodyweightKg` kom med
   `MIGRATION_38_39` og derfor dækkede få uger. Der er 355 aflæsninger over 18 måneder. Gættet
   var forkert, og det er anden gang i denne rapport at et tal udledt af kildekoden er blevet
   skrevet op som en kendsgerning — se PR-08.
2. **PR-03 er ikke blokeret for nylige vinduer.** Wellness er 100 % udfyldt i de seneste otte
   uger. Kun 1-årsvinduet er tyndt nok til at gøre en dom utroværdig.
3. **RPE-dækningen er 11,7 %.** Det er langt under AI-eksportens egen advarselsgrænse på 70 %
   (`AiReportEngine.kt:842`), og det er tal nok til at være sit eget fund i næste kørsel:
   `FormGapCalculator`s `RPE_RELIABLE_THRESHOLD` på 50 % måler dog kun de otte seneste sessioner,
   så in-app-visningen kan sagtens være grøn mens helheden er tynd.

**Forbehold om kropsvægtsserien, uafklaret.** Den opfører sig ikke som vejninger: 116 skift i
træk i samme retning, middelændring 0,19 kg, største ændring 0,70 kg, 60 uændrede. Ejeren har
bekræftet at dataene er ægte, men signaturen er værd at kende, fordi 1-årsvisningen tegner netop
den glatte kurve og dermed ser mere autoritativ ud end sparsomme manuelle indtastninger ville.

---

## 2. Kerne-loop

Det faktiske loop, som koden implementerer det:

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──╳─► ADJUST ──╳─► PROGRESS
 │                                │                          ▲
 │                                └── (kun pr. øvelse) ───────┘
 └── manuel blokvalg ◄────────────────╳──── ingen vej fra dommen tilbage
```

Tre brud, hver med `fil:linje`:

1. **UNDERSTAND → ADJUST.** `ReadinessAdvisor.kt:164` skriver "REGRESSING — deload recommended".
   Den eneste vej til en deload er manuel: `WorkoutSessionViewModel.kt:1556` `advanceToNextWeek()`
   rykker ét trin frem i den faste rækkefølge (`BlockType.kt:94`) og kan ikke springe til DELOAD,
   og blokken kan ellers kun vælges i builderens periodiseringsark
   (`ProgramBuilderViewModel.kt:707`). Dommen og handlingen ligger på to skærme uden en linje
   imellem sig. **Dette brud er lukket som accepteret 2026-08-14** — ejeren har afvist at bygge
   broen, fordi dommen er per-øvelse og handlingen er programbred. Det er stadig et brud i loopet;
   det er bare et der er valgt bevidst. Se PR-05.
2. **MEASURE → UNDERSTAND, på det forkerte tidspunkt.** Søvn, stress og session-RPE spørges
   *efter* sessionen (`WorkoutCalendarScreen.kt:423`, `PostWorkoutSurveyDialog`) og gemmes på
   `PlannedWorkout.kt:24-26`. Der findes ingen aflæsning før eller under træning, så et
   recovery-signal kan aldrig nå den beslutning det er relevant for. Ejeren har fravalgt at lukke
   dette brud på belastningssiden (PR-02); det står stadig åbent på domssiden (PR-03).
3. **UNDERSTAND er per-øvelse på styrkesiden.** `AnalyticsViewModel.kt:925-930` kalder
   `detectStagnation(exerciseId = id, …)`; Coach's Corner ligger på Exercise-fanen
   (`AnalyticsScreen.kt:416-429`) og Body-fanen har ingen dom (`AnalyticsScreen.kt:474-553`).
   **Volumensiden er derimod dækket program-bredt** af `PlannedVolumeSummary`
   (`ProgramBuilderScreen.kt:2562`) — det var revisionens vigtigste rettelse til denne rapport.

### Decision Mapping (Fase 4b)

| Beslutning | Horisont | Klass. | Evidens |
| --- | --- | --- | --- |
| Hvilken vægt på stangen? | Nu | `STØTTET` | `WorkoutPageBuilders.kt:37` + `:119` → `WorkoutSessionComponents.kt:491`, `:555` |
| Hvad løftede jeg sidst? | Nu | `STØTTET` | `WorkoutSessionComponents.kt:496` ("Last: …") |
| Er jeg for træt til dette sæt? | Nu | `UNÅELIG` | `WorkoutPageLoader.kt:242` beregner `fatigueStatus`; nul læsere i `ui/`. Anden implementation uden kalder: `Calculatefatiguewarningusecase.kt:7`. **Anbefalet løsning er sletning, ikke visning** — se PR-01 |
| Hvor lang pause? | Nu | `DELVIST` | Én global værdi for alt: `SettingsScreen.kt:123` → `WorkoutSessionViewModel.kt:2651`. Samme tal efter et tungt single og efter et back-off |
| Kør som planlagt, skalér ned, eller aflys? | I dag | `USTØTTET` | Readiness måles først bagefter (`WorkoutCalendarScreen.kt:423`). **Bevidst fravalgt af ejeren 2026-08-14** — se PR-02 |
| Byt en øvelse ud? | I dag | `DELVIST` | Mekanikken findes (`LoggingRepository.kt:89` `swapExerciseInWorkout`), men intet foreslår hvad der byttes TIL |
| Er jeg på pace i rotationen? | Denne uge | `STØTTET` | Muskelstrimlen `WorkoutCalendarComponents.kt:190`; heatmappets "Day 3 of 8" `AnalyticsScreen.kt:1622` |
| Skal vægten op eller ned på dette løft? | 4-8 uger | `STØTTET` | `ProgressionEngine.kt:207` → `WorkoutSessionViewModel.kt:3198` → `targetDisplay` |
| Skal jeg deloade nu? | 4-8 uger | `DELVIST` **og sådan bliver det** | Dommen: `ReadinessAdvisor.kt:164`. Handlingen er manuel, og det er besluttet 2026-08-14: ét løfts regression må ikke udløse en programbred deload. Ikke et hul — en accepteret pris. Se PR-05 |
| **Leverer mit program nok volumen pr. rotation?** | Flere måneder | `STØTTET` | `PlannedVolumeSummary` (`ProgramBuilderScreen.kt:2562`): summen af planlagte sæt over én rotation mod målet skaleret til samme rotation (`:2593`), med `OVER`/`UNDER`/`ON_TARGET` og en teaser. Ejerens definition, sektion 6 |
| Virker blokken? | Flere måneder | `DELVIST` | Volumensiden dækket af rækken ovenfor. Udfaldssiden findes kun pr. øvelse: `AnalyticsViewModel.kt:925` |
| Skal en øvelse ud af programmet? | Flere måneder | `USTØTTET` | Ingen sammenligning på tværs af løft. Søgt efter `effectiveness`, `ranking`, `repPR`, `acwr`, `monotony`, `strain`, `autoRegulat` i `main/` — nul træffere |
| Er jeg blevet stærkere? | Langsigtet | `DELVIST` | Absolut ja (StrengthCard, 1 år). Relativt kun som tal på én PR-række: `AnalyticsScreen.kt:2406` |

---

## 3. Fund

Rækkefølgen er den reviderede eksekveringsorden. ID'erne er uændrede.

| ID | Titel | Evidens | Hvorfor det betyder noget | Forslag | Prio |
| --- | --- | --- | --- | --- | --- |
| ~~**PR-08**~~ | ~~Volumenmålet udledes tre steder~~ | `ProgramBuilderViewModel.kt:222-224`, `MuscleGroupTarget.kt:58`, `AnalyticsViewModel.kt:366` | **TRUKKET TILBAGE 2026-08-14.** Fundet hvilede på at Planned Volume-kortet sammenligner "denne uges plan mod denne uges blok-skalerede mål". Det gør det ikke: kortet er **summen af planlagte sæt over én rotation mod målet skaleret til samme rotation** (sektion 6). Med den definition var der ingen defekt at rette, og rettelsen ville have ændret kortets betydning | Ingen. Rullet tilbage. **Gentag ikke fundet uden først at læse ejerens definition i sektion 6** — tre udledninger af ét tal er stadig sandt som observation, men det er ikke i sig selv en fejl, og hvad blok-multiplieren har at gøre på nogen af siderne er ejerens spørgsmål, ikke en oprydning | — |
| **PR-06** | Historikken har ingen anden beskyttelse end at ejeren husker det | Manuel eksport fra `BackupScreen.kt:49`; ingen `WorkManager`, `AlarmManager`, `PeriodicWork` eller påmindelse nogen steder i `main/` (søgt). Settings viser sidste backup i error-farve når den mangler (`SettingsScreen.kt:167-175`) — det er hele værnet | 2026-08-12 overlevede 7.799 sæt tilbage til 2024 kun fordi ejeren tilfældigt havde eksporteret ni minutter før (CLAUDE.md regel 3b). Uden DATA falder hele kæden, ikke ét led. Det er listens eneste uigenkaldelige fejl | Ejerens placering: post-session-skærmen — det ene øjeblik hvor løfteren er færdig og ikke midt i et sæt. **Forbehold:** skærmen bærer allerede `onExport` (`WorkoutCalendarScreen.kt:413`), som deler ÉN sessions CSV (`WorkoutSessionViewModel.kt:3353`) og ikke beskytter noget. To eksport-agtige flader hvor kun den ene er en backup er værre end ingen påmindelse — navngiv dem fra hinanden, eller saml dem | Medium |
| **PR-01** | Fatigue er implementeret to gange, vises nul gange — og bør slettes frem for vises | `WorkoutPageLoader.kt:242` sætter `fatigueStatus` pr. øvelse (dagens bedste e1RM mod all-time bedste); båret på `WorkoutSessionViewModel.kt:126`, genberegnet `:2070`, `:2414`, læst af ingen composable. `Calculatefatiguewarningusecase.kt:7` er en tredje formel med samme 3 %/7 %-tærskler, uden kalder uden for sin test | **Revideret efter ejerens indvending.** Første udgave foreslog at vise `fatigueStatus`. Det ville give appen to definitioner af fatigue én skærm fra hinanden — `FormGapCalculator.kt:46` måler 10-dages akut mod 42-dages kronisk middel, `fatigueStatus` måler i dag mod all-time. Det er regel 14's fejlform, som denne kodebase allerede er brændt af tre gange, og risikoen vejer tungere end den beslutning visningen ville lukke | Slet begge implementationer. Vil du have et in-session-signal, skal det afledes af Form Gap frem for af en tredje formel — og det er en egen runde med et eget spørgsmål om hvad tallet må hedde | Medium |
| ~~**PR-05**~~ | ~~"Deload recommended" har ingen vej til en deload~~ | `ReadinessAdvisor.kt:164`. Vejen i dag: forlad analytics → PROGRAMS → åbn aktivt program → periodiseringsark (`ProgramBuilderViewModel.kt:707`) → vælg DELOAD → sæt uge 1 → gem. Seks trin, tre skærme, ingen af dem nævner dommen. `advanceToNextWeek()` (`WorkoutSessionViewModel.kt:1556`) kan ikke bruges: den går ét trin frem i `BlockType.nextBlock()`-rækkefølgen, så en deload anbefalet i Accumulation uge 2 er syv uger væk | En dom uden en handling er halv støtte. Det er den dyreste beslutning appen udtaler sig om, og den eneste hvor den taler i bydeform | **LUKKET 2026-08-14.** To ejerbeslutninger, begge stående regler i `docs/analytics/owner_decisions.md`: (1) Coach's Corner er ren information og må ikke have trykmål af nogen art; (2) **ét løfts regression må ikke udløse en programbred deload.** Den anden lukker fundet på enhver flade, ikke bare på analytics — skalaerne passer ikke, og der findes ingen øvelses-scoped deload i datamodellen. **Genåbnes kun hvis PR-04's aggregat bygges**, fordi en programdom er et andet signal. Én afledt ting er hverken stillet eller ændret: `ReadinessAdvisor.kt:164` anbefaler stadig en programbred handling ud fra ét løft | — |
| **PR-04** | Der findes en programdom om volumen, men ingen om udfald | `PlannedVolumeSummary` (`ProgramBuilderScreen.kt:2562`) svarer program-bredt på om planen leverer den volumen der er sat som mål. Ingen flade svarer på om planen producerer fremgang: `detectStagnation` er pr. øvelse (`AnalyticsViewModel.kt:925-930`), standardvalget er det mest trænede løft (`:767`), og Body-fanen har ingen verdict-flade | **Halveret efter ejerens indvending** — første udgave overså `PlannedVolume` og foreslog en ny aggregeret flade. Det der mangler er kun udfaldshalvdelen: løfteren skal stadig bladre gennem hvert løft og integrere domme i hovedet | Ikke en ny flade på Body-fanen. Den rigtige diskussion er om udfaldsdommen hører hjemme ved siden af plandommen. **Mål før design:** `detectStagnation` rammer databasen pr. øvelse, og `availableExercises` er hele biblioteket (`AnalyticsViewModel.kt:771`), ikke kun de loggede | Medium |
| **PR-07** | Kropsvægt registreres pr. session og bliver aldrig til en trend | `PlannedWorkout.kt:36`. To forbrugere i alt: `bodyweightMultiple` på PR-rækken (`AnalyticsScreen.kt:2406`) og én linje i eksporten (`AiReportEngine.kt:425`) | Rammer *"er jeg blevet stærkere"* (`DELVIST`). Feltets egen KDoc kalder det "a trend input, not a measurement" — indsamlet til en trend der ikke findes | **Ejerens form, som er den bedre:** én graf med to serier — kropsvægt i kg og e1RM/kropsvægt. Den besvarer "blev jeg stærkere, eller blev jeg bare tungere", hvilket ingen af serierne kan alene. `[UVERIFICERET]`: feltet kom i `MIGRATION_38_39`, så dækningen er formentlig få uger. Mål før du tegner | Medium |
| **PR-03** | Målt recovery bruges aldrig som dom, kun som graf | `PlannedWorkout.kt:24-26` gemmer søvn/stress/session-RPE; `ReadinessTrend.kt:51` plotter dem; `AnalyticsScreen.kt:499` viser dem. Men `ReadinessAdvisor.verdictFor` (`ReadinessAdvisor.kt:56`, kaldt `AnalyticsViewModel.kt:1007`) får kun `fatiguePercent` fra Form Gap | `ReadinessTrend.kt:33-41` argumenterer selv for at de tre kanaler er **målte** hvor Form Gap er **udledt**, og at deres svaghed er en anden. To uafhængige signaler der aldrig bekræfter eller modsiger hinanden er halvdelen af værdien smidt væk. Overlever PR-02's fravalg, fordi dette er en dom mellem sessioner og ikke en foreskrivning før én | Lad de målte kanaler korroborere `fatigueCorroborated`/`fatigueContradicted` (`ReadinessAdvisor.kt:70-73`) som `fatigueReliable` allerede gør. Ingen nye felter, ingen ny skærm. **Blokeret på Fase 3:** kobles en dom til en kanal der er udfyldt 20 % af tiden, bliver `fatigueReliable`-forsigtigheden teater | High, blokeret |
| ~~**PR-02**~~ | ~~Readiness-justeret belastning findes og kaldes aldrig~~ | `Suggestloadusecase.kt:9`; eneste reference `SuggestLoadUseCaseTest.kt:15` | **LUKKET 2026-08-14 — fravalgt af ejeren:** "klarer brugen selv". Belastningsjusteringen efter dagsform træffes af løfteren, ikke af appen | Konsekvensen skal med: `SuggestLoadUseCase` er hermed død kode **uden** `getActualPR`'s undskyldning — den blev bevaret fordi dens tests vogter mod en konkret regression, og det gælder ikke her. Slet den med sine tests, eller skriv begrundelsen for at beholde den i KotlinDoc'en. Spørgsmål 3 bortfalder med den | — |

---

## 4. Findes allerede, når aldrig frem

Den billigste værdi i rapporten. **Bemærk at revisionen har vendt to af posterne fra "kobl den til"
til "slet den"** — en unået capability er ikke automatisk en capability der skal nås.

| Hvad | Hvor | Løsning efter revision |
| --- | --- | --- |
| `fatigueStatus` pr. øvelse | `WorkoutPageLoader.kt:242`, båret på `WorkoutSessionViewModel.kt:126` | **Slet.** Ville blive en anden definition af fatigue end Form Gap, én skærm derfra (PR-01) |
| `CalculateFatigueWarningUseCase` | `Calculatefatiguewarningusecase.kt:7` | **Slet.** Tredje formel for samme tærskler, ingen kalder |
| `SuggestLoadUseCase` | `Suggestloadusecase.kt:9` | **Slet, eller begrund i KotlinDoc.** Ejeren har fravalgt funktionen (PR-02) |
| De målte wellness-kanaler som verdict-input | `ReadinessTrend.kt:98-102` plottet; `ReadinessAdvisor.kt:70-73` bruger dem ikke | **Kobl til** — begge sider findes i samme pakke (PR-03) |
| Kropsvægt som trend | `PlannedWorkout.kt:36` | **Kobl til**, som ejerens kombinerede graf (PR-07) |

**Ikke på listen, med vilje:** `getActualPR`. Den står uden produktionskalder efter R7, og det er en
*truffet* ejerbeslutning (`docs/analytics/owner_decisions.md`, 2026-08-13) — funktionen er beholdt
fordi dens ni tests er den eneste vagt mod at R2's ubundne fallback kommer tilbage. Foreslå den ikke
fjernet.

---

## 5. Do Not Build

- **Et andet fatigue-tal på log-skærmen.** Tilføjet i revisionen, og den er nu rapportens klareste:
  Form Gap er 10-dages akut mod 42-dages kronisk (`FormGapCalculator.kt:46`); `fatigueStatus` er i
  dag mod all-time. To definitioner af ét ord, én skærm fra hinanden, er den fejlform CLAUDE.md
  regel 14 og regel 12 begge beskriver — og den har allerede kostet denne kodebase tre gange.
- **Streaks, badges, XP, "workouts denne måned".** Goodhart i ren form: flere træningsdage er ikke
  bedre træning, og målgruppen er den der ved det. Appen holder sig allerede fri af det.
- **Én samlet "readiness score".** `ReadinessTrend.kt:97` argumenterer eksplicit for tre kanaler
  orienteret så op = værre. Ét tal ville skjule hvilken af de tre der bevægede sig, og det er
  netop forskellen mellem "sov dårligt" og "sessionen var hård".
- **En LLM-coach inde i appen.** AI-fanen blev fjernet med begrundelsen at "a tab is for somewhere
  you return to" (`BottomNavDestination.kt:26-30`). Det var det rigtige valg.
- **Sæt-niveau noter igen.** `MIGRATION_36_37` fjernede `note`, `painLevel`, `painLocation` fordi
  intet nogensinde kunne skrive dem. Kanalen der virker er `planned_exercises.notes`
  (`WorkoutSessionComponents.kt:366`). Byg ikke tvillingen igen.
- **Hypertrofi-volumenanbefalinger (12-20 sæt/uge).** `MuscleGroupTarget.kt:15-27` afviser dem med
  en begrundelse der er specifik for denne app: den periodiserer om tunge topsæt, hvor 6-10 er
  arbejdsområdet, og de høje tal fik ethvert ærligt styrkeprogram til at læse som en mangel.
- **Automatisk blokfremrykning.** Bekræftelsesdialogen (`WorkoutSessionComponents.kt:1604`) er
  billig og forhindrer at en uges periodisering skifter fordi en session blev logget på en forkert
  dag. Bevar den, også hvis PR-05 bygges.

---

## 6. Spørgsmål til ejeren

### Besvaret 2026-08-14

| # | Spørgsmål | Svar | Konsekvens |
| --- | --- | --- | --- |
| 3 | Vil du spørges om søvn og stress FØR sessionen? | **Bortfaldet.** Fulgte af PR-02, som er fravalgt | Brud 2 i kerne-loopet forbliver åbent på belastningssiden, som et valg frem for som et hul |
| — | Er PR-04 dækket af `PlannedVolume`? | **Ja for volumendommen, nej for udfaldsdommen** | PR-04 halveret |
| — | **Hvad sammenligner Planned Volume-kortet?** | **"Summen af de sæt som er planlagt kontra targetsæt — begge skaleret efter rotationstiden for programmet."** Kortet er en konsekvens af det der er planlagt i builderen. Formålet er et klart billede af planlagt volumen **pr. rotation** | **PR-08 trukket tilbage og rettelsen rullet tilbage.** Definitionen stod ingen steder på disk før nu, hvilket er hele grunden til at den kunne gættes forkert |
| — | Hvor hører backup-påmindelsen hjemme? | **Post-session-skærmen** | PR-06's forslag opdateret, med forbeholdet om `onExport`-knappen |
| — | Hvilken form skal kropsvægtsgrafen have? | **Kombineret relativ styrke + kropsvægt** | PR-07's forslag er nu ejerens |
| — | Må Coach's Corner bære PR-05's trykmål? | **Nej. Kortet er ren information og må ikke have trykmål af nogen art.** Stående regel | PR-05's foreslåede løsning afvist. Reglen står i `docs/analytics/owner_decisions.md`, ikke kun her — en stående regel om en skærm hører i skærmens mappe |
| 4 | Må ét løfts regression åbne en programbred deload? | **NEJ.** Stående regel | **PR-05 lukket på enhver flade**, ikke kun på analytics. Genåbnes kun hvis PR-04's aggregat bygges, da en programdom er et andet signal |

### Stadig åbne

1. **Er IronLog én bruger eller flere?** Jeg har antaget: din egen app, din egen historik. Hele
   sektion 1's North Star er skrevet på den antagelse. Er svaret "flere", skal Fase 8 skrives om
   som produktstrategi frem for som dit mål.
2. **Kan du eksportere en backup-JSON og lægge den et sted jeg må læse?** Uden den kan Fase 3 ikke
   køres, og PR-03 og PR-07 forbliver `[UVERIFICERET]`. Et felt under ~50 % er ikke et fundament,
   og så *er* anbefalingen at få det udfyldt frem for at bygge oven på det.
4. **Er "deload recommended" for bred en formulering nu?** Rejst af PR-05's lukning, ikke af
   PR-05 selv. `ReadinessAdvisor.kt:164` anbefaler en programbred handling ud fra ét løfts data,
   og du har netop sagt at signalet ikke rækker til den skala. Enten er ordlyden for bred — en
   øvelses-scoped variant ville være "back this lift off" — eller også er den fin, fordi en
   erfaren løfter selv oversætter. **Det ændrer hvad appen fortæller dig, så det er dit valg,
   ikke en oprydning** (regel 16). Ikke rørt.
5. **Er én global hviletid bevidst?** Samme 180 s efter et tungt single og efter et back-off. Det
   kan være et valg; det kan også bare være hvad der blev bygget først.
6. **Har blok-multiplieren noget at gøre på Planned Volume-kortet — på nogen af siderne?**
   Rejst, ikke besvaret, og **ikke et fund**. Ejerens definition af kortet nævner kun
   rotationstiden, men koden ganger med blokkens multiplier to steder: målet for muskler *med* en
   gemt baseline (`ProgramBuilderViewModel.kt:222`) og accessory-planen
   (`ProgramBuilderScreen.kt:2553`). Ingen af de 20+ tests i `PlannedVolumeSummaryTest` kører med
   andet end `volumeMultiplier = 1.0f`, så adfærden er udokumenteret snarere end forkert. Det er
   ejerens at afgøre om det overhovedet er et spørgsmål — **rør det ikke på eget initiativ**,
   det var præcis den fejl PR-08 begik.
7. **PR-02: skal `SuggestLoadUseCase` slettes eller beholdes med en begrundelse?** Fravalget gør
   den til død kode. Repoets norm er at slette; undtagelsen kræver en KotlinDoc der siger hvorfor.
