# Decision Matrix — IronLog Beslutningsstøtte

Dette dokument definerer de 6 tidshorisonter, de 4 klassifikationskategorier, og standardkataloget over træningsbeslutninger i IronLog. Det er det metodiske fundament for Fase 3 i `training-product-review`.

---

## 1. De 6 Tidshorisonter

En beslutning skal altid tidsfæstes. Uden en klar tidshorisont kan signalets rettidighed ikke vurderes.

| Horisont | Tidsramme | Brugerens kernespørgsmål | Typisk kontekst i appen |
| :--- | :--- | :--- | :--- |
| **Nu** | Sekunder / minutter | *"Hvad skal jeg vide under eller lige før dette sæt?"* | Aktiv session: Log-skærm, sæt-række, hviletimer. |
| **I dag** | Timer / dagsform | *"Hvordan skal dagens pas tilpasses min tilstand?"* | Pre-session / start af pas, øvelsessubstitution, post-session survey. |
| **Denne uge** | Dage / rotation | *"Er jeg på pace mod volumenmålet i den igangværende rotation?"* | Muscle bar i Log, Analytics Whole Body fane (heatmap, trained rows). |
| **4–8 uger** | Uger / mesocyklus | *"Skal belastningen progressioneres, eller skal jeg deloade?"* | Afslutning af session (`ProgressionEngine`), Coach's Corner stagnation. |
| **Flere måneder** | Måneder / makrocyklus | *"Virker mit program og min øvelsessammensætning?"* | Program Builder, Analytics Whole Body `OverallCard`, `BlockOutcome`. |
| **Langsigtet** | År / løfterliv | *"Er jeg faktisk blevet stærkere (absolut og relativt)?"* | Analytics Exercise fane (`StrengthCard`, `RelativeStrengthCard`), Backup. |

---

## 2. Klassifikationskategorier

Hver beslutning tildeles én af følgende 4 kategorier:

### `STØTTET`
- **Definition:** Nødvendige data og signaler beregnes korrekt, præsenteres i det præcise tidsvindue hvor beslutningen træffes, og giver en klar handlemulighed direkte i UI.
- **Krav:** Fuldstændig kaldsvej fra UI til domænelogik (`fil:linje` for både beregning og visning).

### `DELVIST`
- **Definition:** Signalet findes, men lider under mindst én af følgende svagheder:
  1. *Forskudt tidsvindue:* Signalet leveres efter beslutningen er truffet (f.eks. readiness-score der kun ses efter træning).
  2. *Fragmenteret placering:* Løfteren skal forlade det aktive flow for at finde tallet (f.eks. gå fra Log til dyb Analytics).
  3. *Manglende handlingsbro:* Appen giver en diagnose, men ingen vej til handling (f.eks. "deload anbefalet", men intet klikmål eller forslag).
  4. *Kræver hovedregning:* Data vises som rå tal uden syntese eller mål-sammenligning.

### `UNÅELIG`
- **Definition:** Forretningslogikken, use casen eller beregneren findes færdigimplementeret i `domain/` eller `data/`, men kaldes aldrig af et ViewModel, bindes ikke til UI, eller er spærret bag et flag der aldrig skrives.
- **Krav:** Rækkeviddebevis — dokumenter at koden eksisterer, men har 0 aktive skrivere eller læsere fra UI-laget. Hovedkilde til rapportens sektion 4 ("Findes allerede / når aldrig frem").

### `USTØTTET`
- **Definition:** Beslutningen understøttes slet ikke af appen.
- **Underkategorier:**
  - *Mangler:* Beregning og UI findes ikke.
  - *Bevidst fravalg (Ejerbeslutning):* Funktionen er eksplicit afvist af ejeren for at beskytte det kognitive overskud under træning (f.eks. intra-session load alerts eller pre-session check-in).

---

## 3. Katalog over Standard-Beslutninger og Domænefiler

