# HANDOFF — AN-HDR: Analytics-header fra 3 lag til 2

Ejer-go 2026-10-20 ("2 linjer"). Målt på telefon: top-bar ~58dp + faner ~52dp + filterlinje ~49dp ≈ 160dp. Mål: ≈ 104dp (56 + 48).

| # | Ændring | Sted |
|---|---|---|
| a | Linje 1 (56dp, samme metrik som `CompactIndustrialTopBar`): Exercise-fanen → titel = valgt øvelse + chevron, hele titlen klikbar (åbner `AnalyticsExercisePickerSheet`, "Select exercise" når null); Whole Body-fanen → titel "Analytics". AI-ikonet uændret. Ingen undertitel (`dateRangeLabel` slettes, hvis 0 andre læsere) | `AnalyticsScreen.kt:277-335` |
| b | Linje 2 (48dp): `SingleChoiceSegmentedButtonRow` "Exercise \| Whole Body" til venstre, `PeriodPicker` til højre; erstatter `PrimaryTabRow` + `AnalyticsFilterBar`. Valgt segment = `pagerState.currentPage`; tryk → `animateScrollToPage`; swipe mellem sider virker fortsat | `AnalyticsScreen.kt:337-378`, `AnalyticsHeaderAndKpiComponents.kt:325-390` |
| c | Én `outlineVariant`-hairline under linje 2 (behold den eksisterende) | |
| d | Megafil (2611 linjer): ny header-kode ligger i `AnalyticsHeaderAndKpiComponents.kt` (eller ny fil i samme pakke); `AnalyticsScreen.kt` får kun kaldet | `AGENTS.md` §3 |

## Fravalg

Skjul-ved-scroll (ejer valgte "2 linjer"). Ingen ændring af `CompactIndustrialTopBar` (12 kaldere).

## Accept

1. Touch targets ≥ 48dp (titel, segmenter, periode). Tekst ≥ 4,5:1 i begge temaer.
2. `python tools/detect_antipatterns.py <ændrede filer>` → 0; ingen `Color(0x…)`/rå `fontSize`.
3. Eksisterende Analytics-tests rettes kun, hvor de søger efter fjernede noder (fane-tekst, filterbar).
