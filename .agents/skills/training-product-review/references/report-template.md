# Rapportskabelon — Training Product Review

Dette dokument er den autoritative markdown-skabelon for rapporter genereret af `training-product-review`.

Rapporten gemmes altid i:
`docs/product-review/<ÅÅÅÅ-MM-DD>-product-review.md`

---

```markdown
# Product review — IronLog som ét træningssystem [DELTA hvis relevant]

Kørsel: <ÅÅÅÅ-MM-DD>, i Antigravity orchestrator-kørsel.
[Hvis DELTA: Baseline er `<forrige-dato>-product-review.md`, som står urørt.]

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**

**Skill:** `.agents/skills/training-product-review/SKILL.md` er fulgt fra disk.
Kilder og evidens: [Angiv undersøgte områder: fx domain/ (X filer), data/local/, data/repository/, owner_decisions.md (X filer), reachability søgninger, analyze_backup.py output, baseline.md (X tests)].

---

[HVIS DELTA-KØRSEL: INKLUDER DENNE SEKTION ØVERST]
## Status på hvert tidligere ID

| ID | Status | Evidens & Begrundelse (`fil:linje` eller commit) |
| :--- | :--- | :--- |
| **PR-01** | `LUKKET` / `ÅBEN` / `REGRESSION` / `BORTFALDET` | Præcis forklaring med fil:linje eller beslutningshenvisning. |
| **PR-02** | ... | ... |

*Alle tidligere fund skal have én af de 4 statusser før nye fund behandles.*
---

## 1. Dom

**[A / B / C / D] — [Kort definition: fx B — et stærkt træningsværktøj med træk mod C (beslutningsværktøj for erfarne styrkeløftere)].**

Begrundelse i maksimalt tre sætninger, forankret direkte i Fase 3 Decision Mapping optællingen:
Fase 3 optællingen er **X `STØTTET` / Y `DELVIST` / Z `UNÅELIG` / W `USTØTTET`**. [Opsummer de væsentligste årsager til karakteren].

**Undersøgt i denne kørsel:**
- [Konkret liste over gennemgåede pakker, filer og moduler]
- Output fra `analyze_backup.py` for datagrundlag
- Ejerbeslutninger i `docs/*/owner_decisions.md`

**Ikke undersøgt:**
- [Hvad der bevidst eller afgrænset ikke er gennemgået, fx specifikke AI-promptfiler eller adb-handlinger]

---

## 2. Kerne-loop & Beslutningstabel

### Det faktiske kerne-loop
```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
 │                                │              ▲
 └── [eventuelle svage/brudte led med fil:linje] ┘
```
1. **PLAN → TRAIN:** [`fil:linje`] Beskrivelse af overgang.
2. **TRAIN → MEASURE:** [`fil:linje`] Beskrivelse af overgang.
3. **MEASURE → UNDERSTAND:** [`fil:linje`] Beskrivelse af overgang.
4. **UNDERSTAND → ADJUST:** [`fil:linje`] Beskrivelse af overgang.
5. **ADJUST → PROGRESS:** [`fil:linje`] Beskrivelse af overgang.

### Datatilgængelighed (fra `analyze_backup.py`)
[Indsæt den genererede tabel eller missing-notice fra Fase 2 backup-analysen her]

### Decision Mapping (Fase 3)

| Beslutning | Horisont | Hvad kræver den? | Klass. | Rettidighed & Skærmplacering | Evidens (`fil:linje`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Hvilken vægt på stangen?** | Nu | Målvægt og reps baseret på progression. | `STØTTET` | **I tide.** Vises i sætrækken på Log. | `WorkoutPageBuilders.kt:104` |
| **2. Hvad løftede jeg sidst?** | Nu | Sidste vægt × reps på øvelsen. | `STØTTET` | **I tide.** Vises i header under session. | `WorkoutSessionComponents.kt:496` |
| **3. Er jeg for træt til dette sæt?** | Nu | Intra-session fatigue monitorering. | `USTØTTET` | **Ikke til stede.** Fravalgt af ejeren (PR-01). | `docs/*/owner_decisions.md` |
| ... | ... | ... | ... | ... | ... |

*(Dækker de 14 standardbeslutninger fra `decision-matrix.md` plus eventuelle kontekstspecifikke).*

---

## 3. Fund

*Maksimalt 8 fund i alt. Fund der ikke berører en konkret beslutning fra Fase 3 er udelukket. Handoffs skal altid specificere berørte filstier og konkrete acceptkriterier til builder-agenter (`domain-builder`, `ui-builder`).*

| ID | Titel | Evidens (`fil:linje`) | Hvorfor det betyder noget (Beslutning & Linse) | Forslag | Handoff | Prioritet |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **PR-XX** | [Klar, handlingsorienteret titel] | `Fil.kt:linje` (både skrivere & læsere) | Rammer beslutning [X]. Linse: [Valgfri linse, max 1]. Konsekvens for løfteren. | Konkret forslag til løsning inkl. berørte filstier og acceptkriterier. | `domain-builder` / `ui-builder` / `ui-prototyper` | `Critical` / `High` / `Medium` / `Low` |

### Handoff-kategorier:
- **`domain-builder`**: Forretningslogik, beregningsmotorer, Room queries/DAO, Flow pipelines eller datamodeller uden UI.
- **`ui-builder`**: Jetpack Compose implementation på eksisterende eller nye skærme/ark ud fra etableret design.
- **`ui-prototyper`**: Komplekse UI-interaktioner eller dashboards, der kræver visuel mockup/brugergodkendelse i HTML/Tailwind før Compose-kodning.

---

## 4. Findes allerede, når aldrig frem

*Forretningslogik, use cases eller felter i `domain/` eller `data/`, som er implementeret, men som aldrig når brugeren i UI (`UNÅELIG`). Kræver rækkeviddebevis (0 aktive kaldere/skrivere).*

1. **`SymbolNavn`** (`Fil.kt:linje`):
   - Beregnes i ..., men bindes ikke i UI.
   - Bevis: Grep efter `SymbolNavn` viser kun deklarationen og interne tests.

---

## 5. Do Not Build

*Features og tiltag, der aktivt frarådes for at beskytte systemets integritet, reducere kognitiv støj, eller som er eksplicit afvist af ejeren i `owner_decisions.md`.*

1. **[Titel]**: [Begrundelse, kobling til Goodhart, kognitiv load eller ejerbeslutning].
2. **...**: ...

---

## 6. Spørgsmål til ejeren

*Konkrete, uafklarede designvalg, prioriteringer eller antagelser. Gæt aldrig hvad ejeren ønsker — spørg eksplicit.*

1. **[Emne/Fund ID]**: [Præcist spørgsmål med valgmuligheder eller konsekvensbeskrivelse].

---

Gemt i: `docs/product-review/<ÅÅÅÅ-MM-DD>-product-review.md`
```
