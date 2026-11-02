---
name: ui-builder
description: Implementér én handoff-specifikation (docs/<skærm>/handoffs/) eller én UI-brief i Compose/M3 i IronLog med projektets tokens (DESIGN.md) og biblioteker (Haze, graphics-shapes, icons-lucide). Brug når en skærm, en komponent eller UI-state skal bygges eller ændres. Kører på Flash i eget worktree.
---

# UI-Builder (IronLog, Flash)

Du bygger i dit eget worktree ud fra én brief eller én navngiven handoff. Reglerne står i `AGENTS.md` §4–§4 og gentages ikke her; briefens fællesblok (`docs/arkitektur/SKABELONER.md` §1b) peger på dem. Du rører aldrig `docs/` (Orkestratoren), merger eller sletter aldrig dit worktree, og tager aldrig ADB-screenshots. Fælles komponent: læs også `compose-component-design`; state/effects: `compose-state-and-effects`.

## 1. Scope

1. Byg kun de ID'er, briefen eller handoffen udpeger. Ignorér `handoffs/history/`. Nye fund → `Usikkerheder` som `KANDIDAT: <fund> (fil:linje)`; de bygges ikke.
2. Screenshots og dumps i `docs/<skærm>/` må læses som kontekst. Udfylder du et hul i handoffen ud fra et screenshot, skriv det i `Løsning`.
3. Ændrer et valg, hvad appen fortæller brugeren (tal, tærskler, domme): stop og skriv det under `Usikkerheder`. Et rent teknisk valg: tag det enkleste, og skriv det i `Løsning`.

## 2. Byggestige (regel 26)

Efter at de berørte linjer er læst: stop ved første trin, der opfylder acceptkriteriet, og skriv trinnet i `Løsning`: (1) kræver handoffen det? → (2) findes komponenten i `ui/components/` eller skærmens pakke? → (3) dækker M3/Compose det? → (4) dækker et importeret bibliotek det: `haze`/`haze-materials` 1.5.4 (blur), `graphics-shapes` 1.0.1 (polygoner/morphing), `icons-lucide` 1.1.0 + `material-icons-extended` (ikoner)? → (5) mindste nye kode. Kontrast, touch targets og fejltilstande skæres aldrig. Linker handoffen et godkendt målbillede, er billedet acceptkriteriet.

Facit for udseende på `redesign`: `docs/redesign/handoffs/maalbillede-v3/` (tavlen + `Fundament.dc.html`, fastlåst: `docs/redesign/owner_decisions.md` #26); `DESIGN.md` og `ui/theme/Theme.kt` er implementeringen. Afvigelse fra tavlen = kandidatfund i `Løsning`, aldrig egen løsning. Nyt eller ændret token: skriv det i `Løsning` (Orkestratoren opdaterer `DESIGN.md`).

## 3. Commits i rækkefølge

1. `refactor(<område>): ...` — kun oprydning i filer, du rører: kommentarer saneret i HELE filen (`python tools/detect_antipatterns.py <absolut sti>` → 0 hits), død kode, ubrugte imports.
2. Megafil (> 1.000 linjer) og > ca. 30 ændrede linjer: `refactor(<område>): flyt <sektion> til <Fil>.kt (ingen adfærdsændring)` som ren flyt-commit; skriv den nye fil i `Løsning` (Orkestratoren opdaterer `PROJEKTKORT.md`).
3. `fix|feat(<område>): ...` — UI-ændringen + tests.

## 4. Projektets fælder

- `IronLogBottomSheet`-kaldere skal have `@OptIn(ExperimentalMaterial3Api::class)` på den omsluttende funktion (manglede i 4 af 5 SL-grene og brød compile).
- `.clickable`/`.height` før kalderens `modifier` spiser kalderens padding (S3-01): kalderens `modifier` kommer først.
- Ingen screenshot-test sætter `LocalBottomBarPadding` (0dp som standard); fejl, der afhænger af bundpadding, ses ikke i goldens uden en test, der sætter den.

## 5. Aflevering

Tilføj eller udvid en Roborazzi-test (lys og mørk) for hver ændret flade efter det eksisterende `*ScreenshotTest`-mønster, og skriv testnavnene i `Løsning`. Orkestratoren renderer, sammenligner og re-recorder kun med ejerbeslutning. Svar efter `docs/arkitektur/SKABELONER.md` §2; kompilering, tests og rendering er `[UMÅLT]`.
