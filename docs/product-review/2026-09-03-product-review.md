# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-09-03, i Antigravity orchestrator-kørsel.
Baseline er `2026-08-30-product-review.md`.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.agents/skills/training-product-review/SKILL.md` er fulgt fra disk.
Kilder og evidens: `domain/` (25 filer), `data/local/`, `data/repository/`, `ui/screens/`, `owner_decisions.md` (12 filer), `analyze_backup.py` kørsel (fejlede pga. ingen backup, fallback til warning), git log (26 commits siden 2026-08-30), `baseline.md`.

---

## Status på hvert tidligere ID

| ID | Status | Evidens & Begrundelse (`fil:linje` eller commit) |
| :--- | :--- | :--- |
| **PR-01 til PR-16** | `LUKKET` | Forbliver lukket jf. baseline. Ingen regressioner fundet. |
| **PR-17** | `[AFVENTER NÆSTE SKEMAÆNDRING]` | Sanering af udgåede Room-kolonner udskydes fortsat til næste nødvendige Room skemaændring jf. ejerens tidligere beslutning. |
| **PR-18** | `LUKKET (Do Not Build)` | Skarpere advarselsfarver på volumenafvigelser i Volume Cockpit afvist af ejeren. |

---

## 1. Dom

**B+ — et robust og disciplineret træningssystem, der udfylder rollen som beslutningsværktøj for erfarne styrkeløftere.**

Fase 3's optælling er **11 `STØTTET` / 2 `DELVIST` / 0 `UNÅELIG` / 1 `USTØTTET`**. Systemet støtter atleten optimalt på tværs af de kortsigtede og langsigtede horisonter. De seneste 26 commits har fokuseret udelukkende på at standardisere haptisk feedback, tilgængelighed og visuel konsistens på tværs af alle appens modale ark og dialogbokse (Wave 1-5, Clusters A-C). Dette tjener produktprincipperne om "Radical Clarity" og minimerer den kognitive belastning under træning, når atletens hjerne er træt.

**Undersøgt i denne kørsel:**
- `app/src/main/java/com/example/mymenuapp/domain/` (25 filer + mapper).
- Git log for de seneste 26 commits, som alle omhandler UX/UI-polering (modals og dialogs).
- `PRODUCT.md` og `DESIGN.md` for at verificere designfilosofien.

**Ikke undersøgt:**
- Fysisk kørsel via ADB eller enhedsafhængige UI-tests.

---

## 2. Kerne-loop & Beslutningstabel

### Det faktiske kerne-loop
```text
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
 │                                │              ▲
 │                                └── program ───┘
 └── manuel blokjustering ◄────────── info i Coach's Corner (bevidst manuelt)
 │
 └──► BACKUP (valideret) ──► RESTORE
