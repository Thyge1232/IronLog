# Settings — ejerbeslutninger

Truffet af ejeren, ikke af en agent. Skrevet ned fordi de ellers kun findes i en samtale.

---

## 2026-08-13 — Kontakten beholder sin egen trykflade (S3)

**Valgt:** Theme og Default rest åbner deres menu fra hele rækken. `Duck music when rest
ends` gør ikke — den beholder kun selve kontakten.

**Ejerens begrundelse:** en kontakt der kan rammes fra hele rækken, kan slås om ved et
fejltryk midt i en session, og lyden er den ene indstilling hvor det opdages først når den
mangler.

**Konsekvens for specen:** AC5 lukkes for den række på begrundelsen skrevet i koden, ikke
på en ændring. `settings-tryk-duck-efter-runde1.png` udgik af evidenskravene.

**Konsekvens for koden:** S1 kunne dermed ikke løses samme vej for kontakten som for de to
pickere. Den fik i stedet et navn sat direkte på `Switch`. Se implementeringsloggen for
hvad den løsning måler, og hvad den ikke gør.

## 2026-08-13 — Ikonet følger temaet (S2)

**Valgt:** `DarkMode` / `LightMode`, og `BrightnessAuto` for `SYSTEM`.

**Fravalgt:** ét neutralt ikon (`Palette`, `Contrast`), som ellers ville have undgået
spørgsmålet om hvad "følg systemet" ser ud som.

**Agentens valg inden for ejerens:** `BrightnessAuto` frem for `PhoneAndroid`, der siger
"telefon" og ikke "følg telefonen", og frem for `SettingsBrightness`, der læses som
lysstyrke. Ejeren valgte retningen; ikonet for SYSTEM er ikke forelagt dem særskilt, og kan
laves om uden at røre retningen.

## Ikke besluttet — parkeret med disk-spor

**Er About-kortet for meget indpakning?** Et helt kort med hårlinje, titel og 12 dp
polstring om én statisk linje "IronLog 1.0 (1)". Rejst i handoffens §3 under S4 som et
spørgsmål, ikke en defekt. Ikke stillet til ejeren, ikke ændret.

**Skal `IronLogSettingRow` rettes for begge sine forbrugere?** Komponenten bruges også af
`ProgramBuilderScreen.kt` på fem kaldsteder, som har samme mangel. Runde 1 rettede kun
settings' egne kaldsteder, fordi program builderens skærm ikke kunne verificeres i denne
runde. Se handoffens §6.
