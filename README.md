# IronLog

Android-app til at logge styrketræning offline: sæt, reps, RPE, estimeret 1RM, ugevolumen pr. muskel og periodiserede blokke. Alt ligger lokalt på telefonen uden konto, sky eller netværkskald (`0` `INTERNET`-tilladelser).

## Funktioner

- **Log (Today):** dagens træning efter programmet med sæt, vægt, reps og RPE, kompakt/landscape numpad, klikbar skiveberegner m. stangvægt, opvarmningsrampe (`Warm-up`), pausetimer med låseskærms-logning (`✓ Log Set`), øvelsesnoter og `1080×1350` delingskort efter endt pas.
- **Program Builder:** dage, starter-splits m. forhåndsvisning, inline ekspanderbare øvelseskort og progression pr. øvelse eller blokke (Accumulation → Intensification → Peak → Deload) inkl. automatisk Post-Peak vægt-drop på Straight Sets (`Off / 5% / 10% / 15%`).
- **Volume Cockpit:** hårde sæt pr. muskel mod ugemål, skaleret efter blokuge og rotationslængde, med interaktiv ugescrubbing og 2-pane visning på foldables og tablets (`≥ 720dp`).
- **Progress:** tre linser (*Overview · Volume · Body & Recovery*), key lifts med e1RM-sparklines, periodens bedste sæt og rekorder, interaktive grafer og kropsvægt.
- **AI Coach Studio:** bygger en struktureret prompt ud fra dine træningsdata til udklipsholder/deling og importerer validerede JSON-programændringer tilbage (inkl. direkte via Android Sharesheet).
- **Backup, Widgets & Health Connect:** SAF JSON-eksport og gendannelse m. pre-restore snapshot og lokal D2D-overførsel (ekskluderet fra cloud-backup), offline hjemmeskærms-widgets (*Next Workout* & *Bodyweight 7d*) og valgfri lokal Health Connect-synkronisering.

## Byg og installér

Kræver Android Studio / JDK og en telefon med Android 9 (API 28) eller nyere.

```bash
./gradlew assembleProfile                                              # hurtig daglig version (R8, debug-signeret)
adb install -r app/build/outputs/apk/profile/app-profile.apk
./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount  # fuld verifikationsport (tests, goldens, 9 design-gates)
```

Afinstaller aldrig appen for at løse en signaturfejl, for det sletter databasen. Tag altid en backup først (Settings → Backup & Restore).

## Kode og dokumentation

Kotlin, Jetpack Compose (Material 3 + Adaptive `NavigationRail`/2-pane), Room (v45), Hilt og Roborazzi (378 PNG-goldens).

- `app/src/main/java/com/example/mymenuapp/`: `ui/` (skærme, fælles komponenter, tema og `widgets/`), `nav/` (app-skal, bundnav og rail), `domain/` (progression, e1RM, volumen, opvarmning, AI-rapport), `data/` (Room, 10 repositories, SAF backup og `health/`), `services/` (foreground hviletimer).
- `docs/`: aktuel overlevering (`docs/START-HER.md`), arkitekturkort og dataflows (`docs/arkitektur/`), målt baseline (`docs/baseline.md`) og beslutninger (`docs/redesign/owner_decisions.md`).
- `DESIGN.md` & `AGENTS.md`: designsystem/tokens og faste arbejdsregler i projektet.