```

### Datatilgængelighed (fra `analyze_backup.py`)

> [!WARNING]
> **Ingen IronLog backup-fil fundet i projektmappen**
> Der blev søgt i `docs/` og projektmappen efter en gyldig IronLog backup-eksport (`ironlog-backup-*.json`).
>
> *Alle anbefalinger i produktrapporten, som beror på brugerdata (RPE, BW, noter), er derfor markeret med `[UVERIFICERET]`.*

### Decision Mapping (Fase 3)

*Bemærk: Ingen ændringer siden baseline. UX-poleringen har ikke ændret domænestøtten, men gjort interaktionen mere friktionsløs (Cognitive Load).*

| Beslutning | Horisont | Hvad kræver den? | Klass. | Rettidighed & Skærmplacering | Evidens (`fil:linje`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Hvilken vægt på stangen?** | Nu | Målvægt og reps baseret på progression & historik. | `STØTTET` | **I tide.** Vises i sætrækken på Log. | `ProgressionEngine.kt:45`, `WorkoutPageBuilders.kt:104` |
| **2. Hvad løftede jeg sidst?** | Nu | Sidste gennemførte vægt × reps på samme øvelse. | `STØTTET` | **I tide.** Vises i referencefelt under sessionen. | `WorkoutSessionComponents.kt:496` |
| **3. Er jeg for træt til dette sæt?** | Nu | Intra-session fatigue monitorering. | `USTØTTET` | **Ikke til stede.** Fravalgt af ejeren (PR-01). | `docs/analytics/owner_decisions.md` |
| **4. Hvor lang pause skal jeg holde?** | Nu | Anbefalet pausetid pr. øvelse og timer. | `STØTTET` | **I tide.** RestTimerBar tæller ned i bunden under session. | `TimerManager.kt:35` |
| **5. Kør som planlagt eller skalér ned?** | I dag | Pre-session readiness check-in før start. | `DELVIST` | **Forskudt.** Pre-survey fravalgt. Data måles post-session i Analytics. | `ReadinessAdvisor.kt:70` |
| **6. Byt en øvelse ud (substitution)?** | I dag | Ækvivalente øvelser i samme muskelgruppe. | `STØTTET` | **I tide.** QuickExercisePickerSheet. | `QuickExercisePickerSheet.kt:45` |
| **7. Er jeg på pace mod volumenmålet?** | Denne uge | Gennemførte vs. planlagte sæt pr. muskelgruppe. | `STØTTET` | **I tide.** Vises i Volume Cockpit. | `EffectiveWeeklyTarget.kt:15` |
| **8. Skal vægten op/ned på dette løft?** | 4–8 uger | Progressionsberegning ud fra sæt og RPE. | `STØTTET` | **I tide.** Beregnes post-workout via ProgressionEngine. | `ProgressionEngine.kt:80` |
| **9. Skal jeg deloade nu?** | 4–8 uger | Signal om akkumuleret træthed / stagnation. | `DELVIST` | **I tide.** Coach's Corner konstaterer; bevidst manuelt. | `ReadinessAdvisor.kt:164` |
| **10. Leverer programmet nok volumen?** | Flere måneder | Planlagt volumen vs target volumen. | `STØTTET` | **I tide.** Integreret direkte i Program Builder. | `PlannedVolumeCalculator.kt:30` |
| **11. Virker blokken — videre eller om?** | Flere måneder | Samlet vurdering af fremgang/stagnation over blokken. | `STØTTET` | **I tide.** OverallCard i Analytics. | `AnalyticsViewModel.kt:650` |
| **12. Skal en øvelse ud af programmet?** | Flere måneder | Identifikation af specifikke øvelser der falder. | `STØTTET` | **I tide.** Analytics Exercise fane. | `StrengthTrend.kt:40` |
| **13. Er jeg blevet stærkere?** | Langsigtet | Absolut styrketrend, relativ styrke og PR'er. | `STØTTET` | **I tide.** Analytics Exercise fane. | `RelativeStrength.kt:25` |
| **14. Kan jeg gendanne min historik?** | Langsigtet | Valideret dataeksport, backup-integritet. | `STØTTET` | **I tide.** Settings → Backup & Restore. | `BackupRepository.kt:35` |

---

## 3. Fund

Der er identificeret **0 nye kritiske fund** i denne kørsel. Arbejdet i de seneste 26 commits har centreret sig om at raffinere brugeroplevelsen ("UI Impeccable Polish"), hvilket direkte understøtter evnen til at betjene appen med "træt hjerne".

| ID | Titel | Evidens (`fil:linje`) | Hvorfor det betyder noget (Beslutning & Linse) | Forslag | Handoff | Prioritet |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| — | *Ingen åbne fund* | — | Samtlige identificerede beslutninger er understøttet i overensstemmelse med ejerens doktrin. *Cognitive Load* linsen bekræfter at standardiseringen af haptisk feedback og dialogbokse minimerer stress under træning. | Fortsæt nuværende arkitekturretning. | — | `Low` |

---

## 4. Findes allerede, når aldrig frem

*Følgende beregninger/felter eksisterer i koden, men når bevidst ikke UI jf. gældende ejerbeslutninger:*

1. **`TrainingFrequency.restDays` & `TrainingFrequency.restDaysPerWeek`** (`TrainingFrequencyCalculator.kt:21, 26`):
   - Beregnes i `TrainingFrequencyCalculator`, men udlæses ikke i UI jf. ejerbeslutning. Forbliver bevidst skjult.
2. **`ReadinessTone.ERROR`** (`ReadinessAdvisor.kt:17`):
   - Enum-værdi uden aktiv producer for at undgå unødig alarmisme.

---

## 5. Do Not Build

Følgende punkter er eksplicit afvist af ejeren og må **ikke** genintroduceres:
1. **Pre-session readiness check-in:** Forhindrer hurtig start af træning; survey foretages post-session.
2. **Intra-session fatigue auto-regulering / load warnings:** Forstyrrer atletens fokus under sæt.
3. **Teknik-cues (`defaultCues`) i øvelsesvisningen:** Skaber kognitiv støj på skærmen.
4. **Automatisk program-deload ud fra ét løfts stagnation:** For vidtrækkende konsekvens for hele programmet.
5. **Klikbare genveje / handlingsknapper i Coach's Corner:** Dommen konstaterer, den foreskriver ikke.
6. **Advarselsfarver på volumenafvigelser i Volume Cockpit:** Afvist (forhindrer alarm fatigue og bevarer et roligt miljø).

---

## 6. Spørgsmål til ejeren

1. **Vedrørende PR-17 (Databasesanering):** Sanering af udgåede Room-kolonner afventer næste nødvendige Room skemaændring. Er der nye planlagte entitets- eller skemaændringer på trapperne, hvor vi skal rydde op i samme migration?

---

Gemt i: `docs/product-review/2026-09-03-product-review.md`
