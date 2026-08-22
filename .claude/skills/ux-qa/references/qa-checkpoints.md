# QA Checkpoints & Verification Areas (IronLog)

## The 8 QA Checkpoints

### 1. Regressioner i Bestående Funktionalitet
- Monospace-datasprog for KG / REPS / RPE intakt (`DataFontFamily` med `tnum`).
- Ingen nye farver uden for paletten; ingen hårdkodede hex-værdier uden flag.
- Expand/collapse, ADD SET, REMOVE SETS, hviletimer fungerer som forventet.
- Offline-logning og lokal SQLite-drift er aldrig blokeret.

### 2. Forretningslogik og State
- Ingen duplikeret lokal UI-state hvor ViewModel ejer dataene.
- Undo genskaber præcis samme data (sæt, rækkefølge, tidsstempler).
- Locale er eksplicit sat til `Locale.US` eller `Locale.ENGLISH` på alle formaterede tal.
- Dispatchers injiceres altid — ingen hårdkodet `Dispatchers.IO`.

### 3. Handoff-Compliance pr. ID
- Måltilstanden er reelt opfyldt (dp, kontrast, M3 komponenter, interaktioner).
- Acceptkriterierne er verificeret mod kode og pixelmål.

### 4. Build og Test Porte
- Alle tre porte kørt: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `./gradlew verifyDesign`.
- **Falsification check (Falsk tryghed):** Verificér at nye tests rent faktisk fejler ved forkert logik.
- `docs/baseline.md` opdateret i samme commit, hvis testtallet er ændret.

### 5. Tilgængelighed & Semantik
- Interaktive elementer har korrekt semantics; statuselementer er ikke klikbare.
- Farve er aldrig eneste statusbærer (altid ikon, tekst eller form sammen med farve).
- `contentDescription` er på engelsk.

### 6. Scope Creep & Efterladenskaber
- Ingen ændringer uden for handoffens tildelte ID'er (`[SCOPE CREEP]`).
- Ingen død kode, ubrugte konstanter eller efterladte hjælpefunktioner.

### 7. Log-Ærlighed
- Stemmer `docs/<skærmnavn>/implementation_log.md` 100% overens med den faktiske `git diff`?
- Er afsluttede ID'er flippet i samme commit?

### 8. Commit-Hygiejne
- Indeholder committen kun rundens egne filer (ingen utilsigtede filer fra andre agenter)?
