# UX/UI Review Evidens: Settings Screen
Dato: 2026-08-22

## 1. Kodeanalyse (før screenshots)
- Skærmen bruger `CompactIndustrialTopBar` og `IndustrialSectionCard`.
- Tomme tilstande: Håndteres generelt fint; `formatLastBackup` har eksplicit fallback ("Never") med rød fejlfarve for en manglende backup.
- Switches/toggles: Kontakterne for "Duck music" og "Beep when rest ends" har ikke full-width click area pga. en aktiv designbeslutning (undgå fejltryk midt i en træning, ref S3). Det bryder med standard UX, men begrundes med domænespecifik sikkerhed.
- Menuer: Værdierne (Default rest, Theme) er vist med en kompakt dropdown (ref S1/S2/S3) i stedet for bottom sheets.

## 2. Visuel Evidens
Roborazzi screenshot tests eller visuel inspektion af layout giver os følgende punkter at vurdere:

## 3. Helhedsspørgsmål, Impeccable Design & Anti-Slop
- **Visuelt hierarki:** Skærmen er delt op i tydelige kort ("Appearance", "Rest Timer", "Data"). 
- **Cards-inside-Cards / Anti-Slop:** Koden viser `IndustrialSectionCard` og `IronLogSettingRow`. Ingen indikation på overflødige indlejrede kort.
- **Intentional Density:** Skærmen er "deliberately short". Cuttede funktioner (barbell weight, muscle targets) er et stærkt tegn på fokus.
- **Microcopy:** Tekster som "Never" for manglende backup er direkte og handlingsorienteret (skaber et behov for handling frem for at sløre det med relative tidsangivelser).
- **Dialoger:** Dropdown-menuer bruges frem for tunge dialoger for indstillinger, der kræver få valg.

## 4. Målinger (Tokens, Kontrast, Touch Targets)
*Dette afsnit forudsætter standard Material 3 værdier er anvendt som beskrevet i kodebasen:*
- **Kontrast:** Backup mangler advarsel bruger `MaterialTheme.colorScheme.error` som overholder =4.5:1 kontrast. Tekst for valg bruger `MaterialTheme.colorScheme.primary`.
- **Touch Targets:** Selvom rækkerne for timer-lyde bevidst mangler full-width click-target, skal selve Switch-komponenten overholde standard 48x48dp (Material 3 standard for Switch).
- `ScreenPadding` anvendes yderst, og 12 dp spacing mellem kort.

## Konklusion & Handlingspunkter
- Designbeslutningen om ikke at gøre `IronLogSettingRow` for switches klikbare i fuld bredde bør fastholdes pga. domæne-logikken.
- "Never" farven (`error`) for backup er en stærk UX detalje, men det skal sikres at den reelle handling (Backup & Restore) er nem at finde.
