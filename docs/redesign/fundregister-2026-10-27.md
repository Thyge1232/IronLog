# Fundregister 2026-10-27 — review3/review4 mod koden

**Mål:** `redesign` @ `f559d10f`. **Status:** A (træning/post-session) færdig; B (program/builder/cockpit) og C (progress/AI/settings) udfyldes fra de kørende subagenter. **Domme:** `byg`, `byg-P2`, `afvis`, `lukket`, `konflikt`, `[UMÅLT]`. `byg-P2` er bekræftet, men mindre og kan ligge i fase 5.

## A. Aktiv træning og post-session

| ID | Dom | Bevis | Handling | Fase |
|---|---|---|---|---|
| B2-02 | byg-P2 | `ExerciseGridCard.kt:261-295` | Vis dæmpet “Sidst 140×5” under Target; data skal ind i kortet | 5 |
| B2-09 | byg | `ExerciseGridCard.kt:477-492` | `Remove sets` til overflow + bekræftelse (#66) | 1 |
| B2-12 | byg | `WorkoutSessionScreen.kt:327-339`, `WorkoutSessionComponents.kt:88-124` | Fire knapper → én CTA + tre tekstlinks som #33 | 2 |
| B2-14 | byg-P2 | `ExerciseGridCard.kt:148-158` | “25 + 15 kg/side” i stedet for “Per side 25 · 15” | 5 |
| B3-01 | byg-P2 | `CustomNumpad.kt:255-266`, `Theme.kt:96,136` | STEP/NEXT modtager `secondaryContainer` ≈1,0:1 mod tastens flade; brug `ControlOutline`/tydeligere rolle | 5 |
| B3-05 | byg | `NumpadFitTest.kt:233-245`, `WorkoutCalendarScreen.kt:536-543` | Auto-scroll aktiv række + 640dp-assert | 2 |
| B3-06 | byg-P2 | `CustomNumpad.kt:130-134,224-249` | Flyt Cancel væk fra backspace/taltastaturet | 5 |
| B3-09 | byg-P2 | `WorkoutSessionScreen.kt:222-228` | Listen skal fade/scrolles fri af pad-kanten | 2 |
| B3-16 | byg-P2 | `IndustrialStepper.kt:127-159` | Hvile får samme dæmpede flade som tryk | 5 |
| B3-19 | byg | `ScaffoldBars.kt:164-191`, `IronLogScaffold.kt:370-389` | Skip neutral, +30 tonal; kun Finish er fyldt primær (#67) | 1 |
| B3-20 | byg | `ScaffoldBars.kt:241-270` | Bølgen læses som “~”; brug entydig brugt/rest-opdeling | 2 |
| B4-02 | byg | `PostSessionFlashScreen.kt:332-431` | Grøn PR-linje; all-time som dæmpet tekst uden pill | 4 |
| B4-10 | byg | `PostSessionFlashScreen.kt:620-634`, `WorkoutSessionViewModel.kt:2521-2524` | “@ 7” + “RPE missing” modsiger hinanden; omformulér til “holdt — RPE manglede på arbejdssættet” | 4 |
| B4-11 | byg-P2 | `PostSessionFlashScreen.kt:121-164` | `footerTopEdge()` + hairline i lyst tema | 0 |
| B5-02 | byg-P2 | `PostWorkoutSurveySheet.kt:69,198-209` | Mærk rækken “Effort (RPE 6–10)” | 5 |
| B5-06 | byg | `PostWorkoutSurveySheet.kt:352-362` | Valgt flise: `primaryContainer` 1,07/1,13 → `SelectedOutline` | 1 |
| B5-07 | byg-P2 | `PostWorkoutSurveySheet.kt:206,312-339` | “Max effort” skubber felter; fast notehøjde eller fjern | 5 |
| B5-09 | byg | `CopyHistoryBottomSheet.kt:172-182` | Udvidet række viser øvelser/varighed/volumen | 2 |
| B5-12 | byg | `CopyHistoryScreenshotTest.kt:74-86` | Golden fanger frame 0; clock-advance + assert Copy | 0 |
| §3-B2a | byg-P2 | `ExerciseGridCard.kt:328-332`, `ProgressionPresetTag.kt:17-35` | “Block sync”-tag skal være label, ikke knapform | 5 |
| §3-B2b | byg-P2 | `WorkoutSetRowComponents.kt:238,407,504-510` | Tom RPE vises som “-” i 24/800; brug “—” i metadata-stil | 5 |
| §3-B2f | byg-P2 | `WorkoutCalendarScreen.kt:208` | “Set deleted” mangler øvelse/sæt; brug `SetUndoPayload` | 5 |
| §3-B3d | byg | `ExerciseGridCard.kt:261-284` | Target klippes ved 360dp/1,3; egen linje | 2 |
| §3-B3e | byg-P2 | `WorkoutSetRowComponents.kt:408-419`, `Theme.kt:85` | Fire blå signaler i aktiv række; behold ring + markør | 5 |
| §3-B45c | byg-P2 | `WorkoutSessionComponents.kt:162` | Netop taget backup giver ingen bekræftelse | 5 |
| §3-B45e | byg-P2 | `PostSessionFlashScreen.kt:265-298` | 0 sæt viser 0 kg/0 sæt som data; brug “—” | 5 |

**Afvist i A:** B2-01 (færdig er dæmpet, aktiv er 24/800), B2-05 (kun udfoldet kort), B2-15 (strider mod #25), B2-17 (Undo 4,73:1), B3-13 (flueben 8,5:1), B5-01 (blå kant = fokus), B5-10 (Copy findes i udvidet række), §3-B2c (`[UMÅLT]`), §3-B2d, §3-B2e, §3-B3a-c, §3-B3f-h, §3-B45a-b, §3-B45d, §3-B45f. **Konflikt:** B3-10 (#55: 4×56dp låst; løs med auto-scroll, ikke komprimering).

## B. Program, builder og cockpit

[ÅBEN — udfyldes fra subagent]

## C. Progress, AI og settings

[ÅBEN — udfyldes fra subagent]
