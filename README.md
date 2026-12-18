# IronLog

Offline-first Android strength training tracker: log sets, weight, reps, and RPE, track estimated 1RM and weekly muscle volume, and plan periodized training blocks. Everything lives locally on the device with no account, no cloud, and zero network calls (**0 `INTERNET` permissions**).

> **At a glance:** Kotlin · Jetpack Compose (M3 Adaptive) · Room SQLite (**v45**, zero destructive migrations) · Hilt DI · **3,331 tests** (305 suites) · **378 Roborazzi PNG goldens** (0 failing) · **9 design-system gates** · **0 network permissions**

---

## Engineering Highlights

- **Strict offline-first data integrity:** All state resides in local Room SQLite (`version = 45`, `exportSchema = true`, no `fallbackToDestructiveMigration`), paired with SAF JSON backup/restore (with pre-restore snapshot) and zero `INTERNET` permissions.
- **Clean layered architecture:** Clear separation between Compose UI (`ui/`, `nav/`), pure business logic (`domain/`: progression, e1RM, volume landmarks, warm-up ramps, offline AI report engine), persistence (`data/`: 10 repositories, Health Connect), and foreground services (`services/`).
- **Automated visual &amp; functional QA:** Every release passes **3,331 unit and screenshot tests** across 305 suites, **378 Roborazzi PNG goldens** (light/dark, large fonts, phone/foldable/tablet), and a custom `verifyDesign` gate enforcing 9 design-system and accessibility rules.
- **Adaptive layouts &amp; accessibility:** Responsive `NavigationRail` (`≥ 600dp`) and 2-pane layouts (`≥ 720dp`) for foldables/tablets, `48×48dp` touch targets, TalkBack semantics, and verified system font scaling up to `2.0f`.

---

## Screenshots

### Training &amp; Logging (Phone)

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/today-logging-numpad.png" alt="Active workout with custom numpad" width="240" /><br />
      <sub><b>Today &amp; numpad</b> (dark theme)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/today-light-mode.png" alt="Active workout in light theme" width="240" /><br />
      <sub><b>Today</b> (light theme)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/plate-calculator.png" alt="Plate calculator" width="240" /><br />
      <sub><b>Plate calculator</b> (per side)</sub>
    </td>
  </tr>
</table>

### Planning, Analytics &amp; AI Coach

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/program-builder.png" alt="Program Builder" width="240" /><br />
      <sub><b>Program Builder</b> (Block sync)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/volume-cockpit.png" alt="Volume Cockpit" width="240" /><br />
      <sub><b>Volume Cockpit</b> (periodization)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/progress-overview.png" alt="Progress Overview" width="240" /><br />
      <sub><b>Progress</b> (e1RM &amp; PRs)</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/ai-coach-studio.png" alt="AI Coach Studio" width="240" /><br />
      <sub><b>AI Coach Studio</b> (offline prompt export &amp; JSON import)</sub>
    </td>
  </tr>
</table>

### Adaptive Layouts (Foldables &amp; Tablets)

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

<sub>Screenshots are copied directly from the project's verified Roborazzi PNG goldens (`app/src/test/screenshots/`).</sub>

---

## Features

- **Log (Today):** Active workout based on your program with sets, weight, reps, and RPE, compact/landscape custom numpad (`+2.5`/`-2.5` and auto-advance), clickable plate calculator with bar weight, warm-up ramp, rest timer with lockscreen logging (`✓ Log Set` and API 36 `ProgressStyle`), exercise notes, and a `1080×1350` post-session share card.
- **Program Builder:** Training days, starter splits with preview, inline expandable exercise cards, and per-exercise or block-synced progression (`Accumulation → Intensification → Peak → Deload`), including automatic Post-Peak weight drop on Straight Sets (`Off / 5% / 10% / 15%`).
- **Volume Cockpit:** Hard sets per muscle group against weekly targets, scaled by block week and rotation length, with interactive week scrubbing and a 2-pane layout on foldables and tablets (`≥ 720dp`).
- **Progress:** Three lenses (*Overview · Volume · Body &amp; Recovery*), key lifts with e1RM sparklines (`kg` / `×BW`), period bests and PRs, interactive charts, and bodyweight tracking.
- **AI Coach Studio (Offline):** Builds a structured prompt from local training data (Insight / Summary / Raw) for clipboard or share (e.g., ChatGPT/Gemini) and imports validated JSON program patches back, including directly via the Android Sharesheet.
- **Backup, Widgets &amp; Health Connect:** SAF JSON export and restore with a pre-restore snapshot and local D2D transfer (excluded from cloud backup), offline home-screen widgets (*Next Workout* &amp; *Bodyweight 7d*), and optional local Health Connect sync.

---

## Tech Stack &amp; Architecture

| Layer | Technology / Details |
|---|---|
| **UI** | Kotlin, Jetpack Compose (Material 3), Adaptive `NavigationRail` (`≥ 600dp`) &amp; 2-pane (`≥ 720dp`), AppWidgets |
| **Domain** | Pure business logic in `domain/` (progression, e1RM, volume, warm-up, AI report engine) |
| **Data** | Room SQLite (`version = 45`, `exportSchema = true`, no destructive migration), 10 repositories, SAF backup, Health Connect |
| **DI &amp; Services** | Hilt, foreground rest-timer service |
| **Testing &amp; QA** | **3,331 tests** (305 suites), **378 Roborazzi PNG goldens** (0 failing), and `verifyDesign` (9 design gates) |

### Project Structure

- `app/src/main/java/com/example/mymenuapp/`
  - `ui/` — screens, shared components, theme, and `widgets/`
  - `nav/` — app shell, bottom navigation, and `NavigationRail`
  - `domain/` — progression, e1RM, volume, warm-up, and AI report engine
  - `data/` — Room database (`AppDatabase.kt`), repositories, SAF backup, and `health/`
  - `services/` — foreground rest timer
- `app/schemas/` — exported Room schemas (up to v45)
- `app/src/test/screenshots/` — Roborazzi PNG goldens (378 files)
- `docs/` — architecture maps (`docs/arkitektur/`), baseline (`docs/baseline.md`), and README screenshots (`docs/screenshots/`)

---

## Build &amp; Install

Requires Android Studio / JDK and a device running Android 9 (API 28) or newer.

```bash
# Fast daily build (R8, debug-signed)
./gradlew assembleProfile
adb install -r app/build/outputs/apk/profile/app-profile.apk

# Full verification gate (unit tests, Roborazzi goldens, 9 design gates)
./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
```

> **Note:** Never uninstall the app on a device with live training data to resolve a signature mismatch — create a backup first (*Settings → Backup &amp; Restore*).

---

## Further Documentation *(internal / in Danish)*

- [docs/arkitektur/PROJEKTKORT.md](docs/arkitektur/PROJEKTKORT.md) — architecture map and data flows
- [docs/baseline.md](docs/baseline.md) — latest test counts, Room schema version, and golden status
- [DESIGN.md](DESIGN.md) &amp; [PRODUCT.md](PRODUCT.md) — design system, tokens, and product principles
- [AGENTS.md](AGENTS.md) — project rules and workflows
