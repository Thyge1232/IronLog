# Impeccable 5D Native UI/UX Audit
**Target:** Volume Cockpit (`VolumeCockpitScreen.kt`, `CycleStrip.kt`, `LedgerRowView.kt`, `RestDaysValue.kt`)
**Date:** 2026-09-03
**Method:** dual-agent (A: auditor · B: detector)

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 2 | Fragmenteret skærmlæser-fokus i LedgerRowView; manglende stateDescription. |
| 2 | Performance | 2 | Manglende `key` i `forEachIndexed` tvinger hel-sektions recomposition. |
| 3 | Appearance & Theming | 4 | Knivskarp brug af `DataFontFamily`, `tnum` og semantiske signal-farver. |
| 4 | Platform Conformance | 4 | Solid udnyttelse af native komponenter (BottomSheet) og insets. |
| 5 | Adaptivity | 3 | God `autoSize` på hero, men potentiale for tekst-klip i små statuspiller ved fontScale 1.3x. |
| **Total** | | **15/20** | **Good** |

## Platform Conformance Verdict
**Pass**. Koden læses ubetinget som en native Android-applikation skrevet i Jetpack Compose. Der er konsistent brug af Material 3-komponenter (`ModalBottomSheet`, `Scaffold`, `CircularProgressIndicator`), og interaktioner føles taktile og mekaniske, hvilket matcher `DESIGN.md`'s "Heavy Forge Precision Console"-krav. Tonal elevation og hair-lines anvendes korrekt, hvilket udelukker fornemmelsen af en porteret web-app.

## Executive Summary
- **Audit Health Score:** **15/20** (Good)
- **Total issues found:** 4 (P0: 0, P1: 2, P2: 2, P3: 0)
- **Top 3-5 critical issues:**
  - Fragmenteret skærmlæser-fokus i LedgerRowView tvinger 4 swipes pr. muskel.
  - Recomposition inefficiency grundet manglende `key` ved iteration over Ledger-rækker.
  - Manglende `stateDescription` på den foldbare LedgerRowView.
- **Recommended next steps:** Tilføj `mergeDescendants` og `stateDescription` i `LedgerRowView.kt`, samt stabile keys i `VolumeCockpitScreen.kt`.

## Detailed Findings by Severity

### [P1] Fragmenteret Skærmlæser-fokus i LedgerRowView
- **Location:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/LedgerRowView.kt:213`
- **Category:** Accessibility
- **Impact:** TalkBack-brugere skal swipe fire gange (Muskelnavn → Bar (usynlig) → Brøk → Status) for at læse én muskel. Dette skaber massiv kognitiv støj og gør volumenoverblikket ubrugeligt for blinde atleter.
- **Guideline:** Interaktive grupper bør have `mergeDescendants = true` og samlet oplæsningslogik.
- **Recommendation:** Wrap rækkens ydre `Column` eller `Row` i `Modifier.semantics(mergeDescendants = true)`, og tilføj en explicit `contentDescription`, der samler informationen (fx "Chest: 12 of 16 sets. OK +2").
- **Suggested command:** `$impeccable clarify`

### [P1] Manglende Stabile Keys i LedgerRowView Loop
- **Location:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt:377`
- **Category:** Performance
- **Impact:** Oplistingen af `activeRows` sker i et `forEachIndexed`-loop inde i en statisk `item` i `LazyColumn` uden brug af Compose `key {}`. Dette medfører, at når én muskel foldes ud (ekspanderes), gennemtvinges en recomposition af hele "Volume Ledger"-kortet og samtlige under-rækker.
- **Guideline:** Brug altid `key` for at lade Compose genbruge elementer.
- **Recommendation:** Wrap kaldet til `LedgerRowView` i `key(row.muscle.name) { ... }`.
- **Suggested command:** `$impeccable optimize`

### [P2] Manglende State Description for Ekspanderet Ledger Række
- **Location:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/LedgerRowView.kt:218`
- **Category:** Accessibility
- **Impact:** TalkBack læser `onClickLabel` som "Toggle Chest details", men udelader aktuel tilstand. Brugeren ved ikke, om rækken aktuelt er åben eller lukket.
- **Guideline:** Formidl visuelle tilstandsændringer til assistive teknologier.
- **Recommendation:** Tilføj `stateDescription = if (expanded) "Expanded" else "Collapsed"` til modifierens `semantics`-blok på rækken.
- **Suggested command:** `$impeccable polish`

### [P2] Hardcoded Status Pill Tekst Læses Kontekstløst
- **Location:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/LedgerRowView.kt:195`
- **Category:** Accessibility
- **Impact:** En TalkBack-bruger får læst tekst som "OK plus to" eller "BEHIND minus en", hvilket er uidiomatisk, når der mangler "sæt"-kontekst.
- **Guideline:** Brugernes kontekst må ikke forudsættes afledt fra visuelt layout.
- **Recommendation:** Tilføj `semantics { contentDescription = ... }` direkte på `StatusPill`, der udtaler det som "Over target by 2 sets".
- **Suggested command:** `$impeccable clarify`

## Patterns & Systemic Issues
- UI'et gør det fremragende visuelt, men halter let på Accessibility. Skærmen ser skarp ud og navigeres super intuitivt, men opmærksomheden har tydeligt været på visuelt design frem for VoiceOver/TalkBack-oplevelsen. De manglende `mergeDescendants` er det primære systemiske hul.

## Positive Findings
- **Kompromisløs Typografi:** Integrationen af `DataFontFamily` med `fontFeatureSettings = "tnum"` er forbilledligt udført. Søjler og brøker står fuldstændig fast under opdatering — en sand IronLog signature-feature.
- **Taktil Feedback:** Den konsistente brug af `haptic.perform(TouchRole.TICK)` og `COMMIT` (fra CycleStrip til LedgerRowView) sætter en høj standard for fysisk "fornemmelse" i appen.
- **Nul Layout-Jank:** Den dedikerede `heightIn(min = SecondaryActionHeight)` på rækker forhindrer visuel støj og layout shift.

## Recommended Actions
1. **`$impeccable optimize`**: Indsæt `key { }` om LedgerRowView i `forEachIndexed` for at sikre effektiv recomposition.
2. **`$impeccable clarify`**: Tilføj `mergeDescendants = true`, `stateDescription` og sammensatte content-descriptions til `LedgerRowView.kt` og `StatusPill`.
3. **`$impeccable polish`**: Gennemfør de fundne ændringer.
