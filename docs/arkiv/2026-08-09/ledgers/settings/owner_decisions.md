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

## 2026-08-21 — About-kortet blev en almindelig række (S4)

**Rejst som:** *"Er About-kortet for meget indpakning?"* — et helt kort med hårlinje, titel og
12 dp polstring om én statisk linje "IronLog 1.0 (1)". Stod i handoffens §3 under S4 som et
spørgsmål, ikke en defekt, og var indtil i dag aldrig stillet til ejeren.

**Ejerens valg:** gør det til en almindelig række.

**Fravalgt af ejeren:** at beholde kortet; at fjerne versionslinjen helt.

**Konsekvens for koden:** `IndustrialSectionCard(title = "About")` er væk. Rækken selv står
uændret — det var kun indpakningen der gik. Sektionsoverskriften "About" fulgte med kortet, og
det er regel 26's egen test: den sagde ikke andet end rækken selv siger.

**Det kortet også leverede, og som måtte erstattes:** kortets indre polstring på 16 dp var det,
der gav rækken samme venstrekant som de fire øvrige. Uden kortet flyttede rækken sig 16 dp mod
venstre — præcis den fejl S4 oprindeligt fandt, bare i en ny forklædning. Rækken bærer nu
`Modifier.padding(horizontal = 16.dp)` selv, og justeringen er **målt frem for skønnet**: se
`implementation_log.md` under S4-2026-08-21.

**Status:** `[LUKKET 2026-08-21 — ejerens valg, implementeret]`

## 2026-08-21 — `IronLogSettingRow` for begge forbrugere: manglen findes ikke hos den anden

**Rejst som:** *"Skal `IronLogSettingRow` rettes for begge sine forbrugere?"* Handoffens §6
påstod at komponentens anden forbruger, `ProgramBuilderScreen.kt`, havde **samme mangel** på fem
kaldsteder, og at runde 1 kun rettede settings' egne fordi program builderens skærm ikke kunne
verificeres.

**Afgørelse: der er intet at rette.** Præmissen var forkert — ikke overhalet af senere arbejde,
men **usand allerede da den blev skrevet.**

**Målt af agenten på `agents/pb-kontrast-settingrow` og efterprøvet i kilden:**

- Fire af de fem rækker (`ProgramBuilderScreen.kt:666`, `:702`, `:765`, `:788`) bærer allerede
  `onClick` på selve rækken — `:669` er `onClick = { viewModel.onPeriodizationEditClick() }`. I
  et UI-dump måler de **904 px klikbar bredde** med labelen inde i den klikbare nodes undertræ,
  altså præcis den bredde settings *fik* af runde 1.
- Den femte (`:722`, Rotation length) er ikke klikbar **med vilje**: den er stepper-analogien til
  kontakten, med to `IconButton`s der selv hedder `Shorter rotation` / `Longer rotation`.

**Retningen er omvendt af §6's antagelse.** `IronLogSettingRow.kt`s egen dokkommentar siger:
*"Written for the program builder's command-centre rows (PB8) and promoted here when the settings
screen needed the same shape (AC3/AC4)."* `git log -S` peger på `082a2eb` (2026-08-12);
settings-handoffens §6 er fra 2026-08-13. Program builderen var **kilden** til mønstret, ikke en
efternøler der manglede det.

**Ingen kode ændret, i nogen af de to træer.** Grenen `agents/pb-kontrast-settingrow` afsluttede
uden rettelse, og `ProgramBuilderScreen.kt` er ikke rørt herfra.

**Kandidatfund, ikke bygget** (regel: runden bliver ikke bredere): handoffens AC5 kræver at en
ikke-klikbar række har en skreven begrundelse i koden. `ProgramBuilderScreen.kt:722` har ingen.
Filen er en anden skærms, så det er en note til dens ejer — ikke en opgave her.

**Status:** `[LUKKET 2026-08-21 — manglen findes ikke i program builderen; efterprøvet i kilden]`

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

