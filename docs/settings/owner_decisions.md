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

## 2026-08-17 - Ejerbeslutning for skærm: `settings` (#BK-Q1)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Konflikt/Tvetydighed:** Ordlyden af den besked brugeren ser, når en backup blev skrevet men
  ikke kunne verificeres. Handoffen markerer den `[FORSLAG — ejerens ordlyd]` og beder builderen
  foreslå.
- **Autonom Beslutning:**

  > **Backup could not be verified — do not rely on this file. Try again, or pick a new file.**

  Vist i den eksisterende snackbar med `SnackbarDuration.Long`, samme kanal som `Backup complete`.
  `lastBackupAt` stemples ikke, så Data-kortet og linjen efter sessionen bliver ved med at vise den
  forrige backup — eller "No backup taken". De to udsagn modsiger dermed ikke hinanden.
- **Fravalgte alternativer:**
  - *"Backup failed"* alene — usandt på den ene måde der betyder noget: filen **findes**, den er
    bare ikke til at stole på. En bruger der læser "failed" leder efter en fil der ikke blev
    skrevet, i stedet for at kassere en der blev.
  - *"Backup complete, but could not be verified"* — leder med det ord der beroliger. Beskeden
    findes for at forhindre præcis den læsning.
  - Den tekniske årsag i beskeden (`Extra data: line 200412 column 9`) — den står stadig i
    `BackupVerificationException`, men hører ikke i en snackbar mellem to sæt.
  - En dialog frem for en snackbar — ville være det eneste sted i appen hvor en eksportfejl
    blokerer, og skærmen har allerede sin dialog reserveret til restore, som er den destruktive
    handling.
- **Begrundelse:** tre ting i én linje på 87 tegn: hvad der skete, hvad det betyder, hvad man gør.
  Ingen af de tre kan udelades, og "do not rely on this file" er den halvdel af beskeden der
  forhindrer det dyre udfald — at nogen gemmer filen og opdager problemet den dag den skal bruges.
  Det var netop hvad der skete med 2026-08-13-filen.
- **Konsekvens:** ordlyden ligger som `internal const val BACKUP_NOT_VERIFIED` i
  `BackupViewModel.kt` og refereres af testen frem for at være gentaget der, så en ændring af
  ordlyden er ét sted og river ingen test i stykker.
- **Status:** `[LUKKET 2026-08-19 — ejeren godkendte ordlyden]`. Sætningen står som den blev foreslået. Den bliver dermed appens svar i den ene tilstand hvor en fil FINDES og ikke kan bruges, og "do not rely on this file" er den halvdel der forhindrer det dyre udfald — at nogen gemmer den og opdager problemet den dag den skal bruges, hvilket er præcis hvad 2026-08-13-filen gjorde. Ordlyden ligger som `BACKUP_NOT_VERIFIED` ét sted, så en senere ændring ikke river testen i stykker.

## 2026-08-17 - Ejerbeslutning for skærm: `settings` (#BK-Q2)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Konflikt/Tvetydighed:** Om verifikationen skulle bruge en billigere variant end en fuld typet
  afkodning, hvis prisen for at læse 6 MB tilbage viste sig mærkbar.
- **Autonom Beslutning:** fuld typet `decodeFromString` beholdt, med et længde-check foran.
- **Fravalgte alternativer:** `parseToJsonElement`, som handoffen selv pegede på. **Målt: den er
  ikke billigere** — 27-39 ms mod 30-41 ms, og 33 MB heap mod 17 MB. Målingen og metoden står i
  `implementation_log.md` under BK-Q2.
- **Begrundelse:** valget er teknisk, ikke et produktvalg — begge varianter opfylder
  acceptkriteriet, og den ene er målt dyrere. Ført her fordi handoffen bad om at valget blev
  begrundet.
- **Konsekvens:** hver eksport koster ~33 ms mere på en desktop-JVM. Faktoren på ejerens telefon er
  `[UMÅLT]`; den kan kun måles med instrumentering, som er forbudt i dette område.
- **Status:** `[LUKKET 2026-08-19 — ejeren godkendte]`. Fuld typet `decodeFromString` beholdt. Valget var teknisk og allerede afgjort på en måling: alternativet `parseToJsonElement` er ikke billigere (27-39 ms mod 30-41 ms, 33 MB heap mod 17 MB). Prisen på ejerens telefon er fortsat `[UMÅLT]` — den kræver instrumentering, som er forbudt i dette område.

## Ikke besluttet — stadig ejerens

**BK-Q3: hvad en import skal gøre ved en ældre `dbVersion`.** Feltet skriver nu det rigtige tal,
men har fortsat **ingen læser**, og runden har med vilje ikke givet det en. Det er handoffens eget
"ikke i denne runde".

**BK-Q4: ejerens fil af 2026-08-13** findes kun i repareret form ved siden af originalen. Ingen
filer i `C:\Users\thyge\Downloads` er læst, flyttet eller rørt i denne runde.
