# Delrapport D + E — Exercises · Progress, AI Coach, Settings og Backup

Startcommit: `b6c8c9c8` (gren `redesign`). Kun læsning; ingen Gradle, ingen commits.
Stier i kode-evidens er relative til `app/src/main/java/com/example/mymenuapp/`; goldens ligger i `app/src/test/screenshots/`.
Goldens er renderet ved `w393dp-h873dp-440dpi` = **2,75 px/dp** (`screenshots/ProgressScreenScreenshotTest.kt:59`); large-font ved `w360dp`, fontScale 1,3.

Skills: `ui-measure` (læst fra `.agents/skills/ui-measure/SKILL.md`, `uimeasure.py` kørt) · fravalgt: `ux-review` (skriver handoff/review-evidence — forbudt her), `verificer-paastand` (ingen ekstern rapport at efterprøve), `run-ironlog` (ingen telefon i opgaven).

---

## 1. Områdeafsnit

### D. Exercises — bibliotek, filtrering, opret/redigér

**Første brug (flow 5).** Biblioteket er aldrig tomt ved første start: `DataSeeder.seedDatabaseIfEmpty()` lægger 120 øvelser og 7 programmer ind (`data/seed/DataSeeder.kt:17-30`, `ExerciseSeedData.allTemplates`, talt med awk: 120). `exercise-library-empty` er derfor en tilstand, man kun når ved at slette alt — god at have, men ikke den nye brugers skærm. Den nye bruger ser en grupperet liste med søgning og chips; første handling er tydelig (FAB "Create exercise").

**Søgning og filtrering (flow 3).** Søgefelt + vandret chip-række (muskel-dropdown, Favorites, 7 udstyrstyper) med fade i begge kanter (`exercise-library-chip-fade-*`) fungerer og er kompakt. Tom-resultat navngiver filteret ("Filtered by Chest") — godt. Men samme flade tilbyder to "opret"-knapper med forskellig tekst (UX-D03). Fejltilstanden siger "Try again" i både undertekst og knap, mens Progress siger "Retry" (DS-E04).

**Gruppering og brands.** Samme navn + udstyr samles til én række med "N brands" og et brand-ark (`brand-picker-*`). Logikken er god (to brands af samme maskine er reelt to øvelser), men rækkens undertekst har omvendt rækkefølge i forhold til enkeltrækker, og overskriftens tæller blander rækker og øvelser (UI-D02). I browse-tilstand lover arket "tap a brand to open the exercise", men åbner editoren (UX-D04). Biblioteket regner e1RM for hver øvelse, men viser det kun inde i brand-arket — en enkeltøvelse viser det aldrig, og fra Exercises-fanen kan man ikke se historik for en øvelse overhovedet (UX-D01).

**Opret/redigér.** Formularen er ærlig (Save er grå med "Name and primary muscle are required."), dublet-tjek og historik-dialog ved navne-/udstyrsskift findes. To svagheder: historik-dialogen lægger en handling ("Save as new") på den knap, der ligner Annullér (UX-D02), og sletning fra editoren har ingen fortryd, mens sletning fra listen har (DS-D01). Valgte chips med flueben vokser og ombryder rækken (UI-D03). Ved stor skrift sidder titlen 3,6 dp fra kortkanten, fordi rækkekomponenten ingen lodret polstring har (UI-D01).

**Valgtilstand (batch add).** Valgte rækker skilles kun fra uvalgte af flueben; fyldet er 1,12:1 (lys) / 1,33:1 (mørk) mod kortet, og uvalgte rækker har intet afkrydsningsfelt (A11Y-D01).

### E. Progress, AI Coach, Settings og Backup

**Giver Progress beslutninger? (flow 4).** Delvist. Key lifts (e1RM + sparkline + ændring), "Best this period" og tre KPI-fliser er rolige og læsbare; PR-burst og grøn/neutral delta følger DESIGN.md:289. Men én key lift-række blander tre forskellige definitioner: tallet er *sidste* pas' e1RM, ændringen er sidste minus første pas, og "top set" er det sæt med *færrest* reps — ikke det tungeste eller bedste (LOGIC-E01). Samme løft kan stå grønt "+4.0 kg" i Progress og "→ PLATEAU" i AI-rapporten (LOGIC-E02). ×BW-tilstanden regner anderledes i rækken end i detaljearket (LOGIC-E03) og beder om kropsvægt, også når kropsvægt findes, og det der mangler er sæt (LOGIC-E04). Kropsvægtsøvelser og sæt over 12 reps findes ikke i Progress, og tomteksten siger "No sets logged in period" (LOGIC-E05). Kontakten kg/×BW er 26,5 dp høj og uden rolle (A11Y-E01). Detaljearket nås kun fra Progress (UX-D01).

**AI Coach (flow 4).** Eksport er gennemarbejdet: periode, trend-øvelser, granularitet, metrikker, fuld prompt-visning, privacy-gate én gang (`AiExportViewModel.kt:170-180, 525-535`, persisteret via `setHasSeenAiDisclaimer`). Flowet koster dog ~8 trin på tværs af to apps (Copy → ChatGPT → svar → kopier → tilbage → Import-fanen → Paste → Analyze → Apply). Privacy-teksten lover "set notes", som ikke findes, og nævner noter uanset om Notes er slået fra (UX-E03). Prompten henviser til en "weekly heatmap", appen ikke har, og hard-set-definitionen beskrives forskelligt i Progress og AI-skærmen (LOGIC-E06). Import-fanen viser rå JSON til brugeren (UX-E04). Footeren er 188 dp fast og formes som segmenteret kontrol for to uafhængige handlinger (DS-E03). Import-diff'en (`ai-coach-studio-import-diff-*`) med før→efter og fortryd er appens bedste sikring mod en AI-fejl.

