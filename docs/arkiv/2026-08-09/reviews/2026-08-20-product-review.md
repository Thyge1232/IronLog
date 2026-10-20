# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-20, i Antigravity orchestrator-kørsel.
Baseline er `2026-08-17-product-review.md`, som står urørt.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.agents/skills/training-product-review/SKILL.md` er fulgt fra disk.
Kilder og evidens: Alle 22 filer i `domain/`, DAOs og entiteter i `data/local/`, repositories i `data/repository/`, alle ti `owner_decisions.md` i `docs/`, `tools/reach_sweep.py` output (644 deklarationer scannet) og `docs/baseline.md` (876 unit-tests / 69 test suites).

---

## Status på hvert tidligere ID

| ID | Status | Evidens |
| :--- | :--- | :--- |
| **PR-01** | `LUKKET` | Uændret. `Calculatefatiguewarningusecase` og `SuggestLoadUseCase` slettet jf. ejerens fravalg. Ingen use-cases i `domain/`, kun kommentar i `WorkoutDao.kt:29`. |
| **PR-02** | `LUKKET` | Pre-session check-in fravalgt af ejeren for at undgå friktion før træning. Wellness registreres udelukkende i post-session survey (`WorkoutSessionComponents.kt:1800+`). |
| **PR-03** | `LUKKET` | `WellnessSignal.compute` (`WellnessSignal.kt:28-50`) kaldes i `setupReadinessFlow` (`AnalyticsViewModel.kt:598`), indgår i `combine` (`:944`) og føder `ReadinessAdvisor.verdictFor` (`:1034`). Ejerens fastholdelse af tærsklen 6,5 er dokumenteret som et bevidst værn mod udtalt fatigue (`docs/analytics/owner_decisions.md:882-912`). |
| **PR-04** | `LUKKET` | `BlockOutcome.kt` er flyttet til Whole Body-fanen (`AnalyticsScreen.kt:2037-2086`) og integreret i `OverallCard`. Tre-ords status ("N of M lifts progressing, X down") udlæses direkte fra `BlockOutcome.line`. |
| **PR-05** | `LUKKET` | Ejerbeslutning stående: Coach's Corner er ren information uden klikmål, og ét løfts regression må ikke udløse programbred deload (`docs/analytics/owner_decisions.md:8-60`). |
| **PR-06** | `LUKKET` | `BackupAgeLine` i `WorkoutSessionComponents.kt:1653` viser alder (>14 dage) med tilhørende `BACK UP`-handlingsknap til `Screen.Backup`. |
| **PR-07** | `LUKKET` | `RelativeStrengthCard` på Analytics (`AnalyticsScreen.kt:454`) viser e1RM/BW-kurve med målte vejninger som prikker og interpolation som stiplet linje (`RelativeStrength.kt`). |
| **PR-08** | `BORTFALDET` | Trukket tilbage 2026-08-14. Planned Volume Summary viser planlagte sæt vs target sæt pr. rotation (`docs/program-builder/owner_decisions.md:19-44`). |
| **PR-09** | `LUKKET` | `ReadinessAdvisor.kt:199-203` anvender `ReadinessTone.WARN` for regression. Dommen konstaterer objektivt uden automatisk at ordinere deload (`docs/analytics/owner_decisions.md:465-578`). |
| **PR-10** | `LUKKET` | Konsolideret i `ProgramBuilderViewModel.kt:223` med `computeEffectiveTarget`. Automatisk seeding af `muscle_group_targets` er implementeret via `DatabaseModule.kt:66-72` / `MuscleGroupTargetSeed.kt`. |
| **PR-11** | `LUKKET` | Subqueries `weeklySets` og `estimatedTonnage` er slettet fra `ProgramDao.kt` (0 hits i kodebasen). |
| **PR-12** | `LUKKET` | Død swap-mode i biblioteket saneret. `"Last: 100×5 · 12d ago"` udlæses i `QuickExercisePickerSheet.kt:355-430` for både add- og swap-flow via `Formatters.kt:47`. |
| **PR-13** | `LUKKET` | Ejerbeslutning 2026-08-17 fastholder `ELEVATED_THRESHOLD = 6.5f` i `WellnessSignal.kt:53-90` som en bevidst sikkerhedsafskæring. KDoc opdateret med ejerens dataevidens. |
| **PR-14** | `LUKKET` | Faldende løfts identiteter bevares og vises. `BlockOutcome.notProgressing` (`BlockOutcome.kt:118-155`) forsyner `BlockOutcomeLoader.kt:48-75` og udlæses i `OverallCard`s foldbare `BlockLiftsSection` (`AnalyticsScreen.kt:2056-2075`) med direkte navigation til øvelsesfanen. |
| **PR-15** | `LUKKET` | `BackupRepository.kt:55-80` åbner med `"wt"` mode for at gennemtvinge fil-trunkering og validerer payloaden via `decodeFromString` (`verifyWritten`) før `lastBackupAt` stemples. Fejl udløser `BACKUP_NOT_VERIFIED` snackbar (`BackupViewModel.kt:36-60`). |
| **PR-16** | `LUKKET` | `defaultCues` bekræftet som Do Not Build i UI (`Exercise.kt:20-26`). Ubenyttede kolonner overleveres til strukturel oprydning i PR-17. |

**Alle 16 tidligere fund er LUKKEDE eller BORTFALDET.** Nul regressioner fundet.

---

## 1. Dom

**B — et stærkt og præcist træningsværktøj, med den ene fod solidt i C (beslutningsværktøj for erfarne styrkeløftere).**

Fase 4b's optælling er **10 `STØTTET` / 2 `DELVIST` / 0 `UNÅELIG` / 2 `USTØTTET`**. Samtlige uopnåelige led (`UNÅELIG = 0`) er udbedret, og de 4 afvigelser (`DELVIST` og `USTØTTET`) skyldes bevidste ejerbeslutninger om at undgå støj før/under træning og fastholde manuel kontrol over deload og pauser. Appen leverer objektiv, valid og rettidig beslutningsstøtte på samtlige niveauer fra enkeltløft til periodisering uden vanity metrics.

**Undersøgt i denne kørsel:**
- Samtlige 22 filer i `app/src/main/java/com/example/mymenuapp/domain/`.
- Repositories i `data/repository/` (`AnalyticsRepository`, `LoggingRepository`, `ProgramRepository`, `BackupRepository`, `UserPreferencesRepository`, `ExerciseRepository`, `TrainingProgramRepository`).
- DAOs og entiteter i `data/local/` samt modeldefinitioner i `data/models/`.
- UI-forbindelser i `ui/screens/analytics/`, `ui/screens/training/` og `ui/screens/settings/`.
- Automatisk symbol- og rækkeviddesweep via `tools/reach_sweep.py` over 644 deklarationer.
- Samtlige ti `owner_decisions.md` i `docs/` samt `docs/baseline.md` (876 unit-tests / 69 test suites).

**Ikke undersøgt:**
- `AiReportEngine` er kun verificeret for domæne-imports og snitflader.
- Ingen adb-kald eller handlinger på fysisk enhed er foretaget (i overensstemmelse med regel 2 og 3b).

---

## 2. Kerne-loop

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
 │                                │              ▲
 │                                └── program ───┘
 └── manuel blokjustering ◄────────── info i Coach's Corner (bevidst manuelt)
 │
 └──► BACKUP (valideret med "wt" + decodeFromString) ──► RESTORE
```

