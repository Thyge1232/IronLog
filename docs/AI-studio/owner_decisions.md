# Owner decisions — AI Coach Studio

Beslutninger der ændrer hvad appen GØR eller FORTÆLLER, ikke hvordan den ser ud.
Builderen træffer dem ikke.

---

## 2026-08-13 — Ejerbeslutning for skærm: `ai-studio` (#A2, anden halvdel)

- **Handoff-fil:** `docs/AI-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt/Tvetydighed:** `selectActiveExercises()` sætter `strengthTrendExerciseIds = activeIds`, altså den **erstatter** markeringen. Knappen hedder "Select Logged (26)". Har brugeren manuelt valgt en øvelse der ikke er logget i perioden, forsvinder den uden varsel når knappen trykkes. Labelen lover "Select", ikke "Replace".
- **Autonom Beslutning:** INGEN. Ikke implementeret.
- **Fravalgte alternativer:** At vælge udvidelse (`activeIds + nuværende`) på egen hånd. Fravalgt fordi det ændrer hvad knappen gør, ikke hvordan den ser ud, og fordi begge adfærd er forsvarlige: erstatning giver en forudsigelig "nulstil til de loggede", udvidelse bevarer brugerens eget arbejde.
- **Begrundelse:** CLAUDE.md regel 16 — et bredt "ret det hele" er ikke godkendelse af designvalgene indeni.
- **Konsekvens:** Undo dækker nu "Clear All", men IKKE tab af manuelle valg via "Select Logged". Den sti sletter stadig i stilhed.
- **Spørgsmål til ejeren:** Skal "Select Logged" udvide markeringen frem for at erstatte den? Alternativt: skal den beholde erstatnings-adfærden og få samme undo som "Clear All"?
- **Status:** `[BLOCKED — afventer ejer]`

---

## 2026-08-13 — Ejerbeslutning for skærm: `ai-studio` (#A10)

- **Handoff-fil:** `docs/AI-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt/Tvetydighed:** Fravælges "Strength Trend" under Include Metrics, fjernes hele Trend Exercises-kortet fra skærmen (`AiExportScreen.kt`, betingelsen om `MetricType.Strength_Trend in includedMetrics`). Brugerens fire valgte øvelser bevares i prefs, men kortet forsvinder uden forklaring, og layoutet hopper.
- **Autonom Beslutning:** INGEN. Ikke implementeret.
- **Fravalgte alternativer:** At vise kortet deaktiveret på egen hånd. Fravalgt fordi det ændrer hvad skærmen fortæller om brugerens gemte valg: i dag ser det ud som om valgene er væk, og et deaktiveret kort ville sige det modsatte. Det er en udmelding, ikke en styling.
- **Begrundelse:** Samme som ovenfor.
- **Konsekvens:** Kortet forsvinder fortsat uforklaret. Lav severity — tilstanden er reversibel ved at slå metricen til igen, og valgene overlever.
- **Spørgsmål til ejeren:** Skal kortet (a) blive stående deaktiveret med en kort forklaring, (b) forsvinde som nu, eller (c) forsvinde men med en snackbar der siger at valgene er gemt?
- **Status:** `[BLOCKED — afventer ejer]`

---

## 2026-08-13 — Teknisk afvigelse for skærm: `ai-studio` (#A7)

Ikke en ejerbeslutning, men noteret her fordi den afviger fra en skreven spec.

- **Handoff-fil:** `docs/AI-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt:** Acceptkriteriet lyder "subLabel ≤ 14 sp **og dæmpet farverolle**". Dæmpning via alpha kan ikke leveres uden at bryde kontrastkravet: `onPrimaryContainer` ved alpha 0,7 måler 3,16:1 i lyst tema mod kravet på 4,5:1.
- **Autonom Beslutning:** Størrelsen sat til `labelSmall` (11 sp) mod labelens 14 sp Bold. Farven holdt på fuld `onPrimaryContainer` (5,49:1 lyst, 8,10:1 mørkt), men rollen rettet fra `onSurface`, som var forkert for en `primaryContainer`-flade.
- **Begrundelse:** Kontrast vejer tungere end en stilistisk dæmpning, og størrelsesforskellen på 11 mod 14 sp Bold leverer underordningen alene.
- **Konsekvens:** Specens hensigt er opfyldt; dens bogstav er ikke. Revieweren skal enten acceptere afvigelsen eller omformulere kriteriet — ikke forsvare det.
- **Status:** `[AUTO-BESLUTTET — kræver ejer-review]`