**Settings og Backup.** Settings er kort og korrekt (Theme, rest timer, Backup, AI Coach). "Duck music" er jargon; backup-rækken siger det samme to gange (UX-E06). Ved stor skrift rører teksten kortkanten (UI-D01, samme rodårsag). Backup/Restore er tydelig om risiko, viser fil + eksportdato før gendannelse og har "Pre-restore copies" med "Use this copy" — stærkt. Restore-kortet gentager advarslen tre gange (undertitel, amber advarsel, brødtekst) (UX-E06).

**Første brug, alle fire faner (flow 5).**
- *Today:* Ingen af de 7 seedede programmer er aktive (`ProgramDomain.kt:16` `isActive = false`; `DataSeeder.kt:27` aktiverer ikke). `hasProgram` bliver falsk (`WorkoutCalendarScreen.kt:265`), og skærmen siger "No workout yet — Create a program to plan your days" med knappen "Create a program" (`WorkoutCalendarComponents.kt:97-104`), selv om 7 færdige programmer venter. Knappen fører til programlisten (`nav/TrainingProgramNavHost.kt:82-85`), hvor første "Activate" sker uden dialog (`TrainingProgramListViewModel.kt:100-103`). Ingen blindgyde, men forkert ord (UX-E01).
- *Program:* 7 seedede programmer, ingen aktiv; "Activate" er første handling. (Område C; kun kaldsvejen er tjekket.)
- *Exercises:* 120 seedede øvelser; fungerer.
- *Progress:* "No progress yet" + "Log a workout" (→ Today) er god. Men "Ask the coach about the last 12 weeks" og "Log bodyweight" står også fremme, og coach-knappen fører til en eksport, hvor Copy er grå med "No sessions in this period" (UX-E02).

### §4.3 — defineres PR, e1RM, volumen og træningsstatus ens?

| Begreb | Today (sæt-PR) | Progress | Exercises | AI-rapport | Dom |
|---|---|---|---|---|---|
| e1RM-formel | `OneRMCalculator.estimate1RM` (`WorkoutSetUpdates.kt:78-80`) | samme (`AnalyticsViewModel.kt:337,347,368`) | samme (`ExerciseLibraryViewmodel.kt:186-191`) | samme (`AiReportEngine.kt:369,799`) | **Ens.** RPE-justeret Brzycki; manglende RPE = RPE 8 (`OneRMCalculator.kt:17-18`, `HardSetConstants.kt:11`). AI siger "assumes RPE 8" (`AiReportEngine.kt:373`); Progress siger det ikke (LOGIC-E07). |
| e1RM-aggregat | session-max mod historisk max | **sidste** pas' dag-max (`AnalyticsViewModel.kt:72-76`) | **all-time** max (`ExerciseLibraryViewmodel.kt:186-191`) | gennemsnit af første vs sidste halvdel (`AiReportEngine.kt:625-633`) | **Uens** — tre tal kaldet "e1RM" (LOGIC-E01/E02). |
| PR | e1RM slår historisk bedste (`PrCalculator.isNewPr`) | burst: periodens bedste e1RM slår alt før vinduet (`AnalyticsViewModel.kt:381-383`, `PrCalculator.kt:156-174`) | — | ingen PR-begreb | **Ens** (e1RM-baseret, 1–12 reps). Undtagelse: key lift "top set" er laveste rep-tal (`ActualRepPrCalculator.kt:19-20`) — LOGIC-E01. |
| Volumen / hard set | — | hele kroppen, hard working sets, uden RPE tæller som hard (`AnalyticsViewModel.kt:252-268`, `AnalyticsRepository.kt:398-421`) | — | primær pr. muskel; sekundær +0,5 separat (`AiExportDataLoader.kt:165-185`) | **Ens regel** (`HardSetConstants.isHardWorkingSet`), Volume Cockpit tæller også kun primær (`grep -rn secondary domain/volume/*.kt` = 0 træf). **Uens tekst**: "RPE ≥ 7 or unrated" vs "RPE ≥ 7 (fixed threshold)" (LOGIC-E06). |
| Træningsstatus | — | grøn hvis sidste > første (`ProgressScreenComponents.kt:388-389`) | — | PROG/PLATEAU/REGRESS med støjbånd (`AiReportEngine.kt:661-666`) | **Uens** (LOGIC-E02). |

---

## 2. Fundregister

