# Product review — IronLog som ét træningssystem (DELTA)

Kørsel: 2026-08-27, i Antigravity orchestrator-kørsel.
Baseline er `2026-08-20-product-review.md`.

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.agents/skills/training-product-review/SKILL.md` er fulgt fra disk.

---

## Status på hvert tidligere ID

| ID | Status | Evidens |
| :--- | :--- | :--- |
| **PR-01 til PR-16** | `LUKKET` | Forbliver lukket jf. baseline 2026-08-20. Ingen regressioner fundet. |
| **PR-17** | `[AFVENTER NÆSTE SKEMAÆNDRING — ejerens valg 2026-08-27]` | Sanering af udgåede kolonner udskydes til næste nødvendige Room skemaændring jf. ejersvar 2026-08-27. |

---

## 1. Dom

**B — et stærkt og præcist træningsværktøj, med den ene fod solidt i C (beslutningsværktøj for erfarne styrkeløftere).**

Fase 3's optælling er **10 `STØTTET` / 2 `DELVIST` / 0 `UNÅELIG` / 2 `USTØTTET`**. Samtlige uopnåelige led er håndteret. De to delvise skyldes fortsat ejerens fravalg af pre-session check-in og manuel håndtering af deloads, for at fastholde træningsfokus uden at overkomplicere det kognitive load før træning. Med fusionen af Program Builder og Volume Cockpit er planlægningsfasen (Horisont: Flere måneder) blevet markant stærkere.

---

## 2. Kerne-loop & Beslutningstabel

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
 │                                │              ▲
 │                                └── program ───┘
 └── manuel blokjustering ◄────────── info i Coach's Corner (bevidst manuelt)
 │
 └──► BACKUP (valideret) ──► RESTORE
```

> [!WARNING]
> **Backup-analyse:** Ingen IronLog backup-fil fundet. Datatilgængelighed for felter som RPE og BW kunne ikke verificeres. Eventuelle nye anbefalinger relateret til disse er derfor markeret med `[UVERIFICERET]`.

### Decision Mapping (Fase 3)

| Beslutning | Horisont | Hvad kræver den? | Klass. | Rettidighed & Skærmplacering | Evidens (`fil:linje`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1-9, 11-14** | Div. | Uændret fra forrige baseline. | `STØTTET`/`DELVIST`/`USTØTTET` | Se 2026-08-20 rapport. | Div. |
| **10. Leverer programmet nok volumen?** | Flere måneder | Planlagt volumen vs target volumen. | `STØTTET` | **I tide.** Vises nu endnu stærkere i Program Builder via den nylige Volume Cockpit-fusion. | `ProgramBuilderScreen.kt`, `VolumeCockpitScreen.kt` |

---

## 3. Fund

| ID | Titel | Evidens (`fil:linje`) | Hvorfor det betyder noget | Forslag | Handoff | Prioritet |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **PR-18** | Tydeligere visualisering af over-/undervolumen efter Cockpit-fusion | `VolumeCockpitScreen.kt` og `LedgerRowView.kt` | Linse: Cognitive Load | Afvist af ejeren jf. Grill-me Mulighed C. Cockpittets nuværende balancerede udtryk bevares. | `LUKKET` | `Do Not Build` |

---

## 4. Findes allerede, når aldrig frem

1. **`TrainingFrequency.restDays` & `TrainingFrequency.restDaysPerWeek`** (`TrainingFrequencyCalculator.kt`):
   - Beregnes internt, men udlæses ikke i UI jf. ejerbeslutning. Forbliver bevidst skjult.
2. **`ReadinessTone.ERROR`** (`ReadinessAdvisor.kt:17`):
   - Enum-variant uden aktiv producer. Beholdes som sikkerheds-enum uden funktionel skade.

---

## 5. Do Not Build

Følgende punkter er eksplicit afvist af ejeren og må ikke genintroduceres:
1. Pre-session readiness check-in.
2. Intra-session fatigue auto-regulering / load warnings.
3. Teknik-cues (`defaultCues`) i øvelsesvisningen.
4. Automatisk program-deload ud fra ét løfts stagnation.
5. Klikbare genveje / handlingsknapper i Coach's Corner.
6. **Advarselsfarver på volumenafvigelser i Volume Cockpit (PR-18):** Afvist af ejeren 2026-08-27 efter Grill-me session. Tolerancebåndet (±20%) og de afdæmpede statuspiller i LedgerRowView bevares uændret for at forhindre kognitiv støj og alarm fatigue under programplanlægning.

---

## 6. Spørgsmål til ejeren

1. **Vedrørende PR-17 (Databasesanering):** Skal den hængende oprydning eksekveres i en separat byggerunde, eller foretrækker du at vi venter til næste planlagte skema-ændring?
   - **Ejerens afgørelse 2026-08-27:** Afventer næste nødvendige skemaændring.
2. **Vedrørende PR-18 (Volume Cockpit visualisering):** Ønsker du advarselsfarver implementeret for muskelgrupper, der afviger fra volume target, eller foretrækker du det nuværende dæmpede udtryk?
   - **Ejerens afgørelse 2026-08-27:** Mulighed C valgt (Do Not Build). Cockpittets nuværende balancerede udtryk beholdes uændret.

Gemt i: docs/product-review/2026-08-27-product-review.md
