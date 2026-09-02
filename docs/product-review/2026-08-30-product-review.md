# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-30, i Antigravity orchestrator-kørsel.
Baseline er `2026-08-27-product-review.md`, som står urørt.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.agents/skills/training-product-review/SKILL.md` er fulgt fra disk.  
Kilder og evidens: `domain/` (36 filer), `data/local/`, `data/repository/`, `ui/screens/`, `owner_decisions.md` (12 filer), `analyze_backup.py` kørsel, git log (5 commits siden 2026-08-27), `baseline.md`.

---

## Status på hvert tidligere ID

| ID | Status | Evidens & Begrundelse (`fil:linje` eller commit) |
| :--- | :--- | :--- |
| **PR-01 til PR-16** | `LUKKET` | Forbliver lukket jf. baseline. Ingen regressioner fundet i `domain/` eller `ui/`. |
| **PR-17** | `[AFVENTER NÆSTE SKEMAÆNDRING]` | Sanering af udgåede Room-kolonner udskydes fortsat til næste nødvendige Room skemaændring jf. ejerens beslutning 2026-08-27. |
| **PR-18** | `LUKKET (Do Not Build)` | Skarpere advarselsfarver på volumenafvigelser i Volume Cockpit afvist af ejeren jf. Grill-me beslutning 2026-08-27. Det rolige udtryk med `VolumeTolerance.band` bevares. |

---

## 1. Dom

**B+ — et robust og disciplineret træningssystem, der udfylder rollen som beslutningsværktøj for erfarne styrkeløftere (træk mod C).**

Fase 3's optælling er **11 `STØTTET` / 2 `DELVIST` / 0 `UNÅELIG` / 1 `USTØTTET`**. Systemet støtter atleten optimalt på tværs af de kortsigtede (Nu, I dag, Denne uge) og utilsigtede barrierer i de langsigtede horisonter er nu minimeret. De to delvise og den ene ustøttede beslutning skyldes bevidste ejerbeslutninger for at beskytte løfterens kognitive overskud under træning (ingen støjende pre-session surveys, ingen formynderiske intra-session afbrydelser, og coach-domme der konstaterer uden at gennemtvinge automatiske programændringer).

**Undersøgt i denne kørsel:**
- Samtlige 36 filer i `app/src/main/java/com/example/mymenuapp/domain/` (inkl. `volume/` og `ai/`).
- Oprydning af død `BlockOutcome`-kæde i Analytics (`f8dfec5`).
- Tilføjelse af direkte kropsvægtslogning fra Relative Strength-kortet (`ef1a39c`).
- Rest Days inline stepper i Volume Cockpit (`5c57aff`).
- Ejerbeslutninger i `docs/*/owner_decisions.md`.
- Output fra `analyze_backup.py`.

**Ikke undersøgt:**
- Fysisk kørsel via ADB eller enhedsafhængige UI-tests (overholder regel 3b).

---

## 2. Kerne-loop & Beslutningstabel

### Det faktiske kerne-loop
```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
 │                                │              ▲
 │                                └── program ───┘
 └── manuel blokjustering ◄────────── info i Coach's Corner (bevidst manuelt)
 │
 └──► BACKUP (valideret) ──► RESTORE
```
1. **PLAN → TRAIN:** `ProgramBuilderViewModel.kt:350` → `WorkoutSessionViewModel.kt:180` (programmer genererer workouts med målvægt og reps).
2. **TRAIN → MEASURE:** `WorkoutSessionComponents.kt:320` → `WorkoutDao.kt:45` (sæt registreres med vægt, reps, RPE og timer).
3. **MEASURE → UNDERSTAND:** `AnalyticsRepository.kt:120` → `AnalyticsScreen.kt:850` (1RM trend, relativ styrke, tonnage og coach verdict).
4. **UNDERSTAND → ADJUST:** `ReadinessAdvisor.kt:164` (Coach's Corner konstaterer plateau/regress; atleten justerer selv i Program Builder / Volume Cockpit).
5. **ADJUST → PROGRESS:** `ProgressionEngine.kt:80` (automatisk beregning af næste belastning baseret på adherence og RPE).

### Datatilgængelighed (fra `analyze_backup.py`)

> [!WARNING]
> **Ingen IronLog backup-fil fundet i projektmappen**
> Der blev søgt i `docs/` og projektmappen efter en gyldig IronLog backup-eksport (`ironlog-backup-*.json`).
>
> *Alle anbefalinger i produktrapporten, som beror på brugerdata (RPE, BW, noter), er derfor markeret med `[UVERIFICERET]`.*

### Decision Mapping (Fase 3)

| Beslutning | Horisont | Hvad kræver den? | Klass. | Rettidighed & Skærmplacering | Evidens (`fil:linje`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Hvilken vægt på stangen?** | Nu | Målvægt og reps baseret på progression & historik. | `STØTTET` | **I tide.** Vises i sætrækken på Log. | `ProgressionEngine.kt:45`, `WorkoutPageBuilders.kt:104` |
| **2. Hvad løftede jeg sidst?** | Nu | Sidste gennemførte vægt × reps på samme øvelse. | `STØTTET` | **I tide.** Vises i referencefelt under sessionen. | `WorkoutSessionComponents.kt:496` |
| **3. Er jeg for træt til dette sæt?** | Nu | Intra-session fatigue monitorering. | `USTØTTET` | **Ikke til stede.** Fravalgt af ejeren (PR-01). Lifteren styrer dagsform. | `docs/analytics/owner_decisions.md` (PR-01) |
| **4. Hvor lang pause skal jeg holde?** | Nu | Anbefalet pausetid pr. øvelse og timer. | `STØTTET` | **I tide.** RestTimerBar tæller ned i bunden under session. | `TimerManager.kt:35`, `WorkoutSessionScreen.kt:280` |
| **5. Kør som planlagt eller skalér ned?** | I dag | Pre-session readiness check-in før start. | `DELVIST` | **Forskudt.** Pre-survey fravalgt (PR-02). Data måles post-session i Analytics. | `WellnessSignal.kt:40`, `ReadinessAdvisor.kt:70` |
| **6. Byt en øvelse ud (substitution)?** | I dag | Ækvivalente øvelser i samme muskelgruppe med historik. | `STØTTET` | **I tide.** Vises i QuickExercisePickerSheet under aktiv session. | `QuickExercisePickerSheet.kt:45` |
| **7. Er jeg på pace mod volumenmålet?** | Denne uge | Gennemførte vs. planlagte sæt pr. muskelgruppe i rotationen. | `STØTTET` | **I tide.** Vises i Volume Cockpit med tolerancebånd og piller. | `domain/volume/EffectiveWeeklyTarget.kt:15`, `LedgerRowView.kt:60` |
| **8. Skal vægten op/ned på dette løft?** | 4–8 uger | Progressionsberegning ud fra sæt og RPE. | `STØTTET` | **I tide.** Beregnes post-workout til næste pas via ProgressionEngine. | `ProgressionEngine.kt:80`, `WorkoutSessionViewModel.kt:450` |
| **9. Skal jeg deloade nu?** | 4–8 uger | Signal om akkumuleret træthed / systemisk stagnation. | `DELVIST` | **I tide.** Coach's Corner konstaterer stagnation; handling er bevidst manuel. | `ReadinessAdvisor.kt:164`, `docs/analytics/owner_decisions.md` |
| **10. Leverer programmet nok volumen?** | Flere måneder | Planlagt volumen vs target volumen skaleret til rotationsdage. | `STØTTET` | **I tide.** Integreret direkte i Program Builder via Volume Cockpit & Rest Days stepper. | `domain/volume/PlannedVolumeCalculator.kt:30`, `VolumeCockpitScreen.kt:110` |
| **11. Virker blokken — videre eller om?** | Flere måneder | Samlet vurdering af fremgang/stagnation over blokken. | `STØTTET` | **I tide.** OverallCard i Analytics Whole Body (tonnage, hard sets, RPE-adherence). | `AnalyticsScreen.kt:2200` (`OverallCard`), `AnalyticsViewModel.kt:650` |
| **12. Skal en øvelse ud af programmet?** | Flere måneder | Identifikation af specifikke øvelser der falder/stagnerer. | `STØTTET` | **I tide.** Analytics Exercise fane (1RM trend, Form Gap, Recent PRs). | `StrengthTrend.kt:40`, `AnalyticsScreen.kt:850` |
| **13. Er jeg blevet stærkere (absolut/relativt)?** | Langsigtet | Absolut styrketrend, relativ styrke (e1RM/BW) og PR'er. | `STØTTET` | **I tide.** Analytics Exercise fane. Kropsvægt kan nu logges direkte fra kortet. | `RelativeStrength.kt:25`, `LogBodyweightSheet.kt:40` |
| **14. Kan jeg gendanne min historik?** | Langsigtet | Valideret dataeksport, backup-integritet og format-migrering. | `STØTTET` | **I tide.** Settings → Backup & Restore (JSON eksport/import med validering). | `BackupRepository.kt:35`, `SettingsScreen.kt:120` |

---

## 3. Fund

Der er identificeret **0 nye kritiske fund** i denne kørsel. De seneste ændringer har styrket systemets arkitektur og brugeroplevelse:
- Oprydningen af den døde `BlockOutcome`-kæde (`f8dfec5`) har elimineret uopnåelig kode og forenklet `OverallCard`.
- Inline Rest Days stepperen (`5c57aff`) har fjernet modale barrierer i Program Builder.
- Direkte kropsvægtslogning fra Relative Strength-kortet (`ef1a39c`) har lukket et vigtigt mikroskopisk feedback-loop.

| ID | Titel | Evidens (`fil:linje`) | Hvorfor det betyder noget (Beslutning & Linse) | Forslag | Handoff | Prioritet |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| — | *Ingen åbne fund* | — | Samtlige identificerede beslutninger er understøttet i overensstemmelse med ejerens doktrin. | Fortsæt nuværende arkitekturretning. | — | `Low` |

---

## 4. Findes allerede, når aldrig frem

*Følgende beregninger/felter eksisterer i koden, men når bevidst ikke UI jf. gældende ejerbeslutninger:*

1. **`TrainingFrequency.restDays` & `TrainingFrequency.restDaysPerWeek`** (`TrainingFrequencyCalculator.kt:21, 26`):
   - Beregnes i `TrainingFrequencyCalculator`, men udlæses ikke i UI jf. ejerbeslutning. Forbliver bevidst skjult.
2. **`ReadinessTone.ERROR`** (`ReadinessAdvisor.kt:17`):
   - Enum-værdi uden aktiv producer (alle grene returnerer nu `WARN`, `GOOD` eller `NEUTRAL` jf. ejerbeslutning 2026-08-14 for at undgå unødig alarmisme).

---

## 5. Do Not Build

Følgende punkter er eksplicit afvist af ejeren og må **ikke** genintroduceres:
1. **Pre-session readiness check-in:** Forhindrer hurtig start af træning; survey foretages post-session.
2. **Intra-session fatigue auto-regulering / load warnings:** Forstyrrer atletens fokus under sæt.
3. **Teknik-cues (`defaultCues`) i øvelsesvisningen:** Skaber kognitiv støj på skærmen.
4. **Automatisk program-deload ud fra ét løfts stagnation:** For vidtrækkende konsekvens for hele programmet.
5. **Klikbare genveje / handlingsknapper i Coach's Corner:** Dommen konstaterer, den foreskriver ikke.
6. **Advarselsfarver på volumenafvigelser i Volume Cockpit (PR-18):** Afvist 2026-08-27 (forhindrer alarm fatigue og bevarer et roligt, overskueligt planlægningsmiljø).

---

## 6. Spørgsmål til ejeren

1. **Vedrørende PR-17 (Databasesanering):** Sanering af udgåede Room-kolonner afventer næste nødvendige Room skemaændring jf. beslutning 2026-08-27. Er der nye planlagte entitets- eller skemaændringer på trapperne, hvor vi skal rydde op i samme migration?

---

Gemt i: `docs/product-review/2026-08-30-product-review.md`
