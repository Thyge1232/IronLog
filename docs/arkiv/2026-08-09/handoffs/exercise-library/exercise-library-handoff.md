# UX/UI Handoff: Exercise Library (Pro-modellen)

## 1. Diagnostik & Helhedsvurdering
**Screen**: `exercise-library`
**Fil**: `ExerciseLibraryScreen.kt`

Screenet udgør en central base for brugeren til at finde og vælge øvelser. Søgefeltet fungerer som primært anker, understøttet af en række filter chips. Navigationen er logisk, og håndteringen af tomme tilstande er gennemtænkt (skelner mellem tom søgning, tomme filtre og et helt tomt bibliotek).

## 2. Impeccable Design & Anti-Slop
* **Visuelt hierarki**: `CompactIndustrialTopBar` og `IronLogTextField` er tydeligt adskilt og danner en stabil header.
* **Tomme tilstande**: Flere detaljerede `EmptyStateCompact` blokke fanger succesfuldt "No exercises yet", "No matching exercises" og "No favourites yet". Dette er god Anti-Slop.
* **Typografisk Spændvidde**: Gode kontraster mellem overskrifter (ExtraBold/Black) og brødtekst.
* **Microcopy**: Instruktioner i tomme tilstande er præcise (f.eks. "Open any exercise's ⋮ menu and choose Add Favorite.").
* **Cards-inside-Cards**: Undgået ved at bruge flade Surface-komponenter til lister.

## 3. Målinger (Tokens, Kontraster, Touch Targets)
* **Touch Targets**: FAB og List Items bruger `PrimaryActionHeight` (formodes at være ≥48dp, standard 56dp). Filter chips skal ideelt være ≥48dp i tappable height eller have tilstrækkelig padding. IconButton-ikoner (f.eks. i bottom sheet) har eksplicit `modifier = Modifier.size(48.dp)` for at sikre min. størrelse.
* **Kontraster**: 
  * `MaterialTheme.colorScheme.onSurface` vs `surface` (≥7:1)
  * `onPrimaryContainer` vs `primaryContainer` (≥4.5:1)
  * `EmptyStateCompact` har god farvebrug (SignalRole.DANGER ved fejl).

## 4. Specifikation & Anbefalinger (Actionable)
1. **Touch Targets på Filter Chips**: Verificér at `IronLogFilterChip` overholder ≥48x48dp tappable area (selvom visuel højde kan være 32dp).
2. **Søgefelt**: Sørg for, at `IronLogTextField` ikke klipper undertekster/ikoner på små skærme (≥48dp touch).
3. **ScrollAwareFadeEdges**: Bekræft at fade-effekten over horizontal scroll i filter-rækken har nok kontrast til ikke at sløre teksten urimeligt (WCAG ≥4.5:1).
