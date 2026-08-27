# Nøglemotorer og Dataflow i IronLog

Dette dokument beskriver de centrale beregningsmotorer, datamodeller og dataflows i IronLog.
Brug det som teknisk opslagsværk ved implementering og ændring af domænelogik.

---

## 1. ProgressionEngine (`domain/ProgressionEngine.kt`)

Appens centrale motor til progressions- og back-off-beregninger.

### Kernefunktioner
- **`evaluateSession(strategy, sets, prescribedWeight): SessionVerdict`**
  - Returnerer `SessionVerdict.PROGRESS`, `HOLD` eller `REGRESS`.
  - **Symmetrisk regel:** *Alle* governing sets skal opfylde mål for at progrediere (`metReps && withinEffort && !underPrescribed`), og *alle* skal misse for at regrediere (`missedReps && overEffort`). Alt andet giver `HOLD`.
  - Ufuldstændige sæt (`rpe == null`) eller sæt løftet lettere end `prescribedWeight` blokerer for progression.
- **`calculateNextSessionTarget(...)`**
  - Kun en session der har opnået `PROGRESS` læser den løftede vægt.
  - Ved `HOLD` eller `REGRESS` forankres målet i den ordinerede vægt (`anchor = prescribedWeight ?: base`).
  - Vægttab sker først ved anden konsekutive fejl (`failureStreak >= 1`).
- **`calculatePreviewBackoffs(topWeight, topRpe, strategy, maxTotalSets)`**
  - Beregner vægt, reps og RPE for back-off sæt.
  - Vægt afrundes ned via `floorToIncrement(topWeight * safePercentage, smallestIncrementKg)`.
  - Back-off RPE beregnes via `backoffRpe(topRpe)`.
- **`backoffRpe(topRpe: Float): Float`**
  - Formel: `(topRpe - 2.0f).coerceAtLeast(HardSetConstants.RPE_THRESHOLD)` (7.0f).
  - Sikrer at back-offs tælles som hårde sæt i volumenberegninger.
- **`floorToIncrement(value: Double, increment: Float): Double`**
  - Formel: `floor((value + 1e-9) / inc) * inc`.
  - Epsilonen `1e-9` forhindrer IEEE 754 floating point unøjagtigheder (f.eks. at 72.5 / 2.5 bliver 28.99999999 og runder ned til 70.0).

---

## 2. Vægt- og Plate-beregninger & Afrunding

### Regler for vægthåndtering
1. **Afrunding:** Brug altid `ProgressionEngine.floorToIncrement` med specifik `smallestIncrementKg` (f.eks. 1.25 kg, 2.5 kg).
2. **Formatering:** Brug `com.example.mymenuapp.ui.components.formatWeight(v: Double)` og `fmtInc(v: Float)`.
   - Hvis heltal: formateres som helt tal (`100`).
   - Hvis decimal: formateres uden unødvendige nuller (`102.5`).
3. **Pladskalkulation / Skiver:**
   - Standard stangvægt: 20.0 kg (eller som konfigureret).
   - Netto skivevægt per side: `(totalWeight - barWeight) / 2.0`.
   - Skal altid respektere diskrete skivestørrelser (25, 20, 15, 10, 5, 2.5, 1.25, 0.5 kg).

---

## 3. Volume Cockpit & `domain/volume/`

Volumenberegning og periodisering i IronLog (fusioneret august 2026).

### Komponenter
- **`PlannedVolumeCalculator`:**
  - Beregner ugentlig og cyklus-volumen baseret på `ProgramVolumeInputs`.
  - Gate2Port tilstandsberegning (Under / On Target / Over).
- **`EffectiveWeeklyTarget`:**
  - Beregner effektivt målområde for muskelgrupper.
  - Clamper måltal mellem 2 og 36 sæt/uge for at forhindre ekstreme eller urealistiske værdier.
- **`VolumeTolerance`:**
  - Beregner tolerancebånd for målopfyldelse:
    - Nedre grænse: `(target * 4) / 5` (80%)
    - Øvre grænse: `((target * 6) + 4) / 5` (120%)
- **`RotationFactor`:**
  - Håndterer mikrorotationer og ikke-7-dages split-cyklusser (f.eks. 8-dages cyklusser eller asynkrone splits).
- **`VolumeLedger` & `VolumeChain`:**
  - Datastrukturer til at aggregere direkte og indirekte muskelvolumen per øvelsesslot.

