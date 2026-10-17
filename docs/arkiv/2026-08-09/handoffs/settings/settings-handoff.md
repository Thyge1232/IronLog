# Handoff: Settings Screen

## Overblik
Settings-skærmen er stærkt minimeret og fokuseret på globale indstillinger. Funktioner, der hører hjemme i selve træningen (som barbell weight og muscle targets), er med vilje udeladt for at minimere rod.

## Designbeslutninger & Impeccable Design

1. **Begrænset Touch Target på Switches:**
   - **Beslutning:** Kontakterne for lyd/notifikationer i "Rest Timer" (Duck music, Beep) er IKKE klikbare på hele rækken.
   - **Begrundelse:** Et utilsigtet fejltryk (f.eks. under svedige forhold) ændrer indstillingen lydløst; manglen på lyd opdages først for sent. Kræv præcis interaktion.

2. **Kompakte Dropdowns:**
   - Menuer til valg af tema og rest-timer åbnes via `ValuePicker`/`ThemePicker` direkte i rækken. Dette holder tætheden i designet (Intentional Density) høj og undgår visuel støj fra unødige dialog-bokse.

3. **Backup Status & Microcopy:**
   - Når der aldrig er taget en backup, vises "Never" i systemets fejl-farve (rød). Dette er direkte og skaber en sense-of-urgency. Der bruges absolutte datoer for tidligere backups, så brugeren selv kan mærke forskellen (frem for "3 days ago").

4. **Sektionsopdeling:**
   - Der anvendes `IndustrialSectionCard` til at gruppere logisk relaterede indstillinger: Appearance, Rest Timer, og Data.
   - Versioninfo er skilt ud og placeret neutralt forneden.

## Action Items / Tjekliste til UI
- [x] Kontroller at `ThemePicker` viser korrekt ikon for `ThemeMode.SYSTEM` (BrightnessAuto frem for et telefonspecifikt ikon).
- [x] Sørg for at Material 3 Switch touch targets på egen hånd fylder mindst 48x48dp, selv uden full-width row-click.
- [x] Hold skærmen fri for session-specifikke indstillinger (fasthold "deliberately short" princippet).

---
*Dette handoff-dokument fungerer som en reference for design-intentioner og UX-standarder for SettingsScreen i IronLog.*