### LOGIC-E01 · P1 · Key lift-rækken viser tre forskellige sæt under én overskrift
- **Goldens:** `progress-screen-light/-dark.png`, `progress-key-lift-pr-*`, `progress-keylifts-large-font-*`
- **Kode:** `ui/screens/analytics/ProgressScreen.kt:566-568` ("top set …") ← `AnalyticsViewModel.kt:318-319` (`ActualRepPrCalculator.calculateAll(periodSets)`) ← `domain/ActualRepPrCalculator.kt:19-24` (færrest reps vinder, derefter tungest). Tallet: `AnalyticsViewModel.kt:359-371` + `:72-76` (`latest = series.last()`, `delta = last − first`). PR-mærke: `AnalyticsViewModel.kt:330-350, 381-383` (periodens bedste e1RM mod alt før). Kaldsvej: Progress-fanen → `ProgressContent` → `KeyLiftsCard` → `KeyLiftRowItem`.
- **Sikkerhed:** Påvist (kode). Eksemplet nedenfor er udledt af koden.
- **Observation/problem:** "top set" er sættet med færrest reps i perioden. En løfter, der har lavet 140×5 hele blokken og én gang en teknik-single på 100×1 (≥ 40 % af dagens max, så ikke opvarmning efter `HardSetConstants.isWarmup`), får "top set 100 kg × 1" ud for et e1RM på ~168 kg. Tallet (125 kg i golden) er sidste pas, ikke periodens bedste; PR-mærket kan derfor stå på en række, hvis tal og delta er faldet efter PR-dagen.
- **Konsekvens:** Rækken modsiger sig selv; løfteren kan ikke se, hvilket sæt e1RM'et kommer fra, og "Best this period" længere nede viser et andet sæt for samme løft (`PrCalculator.kt:174`, bedste e1RM).
- **Løsning:** Lad "top set" være det sæt, der gav periodens bedste e1RM (genbrug `PrCalculator.periodBests(...).top`), og vis `latest` som "last 133 kg" eller vis periodens bedste. Ét sæt pr. række, ét begreb.
- **Omfang:** S

### LOGIC-E02 · P2 · Progress og AI-rapporten giver samme løft modsat træningsstatus
- **Goldens:** `progress-screen-*` (+4.0 kg grøn), `full-prompt-*`
- **Kode:** `AnalyticsViewModel.kt:72-76` (delta = sidste − første pas) + `ProgressScreenComponents.kt:388-389` (grøn når > 0) mod `domain/ai/AiReportEngine.kt:625-673` (gennemsnit af første vs sidste halvdel, støjbånd `noiseBandPercent`, "→ PLATEAU", min. 4 pas).
- **Sikkerhed:** Påvist (kode).
- **Observation/problem:** Én god sidste dag giver grøn "+4.0 kg" i Progress, mens AI-rapporten for samme vindue kalder løftet PLATEAU eller REGRESS. Sparklinen skaleres pr. løft til min–max (`ProgressScreenComponents.kt:398-404`), så +1 kg og +30 kg ser ens ud.
- **Konsekvens:** Coachen og appen er uenige om fremgang, og brugeren ved ikke, hvem der har ret.
- **Løsning:** Brug AI-motorens halvdel-mod-halvdel + støjbånd i Progress (flyt beregningen til `domain/`), og vis "≈ flat" inden for båndet i stedet for grøn. Alternativt vis i Progress samme pil-ord som prompten.
- **Omfang:** M

### LOGIC-E03 · P2 · ×BW i detaljearket deler alle punkter med dagens kropsvægt
- **Goldens:** `progress-screen-relative-*`; detaljearket har ingen ×BW-golden (Test)
- **Kode:** `ui/screens/analytics/ExerciseDetailSheet.kt:88` (`series.map { it / bwFloat }`, `bwFloat` = seneste vejning) mod rækkens `AnalyticsViewModel.kt:372-374` (`PrCalculator.resolveBodyweightOn(date, …)` pr. dato).
- **Sikkerhed:** Påvist (kode).
- **Problem:** Tab rækken "Back Squat 1.90×BW +0.08×" → arket viser en anden ×BW-delta for samme periode, fordi vægttab/-øgning er fjernet. **Konsekvens:** to tal for samme ting, én tap fra hinanden.
- **Løsning:** Send rækkens `relativeTrend.series` med til arket i stedet for at dividere igen.
- **Omfang:** S

### LOGIC-E04 · P2 · "Log bodyweight to see" vises, når det er sæt der mangler
- **Goldens:** `progress-screen-relative-light/-dark.png` (Overhead Press: "No top set in period" + "Log bodyweight to see", mens Bodyweight-flisen viser 82.4)
- **Kode:** `ProgressScreen.kt:574-629` — `relTrend.series.isEmpty()` → altid "Log bodyweight to see"; tom serie skyldes her manglende sæt (`AnalyticsViewModel.kt:372`).
- **Sikkerhed:** Påvist (golden + kode).
- **Løsning:** Skeln: ingen sæt → "—" som i kg-tilstand; ingen vejning tæt nok på → "Log bodyweight". **Omfang:** S

### LOGIC-E05 · P2 · Kropsvægtsøvelser og sæt over 12 reps findes ikke i Progress; tomteksten lyver
- **Goldens:** `progress-key-lift-pr-*` ("No sets logged in period" — her Testdata, se §5), `progress-screen-*`
- **Kode:** `domain/OneRMCalculator.kt:12-13` (`weight > 0 && reps in 1..12`) anvendt i `PrCalculator.kt:65,164`, `AnalyticsViewModel.kt:321-323`, `ActualRepPrCalculator.kt:8-12`; tomtekst `ProgressScreenComponents.kt:88`.
- **Sikkerhed:** Påvist (kode).
- **Problem:** Pull-ups/dips på 0 kg og alt over 12 reps filtreres væk. En bruger med 3 pas af pull-ups og 15-rep-sæt ser "No sets logged in period" under "Sessions 3". **Løsning:** Tekst: "No sets in 1–12 reps with load this period"; på sigt rep-PR (bedste reps) for 0 kg-øvelser. **Omfang:** S (tekst) / M (rep-PR)