---

## 4. AI Report Engine & Coaching Patches

Ansvarlig for prompts, data-udtræk og import af AI-coaching forslag uden eksterne API-kald.

### Arkitektur
```
[App Database / Analytics]
       │
       ▼
AiReportEngine.buildPrompt(ActiveProgramContext, NextSession, ...)
       │
       ▼
Tekst + Tokentælling ──► Clipboard + Intent (brugeren åbner ChatGPT/Gemini)
                               │
       ┌───────────────────────┘
       ▼
Bruger indsætter AI-svar som JSON / tekst
       │
       ▼
domain/ai/AiPatchParser.parse(raw)
       │
       ▼
domain/ai/AiPatchValidator.validate(...) ──► Sealed ValidatedAiPatch
       │
       ▼
Bruger godkender ændringer ──► ProgramDao / WorkoutDao persisterer
```

### Kritiske retningslinjer
- **Deterministisk tal- og datoformatering:**
  - `Locale.US` SKAL anvendes ved alle talformateringer (`formatRpe`, `formatWeight`, RPE-afvigelser).
  - Komma-separerede decimaler (f.eks. `116,4`) forvirrer AI-modellers parsere og JSON-kodere.
- **RPE Adherence SSOT:**
  - Samme definition deles mellem `AnalyticsCalculator`, `AiReportEngine` og CSV-eksporten.
  - Sæt uden RPE tæller i nævneren (total sets), men kan ikke være on-target.
- **Validering:**
  - `AiPatchValidator` tjekker at foreslåede vægte, reps og øvelses-id'er er gyldige og inden for sikre intervaller før anvendelse.

---

## 5. BackupRepository & Data-persistens

Eksport og import af brugerens fulde historik via Android SAF (Storage Access Framework).

### Eksport
- **Stream-tilstand:** Åbnes med mode `"wt"` (write-truncate). Almindelig `"w"` kan efterlade en gammel filhale hvis den nye backup er kortere end den eksisterende fil!
- **Format:** `BackupPayload` serialiseres som pretty-printed JSON via `@Named("ironlog_json") Json`.
- **Verifikation:** Backup-tidspunktet (`UserPreferencesRepository.setLastBackupAt()`) opdateres KUN hvis den netop skrevne fil kan læses og parses tilbage uden fejl.

### Import
- **Afkodning:** `ignoreUnknownKeys = true` sikrer bagudkompatibilitet med ældre formater.
- **`ZeroIdNormalizer`:**
  - Hvis importerede rækker har `id = 0` (f.eks. fra manuelt oprettede JSON-filer eller ældre versioner), tildeles de nye unikke ID'er, og alle fremmednøgler i underliggende tabeller omskrives konsistent.
- **Atomisk persistens:**
  - Databasen ryddes og genbefolkes i korrekt fremmednøgle-rækkefølge inden for én samlet `db.withTransaction`.

---

## 6. Logging Dataflow & Concurrency

Stien til at logge og toggle et sæt er appens mest kritiske loop.

### Concurrency mønster
```
Bruger trykker på sæt-række (UnifiedSetRow)
  → WorkoutSessionViewModel.toggleSetCompleted(setId, isCompleted, date)
     │ toggleMutex.withLock { ... }               // Serialiserer samtidige tryk
     │
     ├─ pageCache[date] ?: return@launch          // Ingen side => drop tryk
     ├─ computeToggleMutation(page, ...)          // Ren funktion (testet)
     ├─ _activeFocusTarget = ...                  // Sættes FØR state update
     ├─ _state.update { pageCache.put(date, ...) } // Optimistisk UI opdatering
     │
     ├─ userPrefsRepository.saveSessionStart(...) // Kun ved allerførste sæt
     ├─ startRestTimer()                          // Starter hviletimer
     └─ toggleDbChannel.trySend { ... }           // Asynkron DB-skrivning
            → LoggingRepository.updateSetCompleted(realSetId, ...)
               → WorkoutDao.updateCompleted / updateSetMetrics
```

### Back-off ID opløsning
- Back-off sæt genereres først optimistisk i UI med midlertidige negative ID'er (f.eks. `-1L`, `-2L`).
- `resolvedBackoffIds` (`CompletableDeferred<Long>`) sikrer, at tryk på et endnu ikke gemt sæt afventer databasens tildelte positive ID frem for at fejle med en ugyldig ID-skrivning.
