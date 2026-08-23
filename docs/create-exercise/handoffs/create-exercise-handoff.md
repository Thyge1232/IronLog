# Handoff: Create / Edit Exercise Screen

## 1. Diagnose & Kontekst
Brugeren ønskede et samlet muskelvalg, hvor man vælger Primary (påkrævet) og Secondary (max 2) muskler i én og samme kasse. 
**Konklusion**: Dette er **allerede implementeret** i koden via `Target Muscles *` kassen i `EditExerciseScreen.kt` og den tilhørende logik i `EditExerciseViewModel.kt`. Logikken fungerer præcist som ønsket: første valg bliver Primary, efterfølgende bliver Secondary. Afvælges Primary, promoveres den næste i rækken.

## 2. Identificerede Problemer (Træt Hjerne-forhold)
Selvom logikken er solid, er der et par UX-udfordringer der spænder ben for den perfekte "IronLog"-oplevelse:
1. **Touch Targets for Muskel-chips**: Chips (`IronLogFilterChip`) vil med M3-standarder ofte kun være 32dp høje. De skal tvinges til minimum `48.dp` højde for at sikre "fat finger"-venlighed.
2. **Microcopy**: Hjælpeteksten er en anelse maskinel ("1st tap sets...").
3. **Badge Læsbarhed**: Badges ("PRIMARY" og "SEC") bruger `9.sp`. Det er for småt til hurtig afkodning.

## 3. Løsningsspecifikation & Prioritering

### P1: Forstør Touch Targets (Kritisk for Træt Hjerne)
- Sørg for at `IronLogFilterChip` (eller modifieren på den) har en `minHeight` på `48.dp`.

### P2: Typografisk Spændvidde (Læsbarhed)
- Hæv fontstørrelsen på "PRIMARY" og "SEC" badges fra `9.sp` til `11.sp`.
- Behold `FontWeight.Black` for Primary og `FontWeight.Bold` for SEC for at bevare den visuelle forskel.

### P3: Forbedret Microcopy
- Ændr hjælpeteksten i "Target Muscles *" fra:
  > "1st tap sets Primary (required). Up to 2 additional taps set Secondary."
  til:
  > "Tap to select your primary muscle. Tap up to 2 more for secondary."
  *(Endnu bedre: Fjern den helt, hvis brugerne forstår badges, men behold den modificeret for nuværende som safe-bet).*

## 4. Gennemført Helhedstjek
- **Visual Anchor**: Bunden er solidt forankret med `IronLogPrimaryButton`.
- **Cards-inside-Cards**: Undgået. `IndustrialSectionCard` holder felterne fladt.
- **Empty States**: Håndteres elegant med standardværdier og inline fejlbeskeder.

## Afslutning
Skærmen er i fremragende stand logik-mæssigt. Implementer ovenstående P1-P3 justeringer for at bringe den i mål efter IronLogs strenge UX-standarder.