### LOGIC-E06 · P2 · AI-prompten henviser til en heatmap, der ikke findes, og beskriver hard set anderledes end Progress
- **Goldens:** `full-prompt-*` ("the same count the app's weekly heatmap shows"), `progress-screen-*` ("RPE ≥ 7 or unrated")
- **Kode:** `domain/ai/AiReportEngine.kt:202`; søgning `grep -rni heatmap ui nav` → kun en kommentar i `AiExportDataLoader.kt:179`, ingen UI. Hard set-tekst: `AiExportSections.kt:261` ("Hard set = RPE ≥ 7 (fixed threshold)") mod `ProgressScreenComponents.kt:208` ("RPE ≥ 7 or unrated"); reglen er samme (`HardSetConstants.kt:15-18`, uratede = 8).
- **Sikkerhed:** Påvist.
- **Konsekvens:** AI'en kan bede brugeren "tjekke heatmap'en"; brugeren tror, AI-eksporten udelader uratede sæt.
- **Løsning:** Prompt: "the same count Volume Cockpit shows"; AI-skærm: "Hard set = RPE ≥ 7, or no RPE logged". **Omfang:** S

### LOGIC-E07 · P3 · Progress skjuler, at e1RM uden RPE antager RPE 8
- **Goldens:** `progress-screen-*`, `progress-exercise-detail-*`
- **Kode:** `OneRMCalculator.kt:17-18`; AI siger det (`AiReportEngine.kt:370-374`), Progress og biblioteket ikke.
- **Sikkerhed:** Påvist; tal `[SKØN]` regnet ud fra formlen: 100 kg × 5 uden RPE → effektive reps 7 → 100/(1,0278−0,1946) = 120,0 kg, mod klassisk Brzycki 112,5 kg (+6,7 %).
- **Løsning:** Caption "e1RM · no RPE = RPE 8" eller en "est."-markering, når serien indeholder uratede pas. **Omfang:** S

### UX-D01 · P2 · Exercises-fanen kan ikke vise en øvelses historik eller e1RM
- **Goldens:** `exercise-library-*`, `brand-picker-*`, `progress-exercise-detail-*`
- **Kode:** Tryk på række → editor: `nav/TrainingProgramNavHost.kt:210-215` (`onExerciseClick` → `openExerciseEditor`). `ExerciseDetailSheet` kaldes kun fra `ProgressScreen.kt:106,334` (grep `ExerciseDetailSheet(\|openExerciseDetail` → kun disse). e1RM beregnes for alle (`ExerciseLibraryViewmodel.kt:186-191`), men vises kun i brand-arket (`BrandPickerBottomSheet.kt:234-235`; grep `e1RmByExerciseId` i `ui/` → kun `ExerciseLibraryScreen.kt:550`).
- **Sikkerhed:** Påvist.
- **Problem:** "Hvad løftede jeg sidst på Lat Pulldown?" kræver Progress → Edit key lifts → pin → tilbage → tap. En enkeltøvelse viser aldrig e1RM; samme øvelse med 2 brands gør.
- **Løsning:** Tryk på række åbner `ExerciseDetailSheet` (Last session · e1RM · Next planned) med "Edit exercise" i arket; flyt editoren til ⋮-menuen, hvor den allerede findes. Drop e1RM i brand-arket eller vis det også på enkeltrækker. **Omfang:** M

### UX-D02 · P2 · Historik-dialogen lægger "Save as new" på Annullér-knappens plads
- **Goldens:** ingen (Test: dialogen `showBrandChangeDialog` og dublet-dialogen har ingen golden)
- **Kode:** `ui/screens/training/exercises/library/EditExerciseScreen.kt:193-210` — `onDismiss = { saveExercise(asNew = true) }`, `dismissLabel = "Save as new"`, kun tryk udenfor annullerer (`onDismissRequest`). Kaldsvej: Edit exercise → ændr navn/udstyr/brand på øvelse med historik → Save → `EditExerciseViewModel.kt:292-296`.
- **Sikkerhed:** Påvist (kode).
- **Konsekvens:** Den outlinede venstreknap læses som "fortryd"; tryk opretter en ny øvelse og splitter historikken i to.
- **Løsning:** Tre knapper eller dialog + radio: "Update existing" (primær), "Save as new" (tekst), "Cancel" (outlinet). **Omfang:** S

### UX-D03 · P3 · To opret-knapper med hver sin tekst på "No matching exercises"
- **Goldens:** `exercise-library-no-match-*` ("Create custom exercise" + FAB "Create exercise")
- **Kode:** `ExerciseLibraryScreen.kt:448-453` + FAB `:358-378` (skjules kun ved `showsEmptyCreateCta`, `:192-198`).
- **Løsning:** Skjul FAB'en også ved `hasFilters && groupedExercises.isEmpty()`, eller fjern sekundærknappen og behold FAB'en. **Omfang:** S

