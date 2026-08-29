# Handoff: Oprydning af den døde BlockOutcome-kæde

> **Status:** `[ÅBEN]` — ikke bygget. Auditten flagede kæden som "ikke bygget, ikke slettet"
> (`docs/analytics/implementation_log.md`, [2026-08-29]-audit-afsnittet). Denne handoff er
> beslutningsgrundlaget + præcis udførelsesplan, så en fremtidig runde kan køre oprydningen med
> grep-evidence på plads i stedet for at genudlede den.

## Mål

Fjern kæden der engang rendere "N of M lifts progressing" på Whole Body-kortet, men som OC-01
efterlod død: `AnalyticsViewModel` beregner stadig `blockOutcome`/`blockLifts`, men **intet**
renderer dem længere. Resultatet er døde felter, døde composables, en død loader og døde
domæne-funktioner — alle grønne i test, fordi testene kalder komponenterne direkte.

## Grep-evidence (belægget — ikke en antagelse)

Kørt 2026-08-29 over `app/src`:

- `BlockOutcomeLine|BlockLiftsToggle|BlockLiftRow` → kun erklæringerne i `AnalyticsScreen.kt`
  (:2022/:2051/:2094) + doc-referencer (:2019, :3210) + tests. **0 produktions-kaldere.**
- `BlockOutcomeLoader|BlockOutcomeState` → kun `BlockOutcomeLoader.kt` + injektionen i
  `AnalyticsViewModel.kt:294` + `BlockOutcomeLoaderTest`.
- `BlockOutcomeTally` → 0 brugere uden for `BlockOutcome.kt` + tests.
- `NBSP` → **LEVENDE**: `AnalyticsScreen.kt:2126` (`count()`), `:2441`, `:2445` (RpeOnTargetRow),
  `:2477` (DurationRow) + `OverallCardTest` + `LargeFontWrapScreenshotTest`.

## Slet

### `domain/BlockOutcome.kt` — reducer til kun `NBSP`
- `BlockOutcomeTally` (:13), `BlockLift` (:27), `LINE_BUDGET` (:69), `tally()` (:80), `line()`
  (:107), `notProgressing()` (:128), `fallRank()` (:145).
- **Behold** `object BlockOutcome` med kun `internal val NBSP` (:193) og dens doc. NBSP-doc'en
  refererer `BlockOutcomeLineTest` og `LargeFontWrapScreenshotTest` — opdater de henvisninger, når
  testene røres (se nedenfor).

### `AnalyticsScreen.kt`
- `BlockOutcomeLine` (:2022), `BlockLiftsToggle` (:2051), `BlockLiftRow` (:2094) — hele funktionerne.
- `OverallCard`-parametrene `blockOutcome: String? = null` (:2219) og `blockLifts: List<BlockLift> =
  emptyList()` (:2220) + deres doc.
- `import com.example.mymenuapp.domain.BlockLift` (:111).
- Stale doc-referencer: `:2019` (doc for `BlockOutcomeLine`), `:3203` og `:3210` (nævner
  `BlockOutcomeLine`).

### `AnalyticsViewModel.kt`
- `uiState.blockOutcome` (:141) og `uiState.blockLifts` (:147) + deres doc.
- `blockOutcomeLoader`-parameteren i konstruktøren (:294).
- `blockOutcomeLoader.load(...)` (:1151) + `_uiState.update { it.copy(blockOutcome = block.line,
  blockLifts = block.lifts) }` (:1156-1157). Fjern `val block = ...`-linjen.
- `import com.example.mymenuapp.domain.BlockLift` (:20).

### `ui/screens/analytics/BlockOutcomeLoader.kt` — slet hele filen
`BlockOutcomeState` + `BlockOutcomeLoader` bliver døde, når `AnalyticsViewModel` stopper med at
kalde `load`. `BlockOutcomeLoader` er `@Inject constructor` — **ingen** `@Provides`/`@Binds` at
fjerne (grep fandt ingen DI-modul-reference), så Hilt kompilerer videre efter sletningen.

## Berørte tests

| Fil | Handling |
| --- | --- |
| `domain/BlockOutcomeTest.kt` | **Slet** — tester kun `line`/`tally`/`LINE_BUDGET` (døde). |
| `domain/BlockLiftsTest.kt` | **Slet** — tester kun `notProgressing`/`tally` (døde). |
| `ui/screens/analytics/BlockOutcomeLineTest.kt` | **Slet** — tester kun `BlockOutcomeLine`. |
| `ui/screens/analytics/BlockOutcomeLoaderTest.kt` | **Slet** — tester kun loaderen. |
| `screenshots/LargeFontWrapScreenshotTest.kt` | **Delvis** — fjern `blockOutcomeCard()`, testen `no count is left behind by the block line's wrap`, fixtures `tally`/`line` (:87-88), importen af `BlockOutcomeTally`, og `blockOutcome = line` i `overallCard()` (:121). **Behold** `no figure is left behind by an overall row's wrap`, `overall card at font scale 1_3` (`overall-card-large-font.png`), og de to legend-tests + `readiness-legend-large-font.png`. |
| `ui/screens/analytics/OverallCardTest.kt` | **Behold** — bruger kun `BlockOutcome.NBSP` (lever). |
| `ui/screens/analytics/AnalyticsViewModelTest.kt` | **Opdater** — fjern `mockk<BlockOutcomeLoader>` + `coEvery { blockOutcomeLoader.load(...) }` + konstruktør-argumentet. |

## Stale doc-referencer uden for slette-mængden

- `domain/SessionDurationCalculator.kt:57` — kommentar "the same rule [BlockOutcome.line] follows".
  Omskriv til ikke at pege på den slettede funktion (reglen den beskriver — tom tilstand får ingen
  tekst — er værd at beholde, bare uden den døde peger).

## Rækkefølge for at undgå røde tilstande

1. Fjern `AnalyticsViewModel`s `blockOutcomeLoader`-brug + uiState-felterne.
2. Slet `BlockOutcomeLoader.kt`.
3. Slet de døde domæne-dele i `BlockOutcome.kt` (behold `NBSP`).
4. Fjern `BlockOutcomeLine`/`BlockLiftsToggle`/`BlockLiftRow` + `OverallCard`-parametrene.
5. Slet/opdater testene.
6. Kør de tre porte (se nedenfor) og ret de testfejl der følger af rækkefølgen.

## Verifikation

```
./gradlew testDebugUnitTest   # fuld suite — tallet falder med de slettede tests
./gradlew assembleDebug
./gradlew verifyDesign
./gradlew printTestCount      # opdater docs/baseline.md i samme commit
```

Tallet falder (≈ −26 fra de fire slettede testfiler, minus evt. `LargeFontWrapScreenshotTest`-
tests der fjernes). `docs/baseline.md` opdateres i **samme commit** med en linje om hvad der blev
fjernet.

## Commit

Stage med **eksplicitte filstier** (aldrig `-u`/`-A`). Fletbeskeden bærer grep-evidence ovenfor —
søgningen, ikke konklusionen — så arkivet stadig er sandt om et år.
