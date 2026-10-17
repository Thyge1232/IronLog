# Modal Bottom Sheets — Impeccable Craft Audit (Round 2)

## Formål
Løft af IronLog's Modal Bottom Sheets fra "solid" til "impeccable craft", med fokus på:
1. `scrollAwareFadeEdgesVertical` for scroll-indikering i lister og grids med capped height.
2. Tabular Numerals (`tnum` / `DataFontFamily`) på rene tal.
3. Kontekstuelle lukke-knapper (`contentDescription`) og semantisk tilstand (`stateDescription`) på valgbare rækker.
4. Haptic Feedback (`LocalHapticFeedback.current.perform(TouchRole.TICK)`) på alle interaktive valg.

## Fund & Køreplan

### 1. BrandPickerBottomSheet (`ExerciseLibraryScreen.kt`)
- **[L1] Scroll-Fade:** `LazyColumn` (linje 691, `heightIn(max = 420.dp)`) mangler `modifier = Modifier.scrollAwareFadeEdgesVertical()`.
- **[L2] TalkBack - Close:** `IconButton` (linje 683) har `contentDescription = "Close"`. **Skal være:** `"Close brand picker"`.
- **[L3] TalkBack - Selection:** `Surface(onClick=...)` (linje 703) har radio-agtig adfærd og TICK haptics, men mangler TalkBack tilstand. **Tilføj:** `modifier = Modifier.semantics { stateDescription = if (isPicked) "Selected" else "Not selected" }`.

### 2. showMuscleFilterSheet (`ExerciseLibraryScreen.kt`)
- **[L4] Scroll-Fade:** `LazyColumn` (linje 529, `heightIn(max = 380.dp)`) mangler `scrollAwareFadeEdgesVertical()`.
- **[L5] TalkBack - Close:** `Icon` (linje 524) har `"Close"`. **Skal være:** `"Close muscle filter"`.
- **[L6] Haptics & Semantics ("All Muscle Groups"):** `Surface(onClick=...)` (linje 538) mangler `haptic.perform(TouchRole.TICK)` før view-model kald, og mangler `semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.
- **[L7] Haptics & Semantics (Individuelle muskler):** `Surface(onClick=...)` (linje 571) mangler TICK haptics og valgt-tilstand i semantics.

### 3. TemplatePickerBottomSheet (`WorkoutCalendarComponents.kt`)
- **[L8] Scroll-Fade:** `LazyColumn` (linje 284) mangler `scrollAwareFadeEdgesVertical()`.
- **[L9] TalkBack - Close (Systemisk M3-komponent):** Bruger `IronLogSheetHeader` (linje 263). `IronLogSheetHeader` (`IronLogSheetHeader.kt`) hardkoder `"Close"` på sin `IconButton`. **Krav:** Udvid `IronLogSheetHeader` med en `closeContentDescription: String = "Close"` parameter og send `"Close template picker"` med herfra.

### 4. CopyHistoryBottomSheet (`CopyHistoryBottomSheet.kt`)
- **[L10] Scroll-Fade:** `LazyColumn` (linje 115) mangler `scrollAwareFadeEdgesVertical()`.
- **[L11] TalkBack - Close:** `IronLogSheetHeader` (linje 76) skal sende `"Close copy history"` til den opdaterede komponent.
- **[L12] Haptics (Expand/Collapse):** `SessionRow`'s ydre `Surface` (linje 188) skifter `isExpanded`. Mangler `haptic.perform(TouchRole.TICK)`.
- **[L13] Tabular Numerals:** Dato/årstal i `SessionRow` (linje 209 og 217) mangler monospaced tal og `DataFontFamily`.

### 5. AnalyticsExercisePickerSheet (`AnalyticsScreen.kt`)
- **[L14] Scroll-Fade:** `LazyVerticalGrid` (linje 2901) er capped med `.weight(1f)` og mangler `scrollAwareFadeEdgesVertical()`.
- **[L15] TalkBack - Close:** `IronLogSheetHeader` (linje 2850) skal sende `"Close exercise picker"`.
- **[L16] Tabular Numerals (Tæller):** Teksten `"${exercises.count { it.sessionCount > 0 }}/${exercises.size} with data"` (linje 2862) mangler `tnum` og `DataFontFamily`.
- **[L17] TalkBack - Selection:** Item `Card` (linje 2914) har TICK, men mangler `semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.

### 6. KeyLiftPickerSheet (`AnalyticsScreen.kt`)
- **[L18] Scroll-Fade:** `LazyColumn` (linje 3096) mangler `scrollAwareFadeEdgesVertical()`.
- **[L19] TalkBack - Close:** `IronLogSheetHeader` (linje 3049) skal sende `"Close key lifts"`.

### 7. NotesSheet & SurveySheet (`WorkoutSessionComponents.kt`)
- **[L20] Scroll-Fade (Notes):** `LazyColumn` under History tab (linje 1158, `heightIn(max = 280.dp)`) mangler `scrollAwareFadeEdgesVertical()`.
- **[L21] TalkBack - Close (Notes):** `IconButton` (linje 1089) har `"Close"`. **Skal være:** `"Close notes"`.
- **[L22] Tabular Numerals (Survey):** Warning-baren (linje 2783) siger "$incompleteSets incomplete sets". Mangler `tnum` og `DataFontFamily`.

## Arbejdsgang for næste runde
1. Ændr `IronLogSheetHeader.kt` til at acceptere custom TalkBack description, default "Close".
2. Implementer fund [L1]-[L22] i koden.
3. Opret ingen adfærdsændringer uden for UI-laget; kør `verifyDesign` efter opdateringerne, da font changes (tnum) kan flytte pixels en smule, selv uden indflydelse på padding.