### UX-D04 · P3 · Brand-arket lover "open the exercise", men åbner editoren
- **Goldens:** `brand-picker-*` (selection-varianten; browse-teksten har ingen golden)
- **Kode:** `BrandPickerBottomSheet.kt:109-113` ("tap a brand to open the exercise") → `ExerciseLibraryScreen.kt:559-562` → `onExerciseClick` → editor (`TrainingProgramNavHost.kt:210-213`).
- **Løsning:** "tap a brand to edit it", eller (med UX-D01) åbn detaljearket. **Omfang:** S

### UX-E01 · P2 · Første start: Today beder om at oprette et program, selv om 7 ligger klar
- **Goldens:** `workout-calendar-no-program-*` (område B; ikke åbnet af mig — kodefund)
- **Kode:** `data/seed/DataSeeder.kt:24-28` (seeder, aktiverer ikke) · `data/models/ProgramDomain.kt:16` (`isActive = false`) · `WorkoutCalendarScreen.kt:265` · `WorkoutCalendarComponents.kt:97-104` ("Create a program to plan your days, or log a workout by hand." / "Create a program") · `nav/TrainingProgramNavHost.kt:82-85`.
- **Sikkerhed:** Påvist (kode).
- **Løsning:** Når der findes programmer men intet aktivt: titel "Pick a program", knap "Choose a program" (samme navigation). Alternativt aktivér ét seedet program ved første start. **Omfang:** S

### UX-E02 · P2 · "Ask the coach" i Progress' tomtilstand fører til en grå eksport
- **Goldens:** `progress-screen-empty-*`, `ai-coach-studio-privacy-gate-*` (footer: "No sessions in this period", Copy prompt grå)
- **Kode:** `ProgressScreen.kt:224-232` (CoachCta også uden data) → `AiExportScreen.kt:316-317, 657-659`.
- **Sikkerhed:** Påvist.
- **Problem:** Tre knapper på en tom skærm; den midterste er en blindgyde. Periodechips er også aktive uden data. **Løsning:** Skjul CoachCta når `!hasHistory`; behold "Log a workout" og "Log bodyweight". **Omfang:** S

### UX-E03 · P2 · Privacy-dialogen beskriver data, der ikke sendes
- **Goldens:** `ai-coach-studio-privacy-gate-*`
- **Kode:** `AiExportScreen.kt:230-244` (fast tekst "including exercise notes and set notes") mod `AiReportEngine.kt:398-400` (kun øvelsesnoter, og kun hvis `MetricType.Notes` er valgt; "Set-level notes have no screen").
- **Sikkerhed:** Påvist.
- **Konsekvens:** Et samtykke, der ikke matcher indholdet. Godkendelsen dækker også CSV senere (én `hasAcceptedPrivacy`), uden at CSV-teksten vises.
- **Løsning:** Byg teksten af `config.includedMetrics` ("…workouts, sets, RPE and exercise notes…"), fjern "set notes"; vis CSV-teksten første gang CSV vælges. **Omfang:** S

### UX-E04 · P3 · Import-fanen viser udviklerformat til brugeren
- **Goldens:** `ai-coach-studio-import-empty-*`
- **Kode:** `AiExportSections.kt:418-435, 562-563` (rå JSON-eksempel og "ironlog-patch JSON block with an actions list").
- **Løsning:** "Paste the whole reply from the AI. IronLog finds the changes." — flyt JSON-eksemplet bag "Show format". **Omfang:** S

### UX-E06 · P3 · Settings/Backup: jargon og gentagelser
- **Goldens:** `settings-*`, `backup-*`
- **Kode:** `SettingsScreen.kt:185` ("Duck music when rest ends"), `:222-225` ("2 days ago · OK\n23 Oct 2026"); `ui/screens/backup/BackupScreen.kt:305-315` (Restore: undertitel + amber advarsel + brødtekst siger det samme).
- **Løsning:** "Lower music when rest ends"; "Backed up 2 days ago"; Restore: én linje "Replaces all data on this phone. A copy is saved first." **Omfang:** S

### UI-D01 · P2 · Rækkekomponenterne har ingen lodret polstring — stor skrift rører kortkanten
- **Goldens:** `exercise-library-large-font-*`, `settings-large-font-*`
- **Kode:** `ui/components/IronLogRows.kt:128-145` (`heightIn(min)` + kun `padding(start, end)`), `ui/components/IronLogSettingRow.kt:39-50` (samme).
- **Sikkerhed:** Påvist (måling, §3): titel-glyf 13,5 dp under kortkant ved fontScale 1,0, **3,6 dp** ved 1,3 (bibliotek); Settings large-font 4,7–7,6 dp fra kant til første glyf.
- **Konsekvens:** Ombrudt tekst klistrer til kanten i alle lister, der bruger komponenterne (også område B/C).
- **Løsning:** `padding(vertical = 8.dp)` i begge rækker, behold `minHeight`. **Omfang:** S (tværgående golden-ændring)

