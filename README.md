# IronLog

Android-app til at logge styrketræning offline: sæt, reps, RPE, estimeret 1RM, ugevolumen pr. muskel og periodiserede blokke. Alt ligger lokalt på telefonen, og der er ingen konto og ingen sky.

## Funktioner

- **Log:** dagens træning efter programmet, med sæt, vægt, reps og RPE, pladeudregning, pausetimer og noter.
- **Program Builder:** dage, øvelser og progression pr. øvelse, eller blokke der følger periodiseringen (Accumulation → Intensification → Peak → Deload).
- **Volume cockpit:** hårde sæt pr. muskel mod ugemål, skaleret efter blokuge og rotationslængde.
- **Progress:** key lifts med e1RM-trend, periodens bedste sæt og rekorder, kropsvægt.
- **AI Coach Studio:** bygger en prompt ud fra dine data, som du kan indsætte i en AI-chat, og importerer svarets programændringer igen.
- **Backup:** eksport og gendannelse af hele databasen som én fil.

## Byg og installér

Kræver Android Studio og en telefon med Android 9 eller nyere.

```bash
./gradlew assembleProfile                 # hurtig daglig version (R8, debug-signeret)
adb install -r app/build/outputs/apk/profile/app-profile.apk
./gradlew testDebugUnitTest verifyDesign  # tests, skærmbilleder og design-regler
```

Afinstaller aldrig appen for at løse en signaturfejl, for det sletter databasen. Tag en backup først (Settings → Backup & Restore).

## Kode

Kotlin, Jetpack Compose (Material 3), Room, Hilt og Roborazzi til skærmbilleder.

- `app/src/main/java/com/example/mymenuapp/`: `ui/` (skærme), `domain/` (beregninger: progression, e1RM, volumen, AI-rapport), `data/` (Room, repositories).
- `docs/`: beslutninger (`docs/redesign/owner_decisions.md`), arkitektur og arbejdsgang (`docs/arkitektur/`).
- `AGENTS.md`: regler for arbejdet i projektet.