## 2026-08-21 - Ejerbeslutning for skærm: `settings` (#BK-Q3)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Konflikt/Tvetydighed:** hvad en import skal gøre ved en `dbVersion` der ikke er appens egen.
  BK-04 gav feltet det rigtige tal og lod med vilje være at give det en læser: *"Det er en anden
  beslutning ... og den er ejerens."*
- **Ejerens valg:** **afvis kun nyere, tillad ældre.**
- **Fravalgt af ejeren:** at advare ved begge og importere alligevel; at afvise alt der ikke
  matcher præcist; at lade feltet stå uden læser.
- **Begrundelse (ejerens):** en fil fra et NYERE skema kan bære felter appen ikke kender, og
  `restore()` rydder hver eneste tabel før den indsætter. En delvist forstået import på en rigtig
  træningshistorik er ikke noget man ruller tilbage. Opad dækker Room-migrationerne allerede.
- **Efterprøvet før noget blev bygget** — at feltet virkelig ingen læser havde:
  `grep -rn "dbVersion" app/src --include=*.kt` gav **fem hits**: erklæringen
  (`BackupPayload.kt:17`), skrivestedet (`BackupRepository.kt:39`) og tre i
  `BackupExportIntegrityTest.kt`. `grep -rn "\.dbVersion" app/src/main --include=*.kt` gav
  **nul**. Søgningen er beviset, ikke konklusionen.
- **Implementering:** `BackupTooNewException(fileDbVersion, appDbVersion)` kastes i
  `importBackup` **før** `restore(payload)`, så en afvist fil efterlader databasen urørt.
- **Status:** `[LUKKET 2026-08-21 — ejerens valg, implementeret]`

## 2026-08-21 - Ejerbeslutning for skærm: `settings` (#BK-Q3, ordlyden)

- **Konflikt/Tvetydighed:** hvad beskeden til brugeren skal sige. Ejeren afgjorde **adfærden**,
  ikke sætningen — og en sætning der ændrer hvad appen fortæller brugeren, er ejerens.
- **Autonom Beslutning:**

  > **This backup is from a newer version of IronLog (database 42, this app has 41). Update the
  > app, then try again.**

  Samme kanal og samme `SnackbarDuration.Long` som `BACKUP_NOT_VERIFIED`, og samme tredeling:
  hvad der skete, hvad det betyder, hvad man gør.
- **Fravalgte alternativer:**
  - *"Restore failed: backup schema 42 is newer than this build's 41"* — den nuværende generiske
    gren ville have produceret præcis den. Den lækker en intern undtagelsesbesked og siger ikke
    hvad man gør.
  - Uden tallene, kun *"from a newer version"* — fravalgt fordi **ejeren selv bygger denne app**.
    Uden de to tal er der ikke noget de kan slå op; med dem kan de se om det er deres egen
    ældre build der kører.
  - En dialog frem for en snackbar — skærmen har allerede sin dialog reserveret til selve
    restore-bekræftelsen, som er den destruktive handling.
- **Konsekvens:** ordlyden ligger som `backupTooNewMessage()` i `BackupViewModel.kt` og
  refereres ét sted, så en ændring ikke river testen i stykker. Regel 28: `%d` gennem
  `Locale.US`.
- **Status:** `[LUKKET 2026-08-27 — godkendt af ejer: teknisk skema-fejlmeddelelse godkendt]`

## 2026-08-21 — BK-Q4: ejerens filer bliver liggende

**Rejst som:** ejerens backup-fil af 2026-08-13 findes kun i repareret form ved siden af
originalen, i `C:\Users\thyge\Downloads`.

**Ejerens valg:** lad filerne være, luk posten.

**Ingen filer i `C:\Users\thyge\Downloads` er læst, flyttet, omdøbt eller rørt** — hverken i
runden der rejste posten eller i denne. Mappen ligger uden for repoet, og ingen agent har
adgang til den.

**Status:** `[LUKKET 2026-08-21 — ejerens filer, uden for repoet; ingen agent har adgang]`