### UI-D02 · P3 · Uens rækkefølge og tælleenheder i biblioteket
- **Goldens:** `exercise-library-*` ("Barbell · Eleiko" vs "2 brands · Machine"; "Back 2 / 3 exercises · 2 brands")
- **Kode:** `ExerciseLibraryList.kt:164-169` (udstyr · brand) mod `:409-411` (brands · udstyr); `:299-309` (badge = rækker, "/N" = rækker, "brands" = varianter).
- **Note:** "2 / 3" i golden er Testdata (`ExerciseLibraryScreenshotTest.kt:95-97` sætter `BACK to 3`; VM'en ville give 2, `ExerciseLibraryViewmodel.kt:377-385`).
- **Løsning:** Altid "Machine · 2 brands"; overskrift "3" uden "/N" når intet filter er aktivt. **Omfang:** S

### UI-D03 · P3 · Valg af chip ombryder rækken; vigtig forklaring står kun som placeholder
- **Goldens:** `create-exercise-*` (Machine på række 1) vs `edit-exercise-*` (valgt "✓ Machine" skubbet til række 2); `edit-exercise-*` ("0 kg (enter sled or base weight for plate math)" ombrudt i 2 linjer)
- **Kode:** `ui/components/ChipColors.kt:72-83` (flueben tilføjes ved valg) · `EditExerciseScreen.kt:383-397, 416-427`.
- **Løsning:** Reservér flueben-pladsen (eller brug fyld uden flueben for enkeltvalg, jf. DS-E02); flyt forklaringen til supportingText under feltet. **Omfang:** S

### UI-E02 · P3 · Talformatet skifter mellem nabotal
- **Goldens:** `progress-screen-*` ("125 kg" / "+4.0 kg" / "±0 kg"), `progress-screen-relative-*` ("1.52×BW" / "+0.04×" / "+0.00×")
- **Kode:** `ProgressScreenComponents.kt:392-396`, `ProgressScreen.kt:603-615`.
- **Løsning:** Heltal for både e1RM og delta ("+4 kg"); "±0.00×BW" ved nul og "×BW" også på deltaen. **Omfang:** S

### UI-E03 · P3 · Indholdet hopper ved genindlæsning; skelettet har andre former end chips
- **Goldens:** `progress-screen-refresh-*` (rækken "Refreshing" skubber alt 64 px = 23 dp ned), `progress-screen-loading-*` (chip-pladsholdere er afrundede rektangler, chips er pills)
- **Kode:** `ProgressScreen.kt:266-286`.
- **Løsning:** Vis en 2 dp `LinearProgressIndicator` under topbaren (som AI-skærmen, `AiExportScreen.kt:299-305`) i stedet for en række. **Omfang:** S

### DS-D01 · P2 · Sletning af øvelse: liste = dialog + fortryd, editor = dialog uden fortryd
- **Goldens:** `edit-exercise-delete-dialog-*`
- **Kode:** Liste: `ExerciseLibraryViewmodel.kt:268-285` + Undo-snackbar `ExerciseLibraryScreen.kt:214-222`. Editor: `EditExerciseViewModel.kt:222-239` → `EditExerciseScreen.kt:141-146` (`onBack()` straks) → `TrainingProgramNavHost.kt:231-245` (intet `deleted`-signal til forrige skærm; grep `deleted_exercise` → 0).
- **Note:** DESIGN.md:283 vil have "fortryd frem for bekræft".
- **Løsning:** Editor sender id'et tilbage via `savedStateHandle`, og biblioteket viser samme "Deleted 'X' · Undo". Overvej at droppe dialogen for øvelser uden programbrug (sletning er blød). **Omfang:** S

### DS-E02 · P2 · Valgmønstre følger ikke DESIGN.md §8 og findes i fire varianter
- **Goldens:** `create-exercise-*`, `edit-exercise-*`, `exercise-library-batch-selection-*`, `brand-picker-*`, `progress-keylift-picker-*`, `settings-*`, `ai-coach-studio-export-*`, `progress-screen-*`
- **Kode:** `ui/components/ChipColors.kt:69-109` (alle chips pill + flueben, både enkeltvalg som udstyr/vægttrin og flervalg som muskler) mod DESIGN.md:290 ("enkeltvalg = pill, flervalg = 12dp med flueben"). Rækkevalg: fyld + flueben uden kant (`ExerciseLibraryList.kt:358-392`), kant + fyld + flueben (brand-ark, key lift-picker via `IronLogSelectableRow`). Segmenter: Settings (`SettingsScreen.kt:378-386`) og AI (`AiExportScreen.kt:643-648`) har hver sin kopi af `segmentShape`; Progress' kg/×BW er en tredje (`ProgressScreen.kt:447-494`); periodechips en fjerde.
- **Løsning:** Én `IronLogSegmentedControl` i `ui/components/` til Theme, AI-faner og kg/×BW; muskel-chips 12 dp + flueben, udstyr/vægttrin pill uden flueben; én valgt-række-stil. **Omfang:** M

### DS-E03 · P3 · AI-footeren: 188 dp fast, og to uafhængige handlinger formet som segmenter
- **Goldens:** `ai-coach-studio-export-*`, `ai-coach-studio-export-large-font-*`
- **Kode:** `AiExportScreen.kt:519-617` (8 + 48 + 8 + 56 + 8 + 48 + 12 dp); "CSV" og "Open in…" bruger `segmentShape` (`:579-593`).
- **Sikkerhed:** Påvist (måling: footerkant y = 1883 px → 517 px = 188 dp = 21,5 % af 873 dp, før navigationsbar).
- **Løsning:** Flyt "View full prompt" ind i listen og "CSV" i en ⋮-menu; footer = én knap "Copy prompt" + "Open in…" som split-knap (~72 dp). **Omfang:** S

### DS-E04 · P3 · Uens ordvalg, store bogstaver, datoformater, tilbage-ikoner og ikonfamilier
- **Goldens:** `exercise-library-load-failed-*` ("Try again") vs `progress-screen-load-failed-*` ("Retry"); `ai-coach-studio-*` ("Prompt Export", "Import AI Coaching", "Paste AI Response", "Recommended Adjustments", "Apply Selected") vs sætningsstil andre steder; datoer "Dec 8, 2025" (`AiExportSections.kt:293-294`), "Mon, Sep 28, 2026" (`custom-date-range`), "Fri 16 Oct 2026" (`ExerciseDetailSheet.kt` `DETAIL_DATE_FORMAT`), "16 Oct" (`PROGRESS_DATE_FORMAT`); `settings-*` "‹" chevron vs `backup-*`/`ai-coach-studio-*` "←" pil; Material `Icons.Default.Edit/CalendarMonth` (`CustomDateRangeSheet.kt:292,312`) ved siden af Lucide.
- **Løsning:** Én fejlknap "Try again"; sætningsstil overalt; ét datoformat "16 Oct 2026" (med år kun når det er et andet år); ét tilbage-ikon; Lucide i hele området. **Omfang:** S

### A11Y-E01 · P2 · kg/×BW-kontakten er 26,5 dp høj og uden rolle eller valgt-tilstand
- **Goldens:** `progress-screen-*`, `progress-screen-relative-*`
- **Kode:** `ProgressScreen.kt:459-492` — to `Box(...clickable{})` med `padding(8.dp, 4.dp)`, ingen `Role`, ingen `selected`/`stateDescription`. Også "Log bodyweight to see" (`:617-628`, `labelSmall` + 4 dp padding).
- **Sikkerhed:** Påvist (måling: spor 73 × 221 px = 26,5 × 80,4 dp → hver halvdel ≈ 40 × 26,5 dp). TalkBack-oplevelsen `[UMÅLT]`.
- **Løsning:** Brug den fælles segmenterede kontrol (DS-E02) med `Role.RadioButton`/`selectable`, min. 48 dp touch-target via `minimumInteractiveComponentSize()`. **Omfang:** S

### A11Y-D01 · P3 · Valgtilstand i batch-add bæres alene af fluebenet
- **Goldens:** `exercise-library-batch-selection-*`
- **Kode:** `ExerciseLibraryList.kt:358-392` (`secondaryContainer`-fyld, flueben kun når valgt, intet tomt felt når uvalgt).
- **Sikkerhed:** Påvist (måling): valgt fyld mod kort 1,12:1 (lys), 1,33:1 (mørk).
- **Løsning:** Vis en tom cirkel/afkrydsning på uvalgte rækker, så rækken ses som valgbar før første tryk; behold fyldet som ekstra signal. **Omfang:** S

---

## 3. Målinger

| Golden | Region (px, 1080-bred medmindre andet) | Kommando | Resultat |
|---|---|---|---|
| `exercise-library-batch-selection-light` | valgt række (960,700) vs uvalgt kort (960,1212) | `uimeasure.py probe` + `contrast "#D3DEEE" "#E6E9EE"` | 1,12:1 |
| `exercise-library-batch-selection-dark` | samme punkter | `probe` + `contrast "#2E3542" "#1C2026"` | 1,33:1 |
| `progress-screen-light` | kg/×BW-spor, box 540:780:430:560 | `fill --color "#DDE1E7" --tolerance 6 --px-per-dp 2.75` | 73 × 221 px = 26,5 × 80,4 dp |
| `progress-screen-light` | "×BW" (onSurfaceVariant) på spor | `contrast "#555D6B" "#DEE3EA"` | 5,15:1 |
| `progress-screen-dark` | samme | `probe (756,488)` → `#262B33`; `contrast "#A3AAB5" "#262B33"` | 6,08:1 |
| `backup-light` | amber advarsel, y 1095–1125 | PIL farvetælling → `#8A5A00`; `contrast "#8A5A00" "#E6E9EE"` | 4,87:1 |
| `backup-dark` | samme | → `#F5B83D`; `contrast "#F5B83D" "#1C2026"` | 9,19:1 |
| `ai-coach-studio-export-light` | footerkant, kolonne x=20 | PIL kolonnescanning | kant y=1883 → 517 px = 188 dp (21,5 % af 873 dp); matcher kodesum 8+48+8+56+8+48+12 |
| `exercise-library-light` / `-large-font-light` (990-bred) | kortkant → første titel-glyf, x 140–740 | PIL scanning (ink < 120 grå) | 37 px = 13,5 dp (1,0) / 10 px = 3,6 dp (1,3) |
| `settings-large-font-light` (990-bred) | x=300: kort-inderkant → første glyf | PIL kolonnescanning | Default rest 19 px = 6,9 dp · Backup 13 px = 4,7 dp · AI Coach 21 px = 7,6 dp; bund AI Coach 15 px = 5,5 dp. Normal: 31 px = 11,3 dp |
| `progress-screen-refresh-light` | "Refreshing"-rækkens forskydning | aflæst Key lifts-kortets top: 303→367 (visning ×1,2) | 77 px ≈ 28 dp `[SKØN]` (aflæst, ikke scannet) |

---

## 4. Input til samleren

**3 største styrker**
1. Backup/Restore: fil + eksportdato i bekræftelsen, automatisk "pre-restore copy" med "Use this copy" — datatab er svært at lave.
2. AI-import med før→efter pr. ændring, valg pr. linje og fortryd (`ai-coach-studio-import-diff-*`) — appen lader aldrig AI'en skrive direkte i programmet.
3. Én e1RM-formel og én hard-set-regel genbruges i Today, Progress, Exercises og AI (`OneRMCalculator`, `HardSetConstants`); PR betyder det samme i Today og Progress.

**3 mest kritiske svagheder**
1. Key lift-rækken blander sidste pas, laveste-rep-sæt og vindues-PR (LOGIC-E01) og er uenig med AI-rapporten om status (LOGIC-E02).
2. Exercises-fanen er kun en editor: ingen historik/e1RM pr. øvelse, detaljearket er gemt i Progress (UX-D01).
3. Valg-, segment- og rækkemønstre findes i 3–4 varianter, og rækkerne mangler lodret polstring ved stor skrift (DS-E02, UI-D01).

**Bevar:** brand-gruppering + brand-ark; filtersummary i tomresultat ("Filtered by Chest"); privacy-gate én gang; import-diff med fortryd; pre-restore-kopier; PR-burst kun for ægte all-time PR; grøn/neutral (aldrig rød) delta.
**Fjern/sammenlæg:** "Create custom exercise"-knappen (UX-D03); CoachCta i tomtilstand (UX-E02); "View full prompt"-rækken og CSV i AI-footeren (DS-E03); de tre gentagne restore-advarsler (UX-E06); de to lokale `segmentShape`-kopier → én komponent; e1RM i brand-arket, hvis detaljearket kommer (UX-D01).

**Score 1–5 set fra D+E**

| # | Dimension | Score | Begrundelse |
|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | 4 | Rolige tonale kort, god luft og PR-burst; svækket af dobbelte knapper og to-linjers captions. |
| 2 | Typografisk hierarki & læsbarhed | 4 | Store tal og klare titler; talformatet skifter mellem nabotal (UI-E02). |
| 3 | Farvesystem (mørk & lys) | 4 | Advarsel og fremgang måler 4,87–9,19:1; valgt-fyld er næsten usynligt (1,12–1,33:1). |
| 4 | Komponent- & DS-konsistens | 2 | Fire valgmønstre, to `segmentShape`-kopier, `KpiTile` lokalt, DESIGN.md §8 ikke fulgt. |
| 5 | Layout, alignment & pladsbudget | 3 | Lister er tætte og flugter; AI-footer 188 dp og stor skrift uden lodret luft. |
| 6 | Navigation & IA | 3 | Exercises → editor og detalje kun i Progress; AI Coach nås fra to steder med forskellige forvalg. |
| 7 | Træningskontekst & "træt hjerne" | 3 | Progress er hurtig at aflæse, men tre definitioner pr. række kræver tolkning. |
| 8 | Forretningslogisk gennemskuelighed | 2 | Samme formel overalt, men aggregater og status er uens (LOGIC-E01/E02/E03). |
| 9 | Tilgængelighed | 3 | Kontraster OK og de fleste mål 48 dp; kg/×BW 26,5 dp uden rolle, rækker uden lodret polstring. |
| 10 | Samlet modenhed | 3 | Robuste fejl-/tomtilstande og datasikkerhed; definitionerne er ikke samlet ét sted. |

---

## 5. Til samleren (uden for område D/E, én linje hver)

- **Område B/A:** `IronLogRows.kt:128-145` uden lodret polstring rammer alle lister, der bruger `IronLogRow` — gælder også Today og Program ved stor skrift (UI-D01).
- **Område C:** første start har 7 seedede programmer, ingen aktiv; programlisten bør selv sige "Activate one to start" (kun kaldsvej tjekket: `TrainingProgramListViewModel.kt:100-103`).
- **Område B:** Today-PR (`WorkoutSetUpdates.kt:78-81`) filtrerer ikke opvarmning, Progress gør (`PrCalculator.kt:72`) — uden synlig konsekvens i praksis, da opvarmning er lettere `[SKØN]`.
- **Test:** ingen golden for historik-dialogen, dublet-dialogen, browse-teksten i brand-arket og ×BW i detaljearket.
- **Testdata:** `progress-key-lift-pr-*` viser "No sets logged in period" ved siden af en PR og 412 hard sets (`recentPrs` tom i fixturen); `exercise-library-*` "2 / 3" (fixture `BACK to 3`); `progress-keylift-picker-*` "Incline DB Press · Dumbbell · Hammer Strength" (editoren rydder brand på dumbbell, `EditExerciseViewModel.kt:177-184`); 125 kg i `progress-screen` vs 133 kg i `progress-exercise-detail` for samme 100×8 @ RPE 8 (formlen giver 133,4).
- **Ikke åbnet** (ikke i "De 133", skærmen dækket af andre tilstande): `ai-coach-studio-picker`, `backup-2x`, `backup-age-line`, `backup-large-font`, `backup-status`; `backup-pre-restore` kun lys.
