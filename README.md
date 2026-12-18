# IronLog

Offline-first Android-app til styrketræning: log sæt, vægt, reps og RPE, følg estimeret 1RM og ugevolumen pr. muskel, og planlæg periodiserede træningsblokke. Alt data ligger lokalt på telefonen uden konto, sky eller netværkskald (**0 `INTERNET`-tilladelser**).

---

## Skærmbilleder

### Træning & logning (mobil)

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/today-logging-numpad.png" alt="Aktiv træning med custom numpad" width="240" /><br />
      <sub><b>Today &amp; numpad</b> (mørkt tema)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/today-light-mode.png" alt="Aktiv træning i lyst tema" width="240" /><br />
      <sub><b>Today</b> (lyst tema)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/plate-calculator.png" alt="Skiveberegner" width="240" /><br />
      <sub><b>Skiveberegner</b> (pr. side)</sub>
    </td>
  </tr>
</table>

### Planlægning, analyse &amp; AI Coach

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/program-builder.png" alt="Program Builder" width="240" /><br />
      <sub><b>Program Builder</b> (Block sync)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/volume-cockpit.png" alt="Volume Cockpit" width="240" /><br />
      <sub><b>Volume Cockpit</b> (periodisering)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/progress-overview.png" alt="Progress Overview" width="240" /><br />
      <sub><b>Progress</b> (e1RM &amp; PR'er)</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/ai-coach-studio.png" alt="AI Coach Studio" width="240" /><br />
      <sub><b>AI Coach Studio</b> (offline prompt-eksport &amp; JSON-import)</sub>
    </td>
  </tr>
</table>

### Adaptive layouts (foldables &amp; tablets)

<table>
  <tr>
    <td align="center" width="46%">
      <img src="docs/screenshots/foldable-2pane.png" alt="Foldable 840dp 2-pane layout" width="360" /><br />
      <sub><b>Foldable (840dp)</b> — Program Builder + Volume Cockpit</sub>
    </td>
    <td align="center" width="54%">
      <img src="docs/screenshots/tablet-2pane.png" alt="Tablet 1280dp 2-pane layout" width="440" /><br />
      <sub><b>Tablet (1280dp)</b> — NavigationRail + 2-pane Progress</sub>
    </td>
  </tr>
</table>

<sub>Skærmbillederne er genereret direkte fra projektets verificerede Roborazzi PNG-goldens (`app/src/test/screenshots/`).</sub>

---

## Funktioner

- **Log (Today):** Dagens pas efter programmet med sæt, vægt, reps og RPE, kompakt/landscape numpad (`+2.5`/`-2.5` og auto-advance), klikbar skiveberegner med stangvægt, opvarmningsrampe (`Warm-up`), pausetimer med låseskærms-logning (`✓ Log Set` og API 36 `ProgressStyle`), øvelsesnoter og `1080×1350` delingskort efter endt pas.
- **Program Builder:** Dage, starter-splits med forhåndsvisning, inline ekspanderbare øvelseskort og progression pr. øvelse eller blokke (`Accumulation → Intensification → Peak → Deload`) inkl. automatisk Post-Peak vægt-drop på Straight Sets (`Off / 5% / 10% / 15%`).
- **Volume Cockpit:** Hårde sæt pr. muskel mod ugemål, skaleret efter blokuge og rotationslængde, med interaktiv ugescrubbing og 2-pane visning på foldables og tablets (`≥ 720dp`).
- **Progress:** Tre linser (*Overview · Volume · Body &amp; Recovery*), nøgleløft med e1RM-sparklines (`kg` / `×BW`), periodens bedste sæt og rekorder, interaktive grafer og kropsvægt.
- **AI Coach Studio (offline):** Bygger en struktureret prompt ud fra lokale træningsdata (Insight / Summary / Raw) til udklipsholder eller deling (fx ChatGPT/Gemini) og importerer validerede JSON-programændringer tilbage inkl. direkte via Android Sharesheet.
- **Backup, Widgets &amp; Health Connect:** SAF JSON-eksport og gendannelse med pre-restore snapshot og lokal D2D-overførsel (ekskluderet fra cloud-backup), offline hjemmeskærms-widgets (*Next Workout* &amp; *Bodyweight 7d*) og valgfri lokal Health Connect-synkronisering.
- **Tilgængelighed &amp; tema:** Lyst og mørkt tema med variabel `Roboto Flex` (`tnum`), `48×48dp` trykflader, TalkBack-labels og fuld støtte til stor systemskrift (`1.3f–2.0f`).

---

## Teknologi &amp; arkitektur

| Lag | Teknologi / indhold |
|---|---|
| **UI** | Kotlin, Jetpack Compose (Material 3), Adaptive `NavigationRail` (`≥ 600dp`) &amp; 2-pane (`≥ 720dp`), AppWidgets |
| **Domain** | Ren forretningslogik i `domain/` (progression, e1RM, volumen, opvarmning, AI-rapport) |
| **Data** | Room SQLite (`version = 45`, `exportSchema = true`, ingen destruktiv migrering), 10 repositories, SAF backup, Health Connect |
| **DI &amp; Services** | Hilt, foreground hviletimer-service |
| **Test &amp; QA** | **3.331 tests** (305 suites), **378 Roborazzi PNG-goldens** (0 røde) og `verifyDesign` (9 design-gates) |

### Mappestruktur

- `app/src/main/java/com/example/mymenuapp/`
  - `ui/` — skærme, fælles komponenter, tema og `widgets/`
  - `nav/` — app-skal, bundnavigation og `NavigationRail`
  - `domain/` — progression, e1RM, volumen, opvarmning og AI-rapportmotor
  - `data/` — Room-database (`AppDatabase.kt`), repositories, SAF-backup og `health/`
  - `services/` — foreground pausetimer
- `app/schemas/` — eksporterede Room-skemaer (t.o.m. v45)
- `app/src/test/screenshots/` — Roborazzi PNG-goldens (378 billeder)
- `docs/` — aktuel overlevering (`docs/START-HER.md`), arkitekturkort (`docs/arkitektur/`), baseline (`docs/baseline.md`), beslutninger (`docs/redesign/owner_decisions.md`) og README-skærmbilleder (`docs/screenshots/`)

---

## Byg og installér

Kræver Android Studio / JDK og en telefon med Android 9 (API 28) eller nyere.

```bash
# Hurtig daglig version (R8, debug-signeret)
./gradlew assembleProfile
adb install -r app/build/outputs/apk/profile/app-profile.apk

# Fuld verifikationsport (unit tests, Roborazzi goldens, 9 design-gates)
./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
```

> **Vigtigt:** Afinstallér aldrig appen for at løse en signaturfejl — det sletter den lokale database. Tag altid en backup først (*Settings → Backup & Restore*).

---

## Videre dokumentation

- [docs/START-HER.md](docs/START-HER.md) — aktuel projektstatus og overlevering
- [docs/baseline.md](docs/baseline.md) — nyeste testtal, Room-skemaversion og golden-status
- [docs/arkitektur/PROJEKTKORT.md](docs/arkitektur/PROJEKTKORT.md) — detaljeret arkitekturkort og dataflows
- [DESIGN.md](DESIGN.md) &amp; [PRODUCT.md](PRODUCT.md) — designsystem, tokens og produktprincipper
- [AGENTS.md](AGENTS.md) — projektregler og arbejdsgange
