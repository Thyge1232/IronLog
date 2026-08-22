# Implementation Log & Owner Decision Templates

## 1. Implementation Log Entry Template
Append to `docs/<skærmnavn>/implementation_log.md`:

```markdown
## [YYYY-MM-DD] - Implementation for `<skærmnavn>` (#<ID>)

- **Handoff-fil:** `docs/<skærmnavn>/handoffs/<skærmnavn>-handoff.md`
- **ID:** `<ID>`
- **Status:** `IMPLEMENTED` | `PARTIAL` | `SKIPPED` | `BLOCKED` | `SUPERSEDED BY #<ID>`
- **Tilvalgt løsning:** Beskrivelse af den implementerede ændring.
- **Fravalgte alternativer:** Hvilke alternativer blev overvejet og hvorfor de faldt.
- **Begrundelse:** Hvorfor denne løsning bedst opfylder acceptkriterierne.
- **Acceptkriterier adresseret:** Liste over opfyldte kriterier.
- **Ændrede filer:**
  - `app/src/main/java/com/example/mymenuapp/...`
- **Verifikation:** `testDebugUnitTest` (pass), `assembleDebug` (pass), `verifyDesign` (pass).
- **Resterende risiko:** Eventuelle edge cases eller uafklarede punkter.
```

## 2. Owner Decision Template
Append to `docs/<skærmnavn>/owner_decisions.md`:

```markdown
## [YYYY-MM-DD] - Ejerbeslutning for skærm: `<skærmnavn>` (#<ID>)

- **Handoff-fil:** `docs/<skærmnavn>/handoffs/<skærmnavn>-handoff.md`
- **Problemstilling:** Beskriv tvetydigheden eller valget.
- **Beslutning:** `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET YYYY-MM-DD — begrundelse]`.
- **Valgt løsning:** Hvad der blev bygget.
- **Begrundelse:** Hvorfor dette valg er mest konservativt og M3-konformt.
```
