# Owner decisions — AI Coach Studio

Beslutninger der ændrer hvad appen GØR eller FORTÆLLER, ikke hvordan den ser ud.
Builderen træffer dem ikke.

---

## 2026-08-13 — Ejerbeslutning for skærm: `ai-studio` (#A2, anden halvdel)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt/Tvetydighed:** `selectActiveExercises()` sætter `strengthTrendExerciseIds = activeIds`, altså den **erstatter** markeringen. Knappen hedder "Select Logged (26)". Har brugeren manuelt valgt en øvelse der ikke er logget i perioden, forsvinder den uden varsel når knappen trykkes. Labelen lover "Select", ikke "Replace".
- **Autonom Beslutning:** INGEN. Spørgsmålet blev stillet til ejeren.
- **EJERENS SVAR 2026-08-13: udvid markeringen.** `selectActiveExercises()` lægger nu de loggede øvelser TIL den eksisterende markering (`nuværende + activeIds`) frem for at overskrive den. Et tryk på knappen kan dermed aldrig koste et valg, og labelen "Select" er blevet sand.
- **Fravalgte alternativer:** (a) Beholde erstatning med en undo-snackbar — ejeren valgte udvidelse, fordi en handling der ikke kan miste noget er bedre end en der kan fortrydes. (b) Lade den stå uændret.
- **Begrundelse:** CLAUDE.md regel 16 — et bredt "ret det hele" er ikke godkendelse af designvalgene indeni. Derfor blev der spurgt frem for gættet.
- **Konsekvens:** Tælleren i labelen ("Select Logged (26)") er fortsat antallet af LOGGEDE øvelser, ikke det samlede resultat. Det er bevidst: tallet beskriver hvad knappen tilføjer, og totalen står i "Done · N" nedenfor. Bemærk at knappen dermed ikke længere kan bruges som en nulstilling — den funktion har "Clear All", som nu har undo.
- **Status:** `[IMPLEMENTERET efter ejerbeslutning]`

---

## 2026-08-13 — Ejerbeslutning for skærm: `ai-studio` (#A10)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt/Tvetydighed:** Fravælges "Strength Trend" under Include Metrics, fjernes hele Trend Exercises-kortet fra skærmen (`AiExportScreen.kt`, betingelsen om `MetricType.Strength_Trend in includedMetrics`). Brugerens fire valgte øvelser bevares i prefs, men kortet forsvinder uden forklaring, og layoutet hopper.
- **Autonom Beslutning:** INGEN. Spørgsmålet blev stillet til ejeren.
- **EJERENS SVAR 2026-08-13: kortet bliver stående, deaktiveret.** Chipsene vises men kan ikke trykkes, "Add exercise" udgår helt, og der står "Turn on Strength Trend to edit — these stay saved".
- **Fravalgte alternativer:** (a) Lade kortet forsvinde med en snackbar der bekræfter at valgene er gemt. (b) Lade det stå uændret.
- **Begrundelse:** Samme som ovenfor — det er en udmelding om brugerens gemte data, ikke en styling.
- **Konsekvens og en bevidst undtagelse:** Forklaringslinjen bryder CLAUDE.md regel 26. Den er beholdt alligevel, fordi kortet er inaktivt af en årsag der ligger på et ANDET kort længere nede på skærmen — det kan hverken udledes af titlen eller af chipsene, og uden linjen ser kortet blot ud til at være i stykker. Reglen siger selv at en undertekst er berettiget når rækken gør noget der ikke kan udledes af dens navn.
- **"Add exercise" udgår frem for at stå grå:** en grå knap inviterer stadig til et tryk, og arket den åbner ville producere et resultat der ikke kan bruges.
- **Status:** `[IMPLEMENTERET efter ejerbeslutning]`

---

## 2026-08-13 — Teknisk afvigelse for skærm: `ai-studio` (#A7)

Ikke en ejerbeslutning, men noteret her fordi den afviger fra en skreven spec.

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Konflikt:** Acceptkriteriet lyder "subLabel ≤ 14 sp **og dæmpet farverolle**". Dæmpning via alpha kan ikke leveres uden at bryde kontrastkravet: `onPrimaryContainer` ved alpha 0,7 måler 3,16:1 i lyst tema mod kravet på 4,5:1.
- **Autonom Beslutning:** Størrelsen sat til `labelSmall` (11 sp) mod labelens 14 sp Bold. Farven holdt på fuld `onPrimaryContainer` (5,49:1 lyst, 8,10:1 mørkt), men rollen rettet fra `onSurface`, som var forkert for en `primaryContainer`-flade.
- **Begrundelse:** Kontrast vejer tungere end en stilistisk dæmpning, og størrelsesforskellen på 11 mod 14 sp Bold leverer underordningen alene.
- **Konsekvens:** Specens hensigt er opfyldt; dens bogstav er ikke.
- **EJERENS SVAR 2026-08-13: afvigelsen accepteres.** Størrelsen alene bærer underordningen — 11 sp mod labelens 14 sp Bold — og kontrasten holdes på 5,49:1 lyst / 8,10:1 mørkt. Acceptkriteriet A7 skal omformuleres til kun at kræve størrelse, så næste runde ikke måler mod et krav der ikke kan opfyldes.
- **Fravalgte alternativer:** (a) Finde en konkret dæmpet farve — ikke alpha — der klarer 4,5:1 i begge temaer. (b) Erstatte "no data"-teksten med et ikon eller en afvigende chip-stil, hvilket ville kræve et omskrevet ID.
- **Status:** `[ACCEPTERET af ejeren]`

## [2026-08-21] - Ejerbeslutning for skærm: `ai-studio` (#GOLD-03, ordlyd)

- **Konflikt/Tvetydighed:** knappens ordlyd ændres, og det er hvad appen **siger** til brugeren.
- **Autonom Beslutning:** `"Paste from clipboard"` → **`"Paste"`**.
- **Fravalgte alternativer:** kun `Ellipsis` (havde givet `"Paste fr…"` — ærligt, men stadig
  ulæseligt); en betinget label der skifter mellem lang og kort; at flytte vægten fra ANALYZE,
  hvilket målt ikke ville have været nok og blot havde klemt den anden knap.
- **Begrundelse:** clipboard-ikonet står på knappen, og feltet lige over hedder "Paste AI
  Response". Den lange form var kun læsbar i den ene af to tilstande.
- **Konsekvens:** tom tilstand mister tre ord den havde plads til. Vil ejeren have den lange form
  tilbage i netop den tilstand, er det en betinget label — ét udtryk, og prisen er en ordlyd der
  skifter mens skærmen er åben.
- **Status:** `[LUKKET 2026-08-27 — godkendt af ejer: knappens ordlyd forbliver "Paste"]`