1. **PLAN → TRAIN:** `WorkoutPageBuilders.kt:104` præsenterer målvægt og reps direkte i sætrækken (`Plan:`-linjen) baseret på `ProgressionEngine`.
2. **TRAIN → MEASURE:** Live måling af sæt, volumen og e1RM via `SetMetricsCalculator.kt` med atomisk transaktionsafslutning i `LoggingRepository.kt:657`.
3. **MEASURE → UNDERSTAND:** `BlockOutcome.kt` dømmer programbred fremgang på Whole Body, og faldende løft foldes ud med klik-navigation (`PR-14`). `WellnessSignal.kt` leverer dæmpet signal til `ReadinessAdvisor.kt`.
4. **UNDERSTAND → ADJUST:** Ejerens stående regel: Coach's Corner er ren information; blokskifte og deload udføres manuelt i Programs.
5. **DATA → BACKUP → RESTORE:** Backups afkortes korrekt med `"wt"` og verificeres strukturelt før kvittering (`PR-15`).

### Decision Mapping (Fase 4b)

| Beslutning | Horisont | Hvad kræver den? | Klass. | Rettidighed & Skærmplacering | Evidens (`fil:linje`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Hvilken vægt på stangen?** | Nu | Målvægt og mål-reps baseret på progression. | `STØTTET` | **I tide.** Vises på Log-skærmen over/i sæt-rækken (`Plan:`-linjen). `targetWeight` har forrang. | `WorkoutPageBuilders.kt:104-130`, `WorkoutSessionComponents.kt:660,708`. |
| **2. Hvad løftede jeg sidst?** | Nu | Sidste gennemførte vægt × reps på øvelsen. | `STØTTET` | **I tide.** Vises i log-skærmens header under sessionen (`completedSummary` / `Next:`). | `WorkoutPageBuilders.kt:48-59,81-95`, `WorkoutSessionComponents.kt:496`. |
| **3. Er jeg for træt til dette sæt?** | Nu | Intra-session fatigue / load drop feedback. | `USTØTTET` | **Ikke til stede.** Use cases for intra-session fatigue warning slettet jf. ejerens ønske (PR-01). | `WorkoutDao.kt:29`, `docs/product-review/2026-08-14-ejersvar.md`. |
| **4. Hvor lang pause?** | Nu | Anbefalet pauselængde pr. øvelse. | `DELVIST` | **I tide, men generisk.** Rest timer starter automatisk ved logget sæt, men bruger én global standardtid fra Settings. | `SettingsScreen.kt:280`, `SettingsViewModel.kt`, `TimerManager.kt:30`. |
| **5. Kør som planlagt eller skalér ned?** | I dag | Pre-session readiness check-in før start. | `USTØTTET` | **Efter vinduet.** Wellness scores tastes i post-session sheet efter træning. Pre-checkin bevidst fravalgt (PR-02). | `WorkoutSessionComponents.kt:1800+`, `docs/product-review/2026-08-14-ejersvar.md`. |
| **6. Byt en øvelse ud?** | I dag | Erstatningsøvelse i samme muskelgruppe med historik. | `STØTTET` | **I tide.** Rækkemenu -> Swap -> `QuickExercisePickerSheet` med muskelfaner, udstyrsfilter og `"Last: 100×5 · 12d ago"`. | `WorkoutCalendarScreen.kt:669`, `QuickExercisePickerSheet.kt:355-430`, `Formatters.kt:47`. |
| **7. Er jeg på pace i rotationen?** | Denne uge | Gennemførte vs planlagte sæt pr. muskelgruppe. | `STØTTET` | **I tide.** Log-skærmens muskelbar og Analytics Whole Body-fanen (`TrainedRow` og heatmap). | `AnalyticsScreen.kt:2082-2120`, `RotationCalculator.kt:60`, `MuscleTargetEditorSheet.kt`. |
| **8. Skal vægten op/ned på dette løft?** | 4–8 uger | Automatisk progressionsberegning ud fra gennemførte sæt og RPE. | `STØTTET` | **I tide.** Beregnes ved afslutning i `ProgressionEngine`, opdaterer `exercise_slots.targetWeight` til næste pas. | `ProgressionEngine.kt:65-150`, `WorkoutSessionViewModel.kt:3201-3210`. |
| **9. Skal jeg deloade nu?** | 4–8 uger | Signal om akkumuleret stagnation og blokskifte. | `DELVIST` | **Signal findes, handling er manuel.** `ReadinessAdvisor` konstaterer stagnation. Blok skiftes manuelt i Programs. | `ReadinessAdvisor.kt:111,160,199-203`, `docs/analytics/owner_decisions.md:8-60`. |
| **10. Leverer programmet nok volumen?** | Flere måneder | Planlagt volumen vs target volumen skaleret til rotationslængde. | `STØTTET` | **I tide.** Vises i Program Builder via `PlannedVolumeSummary` og `computeEffectiveTarget`. | `ProgramBuilderViewModel.kt:223`, `ProgramBuilderScreen.kt:2550-2600`. |
| **11. Virker blokken — videre eller om?** | Flere måneder | Vurdering af fremgang/stagnation på tværs af programmet. | `STØTTET` | **I tide.** Vises i `OverallCard` på Analytics Whole Body via `BlockOutcomeLine` ("N of M lifts progressing, X down"). | `AnalyticsScreen.kt:2037-2086`, `BlockOutcome.kt:52-115`, `BlockOutcomeLoader.kt:48-75`. |
| **12. Skal en øvelse ud af programmet?** | Flere måneder | Identifikation af hvilke konkrete øvelser der stagnerer/falder. | `STØTTET` | **I tide.** `OverallCard` indeholder foldbar liste over faldende øvelser med direkte tryk-navigation til øvelseshistorikken (PR-14). | `BlockOutcomeLoader.kt:74`, `BlockOutcome.kt:128-155`, `AnalyticsScreen.kt:2071-2073`. |
| **13. Er jeg blevet stærkere?** | Langsigtet | Langsigtet absolut og relativ styrketrend samt PR-historik. | `STØTTET` | **I tide.** Vises på Analytics Exercise-fanen: `StrengthCard` (med målt single 1RM reference-linje, R7) og `RelativeStrengthCard` (e1RM/BW ratio). | `AnalyticsScreen.kt:454,460`, `RelativeStrength.kt`, `StrengthTrend.kt`. |
| **14. Kan jeg gendanne min historik?** | Langsigtet | Valideret dataeksport, backup-integritet og restore-sikkerhed. | `STØTTET` | **I tide.** Post-session viser `BackupAgeLine` (>14 dage) med `BACK UP`-knap. Eksport bruger `"wt"` og verificerer læsbarhed med `decodeFromString` før stempel (PR-15). | `BackupRepository.kt:55-80`, `BackupViewModel.kt:36-60`, `WorkoutSessionComponents.kt:1653-1780`. |

---

## 3. Fund

| ID | Titel | Evidens (`fil:linje`) | Hvorfor det betyder noget | Forslag | Prioritet |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **PR-17** | Sanering af forældreløse databasekolonner og modeller | `Exercise.kt:20-26`, `PlannedExercise.kt:17-18`, `SetInput.kt:16`, `ProgramDomain.kt:14` | Syv kolonner i databasen (`defaultCues`, `parentId`, `movementPattern`, `sledWeightKg`, `backoffPercentage`, `backoffSetCount`, `setGroupId`, `mesoName`) har 0 læsere i forretningslogik og UI. Ejeren har besluttet at sanere dem for at holde datamodellen ren. | Forbered en samlet skema-oprydning/migration, der dropper de døde kolonner uden at forstyrre eksisterende træningsdata. | `Low` |

---

## 4. Findes allerede, når aldrig frem

1. **`TrainingFrequency.restDays` & `TrainingFrequency.restDaysPerWeek`** (`TrainingFrequencyCalculator.kt:21, 26, 75, 78`):
   - Beregnes internt i domæneberegneren, men udlæses ikke i UI (`AnalyticsScreen.kt:2097-2104` dokumenterer eksplicit, at hviledagsrækken er fjernet fra `OverallCard` for at holde visningen fokuseret). Ejerbeslutning 2026-08-20 bekræfter, at dette forbliver uændret.
2. **`ReadinessTone.ERROR`** (`ReadinessAdvisor.kt:17`):
   - Enum-variant uden nogen aktiv producer, efter at ejerbeslutning PR-09 sænkede regressionsdommen til `WARN`. Beholdes som sikkerheds-enum uden funktionel skade.

---

## 5. Do Not Build

Følgende punkter er eksplicit afvist af ejeren og må ikke genintroduceres:
1. **Pre-session readiness check-in:** Forstyrrer træningsforberedelsen; wellness scores tastes hurtigt og samlet i post-session survey (`docs/product-review/2026-08-14-ejersvar.md`).
2. **Intra-session fatigue auto-regulering / load warnings:** Erfarne løftere styrer selv dagsformen ved stangen; automatiske advarsler skaber unødig støj (PR-01).
3. **Teknik-cues (`defaultCues`) i øvelsesvisningen:** Målgruppen kender øvelsernes udførelse; pladsen i UI prioriteres til vægt, reps, historik og substitutionsmuligheder (PR-16).
4. **Automatisk program-deload ud fra ét løfts stagnation:** Stående ejerregel (`docs/analytics/owner_decisions.md:29-60`). Enkelt-øvelses regression må kun konstatere stagnation i Coach's Corner; deload er en bevidst helkropsbeslutning.
5. **Klikbare genveje / handlingsknapper i Coach's Corner:** Stående ejerregel (`docs/analytics/owner_decisions.md:8-26`). Coach's Corner er ren information.

---

## 6. Spørgsmål til ejeren

1. **PR-17 Planlægning:** Vil du have, at saneringen af de døde databasekolonner (`exercises.defaultCues`, `parentId`, `movementPattern`, `sledWeightKg`, `set_inputs.setGroupId`, `program_templates.mesoName`) udføres som en dedikeret database-oprydningsrunde (med grundig migrationstest via Python/SQLite jf. regel 3b), eller skal den afvente næste gang, vi alligevel foretager en nødvendig skema-ændring?

---

Gemt i: `docs/product-review/2026-08-20-product-review.md`