| Nr | Beslutning | Horisont | Hvad kræver den? | Relevante domæne- & systemfiler |
| :--- | :--- | :--- | :--- | :--- |
| **1** | Hvilken vægt på stangen? | Nu | Målvægt og reps baseret på progression & historik. | `ProgressionEngine.kt`, `WorkoutPageBuilders.kt`, historisk `SuggestLoadUseCase.kt` (afvist i PR-01 til fordel for `ProgressionEngine`). |
| **2** | Hvad løftede jeg sidst? | Nu | Sidste gennemførte vægt × reps på samme øvelse. | `WorkoutPageBuilders.kt`, `WorkoutSessionComponents.kt`, `Formatters.kt`. |
| **3** | Er jeg for træt til dette sæt? | Nu | Intra-session fatigue / load-drop monitorering. | Historisk `Calculatefatiguewarningusecase.kt` (slettet jf. ejerbeslutning PR-01; lifteren vurderer selv dagsform). |
| **4** | Hvor lang pause skal jeg holde? | Nu | Anbefalet pausetid pr. øvelsestype / intensitet. | `TimerManager.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`. |
| **5** | Kør som planlagt eller skalér ned? | I dag | Pre-session readiness check-in før start. | `WellnessSignal.kt`, `ReadinessAdvisor.kt` (pre-checkin afvist i PR-02; wellness måles i post-survey). |
| **6** | Byt en øvelse ud (substitution)? | I dag | Ækvivalente øvelser i samme muskelgruppe med historik. | `QuickExercisePickerSheet.kt`, `Formatters.kt`, `ExerciseRepository.kt`. |
| **7** | Er jeg på pace mod volumenmålet? | Denne uge | Gennemførte vs. planlagte sæt pr. muskelgruppe i rotationen. | `domain/volume/` (`VolumeCockpitHost.kt`, `PlannedVolumeCalculator.kt`, `EffectiveWeeklyTarget.kt`), `RotationCalculator.kt`. |
| **8** | Skal vægten op/ned på dette løft? | 4–8 uger | Progressionsberegning ud fra gennemførte sæt og RPE. | `ProgressionEngine.kt`, `RpeAdherenceCalculator.kt`, `SetMetricsCalculator.kt`, `WorkoutSessionViewModel.kt`. |
| **9** | Skal jeg deloade nu? | 4–8 uger | Signal om akkumuleret træthed / systemisk stagnation. | `ReadinessAdvisor.kt`, `WellnessSignal.kt`, `BlockOutcome.kt` (Coach's Corner; handling er bevidst manuel). |
| **10** | Leverer programmet nok volumen? | Flere måneder | Planlagt volumen vs. target volumen skaleret til rotationsdage. | `ProgramBuilderViewModel.kt`, `PlannedVolumeSummary`, `domain/volume/PlannedVolumeCalculator.kt`. |
| **11** | Virker blokken — videre eller om? | Flere måneder | Samlet vurdering af fremgang/stagnation over blokken. | `BlockOutcome.kt`, `BlockOutcomeLoader.kt`, `OverallCard` (`AnalyticsScreen.kt`). |
| **12** | Skal en øvelse ud af programmet? | Flere måneder | Identifikation af specifikke øvelser der falder/stagnerer. | `BlockOutcome.kt` (`notProgressing`), `BlockLiftsSection` (`AnalyticsScreen.kt`). |
| **13** | Er jeg blevet stærkere (absolut/relativt)? | Langsigtet | Langsigtet absolut styrketrend, relativ styrke (e1RM/BW) og PR'er. | `StrengthTrend.kt`, `RelativeStrength.kt`, `OneRMCalculator.kt`, `ActualRepPrCalculator.kt`. |
| **14** | Kan jeg gendanne min historik? | Langsigtet | Valideret dataeksport, backup-integritet og format-migrering. | `BackupRepository.kt`, `BackupPayload.kt`, `BackupViewModel.kt`. |

---

## 4. Audit-metode for hver beslutning

For hver beslutning i tabellen skal revieweren besvare følgende 4 spørgsmål:

1. **Hvad kræver beslutningen?** Hvilket tal, hvilken sammenligning eller hvilken dom skal løfteren have?
2. **Har appen det?** Findes beregningen i `domain/`, findes data i `data/`, og findes visningen i `ui/`?
3. **Kommer det frem i tide?** Er signalet til stede på den skærm hvor beslutningen træffes, *inden* brugeren handler?
4. **Skal brugeren forlade appen eller lave hovedregning?** Kræver det eksterne apps, lommeregner eller hukommelse?

### Sammenhæng mellem optælling og Dom (Sektion 1)
Dommen (A, B, C eller D) udledes direkte af fordelingen i denne tabel:
- **A (Logværktøj):** Flertallet af beslutninger er `USTØTTET` eller `UNÅELIG`. Appen gemmer primært historik.
- **B (Træningsværktøj):** Beslutninger på horisonterne *Nu* og *Denne uge* er `STØTTET`. Løfteren får god støtte under passet, men mangler langsigtet periodiseringsstøtte.
- **C (Beslutningsværktøj):** Næsten alle horisonter (Nu, I dag, Uge, 4-8 uger, Flere mdr) er `STØTTET` eller bevidst `DELVIST` (manuel kontrol).
- **D (Training Intelligence):** Fuld lukket feedback-loop med prædiktive modeller, adaptiv regulering og automatisk optimering på tværs af alle 6 horisonter.
