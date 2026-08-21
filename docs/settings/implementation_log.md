# Settings — implementeringslog

Én post pr. behandlet ID, også for dem der fravælges. Builderens fil.

---

## Runde 1 — 2026-08-13

Spec: `handoffs/settings-handoff.md` v2. Én produktionsfil ændret:
`app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`.

**Gemt i:** `app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`

### S3 + S1 (Theme, Default rest) — klikket flyttet fra pickeren til rækken

`expanded` er hejst op til kaldstedet; `ValuePicker` og `ThemePicker` tager nu `expanded` og
`onDismiss` som parametre og ejer ikke længere et klik. Rækken får `onClick`.

Det lukker begge ID'er med samme ændring, og S1 uden en eneste semantik-modifier: når
klikket sidder på rækken, ligger labelen inde i den klikbare nodes undertræ. Det er præcis
den struktur `Backup & Restore` allerede havde, og som er grunden til at den række virker.

Målt i `dump-efter-runde1.xml`:

| | Før | Efter |
| --- | --- | --- |
| Theme, klikbar bredde | 214 px (77,8 dp) | 904 px (328,7 dp) |
| Default rest, klikbar bredde | 213 px (77,5 dp) | 904 px (328,7 dp) |
| "Theme" i kontrollens undertræ | nej, søskende | ja |
| "Default rest" i kontrollens undertræ | nej, søskende | ja |

Caretens `contentDescription = "Change"` er fjernet. Den var et navn fordi caret'en var
kontrollen; nu er rækken kontrollen, og caret'en er dekoration.

### S1 (kontakten) — navn sat direkte på Switch

`Modifier.semantics { contentDescription = "Duck music when rest ends" }`. Kunne ikke løses
som de to andre: rækken skal ikke være klikbar (ejerens afgørelse), så labelen kan ikke
bringes ind i kontrollens undertræ ved at flytte klikket.

**Hvad målingen viser, og hvad den ikke viser.** Før havde kontaktens undertræ ingen tekst
overhovedet. Efter bærer en node inde i kontakten navnet:

```
CLICK CHECK t='' d='' [849,821][992,953]
    t='' d='Duck music when rest ends' [849,843][992,931]
```

Bemærk at teksten sidder på et BARN af den afkrydselige node, ikke på noden selv — `Switch`
lægger sin `toggleable` uden om den modifier kaldstedet sender ind, så min semantik havner
indeni. AC1 v2 er formuleret som "bærer selv et content-desc", og det gør den strengt taget
ikke. Den er opfyldt efter kriteriets egen målestok — navnet er inde i kontrollen og ikke
en søskende — men bogstaven halter, og det står her frem for at blive glattet ud.

**Dette er verificeret i tilgængelighedstræet, ikke med TalkBacks stemme.** Samme
begrænsning som ai-studios A17. Vil man vide hvad der faktisk bliver læst op, kræver det
TalkBack slået til på ejerens telefon, og det er ikke gjort.

`checkable=true` og `checked` overlevede (AC2).

### S2 — ikonet følger tilstanden

`when (state.themeMode)` → `BrightnessAuto` / `LightMode` / `DarkMode`. Efterprøvet at alle
tre findes i `material-icons-extended` 1.7.8's kildejar før de blev brugt.

Tre screenshots, ét per tilstand: `settings-tema-{system,light,dark}-efter-runde1.png`.

### S4 — About-rækken bruger nu IronLogSettingRow

Med `Icons.Default.Info`. Målt: "IronLog" begynder ved x=166 px (var 88), altså samme kant
som de fire andre labels. Rækkehøjden er 48 dp (var ca. 33).

### Ikke i specen — højrekanten rettede sig selv, og det blev målt bagefter

Pickerens `padding(horizontal = 12.dp)` sad der for at give det klikbare pill-område luft.
Da klikket flyttede, forsvandt polstringen med det, og caret'en rykkede 12 dp mod højre.

Det viste sig at lukke en skævhed ingen havde skrevet op: caret'en og chevronen sluttede
ikke samme sted. Målt på pixels i før- og efter-billedet, krydstjekket mod dumpet, hvor
"Dark"-tekstens højre kant flyttede 898 → 931 px:

| | Caret højre kant | Chevron højre kant | Forskel |
| --- | --- | --- | --- |
| Før | x=942 | x=973 | 31 px = 11,3 dp |
| Efter | x=975 | x=973 | 2 px = 0,7 dp |

De 2 px er antialiasing på to forskellige glyffer, ikke en rest af fejlen.

Det er en bivirkning, ikke en beslutning — den er logget her fordi den ikke stod i specen,
og fordi den ellers ville dukke op som en uforklaret forskel i næste rundes review.

### Test

Ingen nye tests. Ingen af de fire ændringer rører `SettingsViewModel`, og der findes
fortsat ingen `SettingsViewModelTest` — hullet står i handoffens §4.

`./gradlew testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL**, 668 tests, 0 fejl.
`docs/baseline.md` er uændret, hvilket er korrekt: tallet er ikke flyttet.

### Ét værktøjsproblem, ikke et kodeproblem

Den nye worktree kunne ikke bygge: `SDK location not found`. `ANDROID_HOME` findes på
User-scope, men var ikke arvet ind i sessionens skaller, og `local.properties` er
gitignoreret og følger derfor ikke med en `git worktree add`. Løst ved at kopiere
`repo/local.properties` ind.

Det er anden worktree i træk hvor det sker. Det hører hjemme i CLAUDE.md's regel 19c, som
lister to omkostninger ved en ny worktree og ikke denne — men den fil er ejerens at ændre,
og den ændring er ikke lavet her.

---

## Runde 2 — 2026-08-17 — PR-15 backup-integritet

Spec: `handoffs/settings-handoff-backup-integrity.md` v1. **Kun den handoff er rørt; ingen andre
handoffs i træet er behandlet som opgave.**

Skill: `ui-builder`, **læst fra disk** (`.claude/skills/ui-builder/SKILL.md`) frem for kaldt, jf.
husreglernes punkt 0. Fravalgt: `ux-review` (runden diagnosticerer ikke en skærm, den bygger en
færdig spec), `ux-qa` (kører efter builderen, ikke som den), `ui-measure` (rundens måling er tid og
bytes, ikke kontrast eller px), `run-ironlog` (ingen enhedskørsel — se nedenfor),
`training-product-review` (skriver aldrig kode).

`docs/settings/owner_decisions.md` er læst. **Ingen af dens poster rører backup:** de handler om
`Duck music`-kontaktens trykflade (S3), tema-ikonet (S2) og to parkerede spørgsmål om About-kortet
og `IronLogSettingRow`. Der findes ingen stående beslutning imod denne runde.

### Præmissen efterprøvet før noget blev bygget

Alle fire fund i handoffen er verificeret i kilden, ikke antaget:

| Påstand | Efterprøvet |
| --- | --- |
| F1 `openOutputStream` uden mode | `BackupRepository.kt:42` — ja, ét argument |
| F2 dato alene i filnavnet | `BackupScreen.kt:101` — ja, `LocalDate.now()` |
| F3 stempling på ikke-kastet write | `BackupViewModel.kt:36`, inde i `onSuccess` — ja |
| F4 `dbVersion` hardkodet 32, Room på 39 | `grep -rn "dbVersion" app/src --include=*.kt` → **ét hit**, `BackupPayload.kt:17`. `AppDatabase.kt` `version = 39` |

`PR-15` er desuden fundet i sin kilde (`docs/product-review/2026-08-17-product-review.md:126`),
prioritet Critical, med samme diagnose.

---

## [2026-08-17] - Implementering: `settings` (#BK-01)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Critical
- **Problem:** Skrivningen afkorter ikke. En kortere eksport oven i en længere fil lader halen stå.
- **Tilvalgt løsning:** `openOutputStream(uri, "wt")`.
- **Fravalgte alternativer:** `openAssetFileDescriptor(uri, "wt")` med eksplicit `setLength(0)` —
  flere trin, samme afhængighed af at provideren adlyder, og den løser stadig ikke det tilfælde
  BK-02 dækker. Fravalgt.
- **Acceptkriterier adresseret:** AC1.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`
- **Verifikation — AC1 har været RØD.** Testen blev skrevet og kørt **før** rettelsen, mod uændret
  produktionskode:

  ```
  BackupExportIntegrityTest > a short export written over a long one leaves a file that parses FAILED
      java.lang.AssertionError: file did not shrink — the old tail is still there: 65374 -> 65374
  ```

  Fikstureringen er ejerens fil i lille format: en lang eksport på 65.362 tegn, en kort på 464
  ovenpå, og filen er stadig 65.374 bytes bagefter — knap 65 kB hale efter det nye dokument.
  Efter rettelsen: grøn, filen krymper, og `decodeFromString` kommer igennem.

  Fejlen kan kun reproduceres mod en fake med SAF's rigtige mode-semantik. En relaxed mockk-strøm
  har ingen filtilstand og kan hverken bevare en hale eller fjerne den. `FakeSafFile` (i testfilen)
  modellerer netop det ene: `"w"` overskriver på stedet og bevarer resten, `"t"` i moden nulstiller
  først.
- **Resterende risiko:** ingen kendt. Den ene tilbageværende — at provideren ignorerer `"wt"` — er
  BK-02's, og er dækket nedenfor.

## [2026-08-17] - Implementering: `settings` (#BK-02)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High — **og rundens vigtigste ID**, jf. handoffens egen formulering: BK-01 fjerner
  den kendte årsag, BK-02 fanger den næste.
- **Problem:** `lastBackupAt` blev stemplet fordi `write` ikke kastede. En fil kan skrives uden fejl
  og alligevel være uigenkaldelig — det er præcis hvad der skete med 2026-08-13-filen.
- **Tilvalgt løsning:** `BackupRepository.verifyWritten(uri, text)` kaldes efter skrivningen, inde i
  `exportBackup`s `runCatching`. Den åbner filen igen, læser den, sammenligner længden med det
  skrevne, og afkoder med **samme `Json`-instans og samme kald** som `importBackup` bruger. Fejler
  noget af det, kastes `BackupVerificationException`, og `exportBackup` returnerer `failure`.
  `BackupViewModel` skelner den fra enhver anden fejl og viser `BACKUP_NOT_VERIFIED`.
  `setLastBackupAt` ligger i `onSuccess` og nås derfor ikke.
- **Afvigelse fra handoffens bogstav, med begrundelse.** Action-tabellen sætter komponenten til
  `BackupViewModel`. Verifikationen er lagt i repositoriet, fordi ViewModel'en hverken har
  `ContentResolver` eller `Json`-instansen — at give den begge ville skabe en **anden** definition
  af den samme afkodning, én fil fra den der findes. Det er husreglernes punkt 6 og CLAUDE.md's
  regel 14. Måltilstanden er uændret opfyldt: `lastBackupAt` stemples først når filen er læst
  tilbage og har parset.
- **Hvordan jeg sikrer mig, at afkortningen faktisk skete** (handoffens eksplicitte krav):
  **længden verificeres efter skrivning.** `readBack.length != written.length` kastes som sin egen
  fejl, uafhængigt af afkodningen. Det er den check der navngiver afkortning direkte — en provider
  der accepterede `"wt"` og skrev på stedet alligevel, efterlader en fil der er længere end det
  skrevne. Dækket af testen `an export whose provider ignores the truncate mode is reported as
  unverified`, som stubber præcis den provider. Afkodningen ville også fange det (den kræver EOF),
  men den siger "Extra data" hvor længdecheck'et siger hvor mange tegn der er for meget.
- **Fravalgte alternativer:**
  1. **Kun længdecheck.** Billigere, men fanger ikke en fil der har den rigtige længde og alligevel
     er ødelagt (afbrudt sync, tegnsætfejl). Dækket af testen `an export that reads back as
     something other than the payload is reported as unverified`.
  2. **`Json.parseToJsonElement` frem for typet afkodning** — handoffens eget forslag til en
     billigere variant. **Målt og fravalgt: den er ikke billigere.** Se BK-Q2 nedenfor.
  3. **`decodeFromStream`** (eksperimentel) — sparer en streng, men er ikke det kald `importBackup`
     laver, og pointen med verifikationen er at den fejler præcis hvor en gendannelse ville fejle.
- **Acceptkriterier adresseret:** AC2, AC3.
- **Filer ændret:**
  `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`,
  `app/src/main/java/com/example/mymenuapp/data/backup/BackupViewModel.kt`
- **Rækkevidde — hvem NÅR den nye besked.** Ikke bare hvor den står:
  `BackupRepository.kt:79` kaster → `exportBackup`s `runCatching` → `Result.failure` →
  `BackupViewModel.kt:49` sætter `BACKUP_NOT_VERIFIED` på `uiState.message` →
  `BackupScreen.kt` `LaunchedEffect(uiState.message)` → `snackbarHostState.showSnackbar(..., Long)`
  → `SnackbarHost` i `Scaffold`. Skærmen nås: `TrainingProgramNavHost.kt:123` rendrer `BackupScreen`
  på `Screen.Backup`, og ruten **sættes** af `onNavigateToBackup` (`:57` og `:128`), som
  `SettingsScreen.kt:174` binder til rækken `Backup & Restore`. Eksporten startes af
  `backupLauncher`-callbacket, `BackupScreen.kt:63` → `viewModel.onBackupUri(it)`.
  `grep -rn "exportBackup" app/src --include=*.kt` viser **én** produktionskalder
  (`BackupViewModel.kt:39`) — ingen anden vej ind, og ingen automatisk backup der kunne omgå
  verifikationen.
- **Resterende risiko:** verifikationen læser gennem den samme `ContentResolver` som skrev. En
  provider med sit eget skrive-cache kunne i teorien servere det skrevne fra hukommelsen frem for
  fra disk. Ikke efterprøvet — det ville kræve enheden, og runden er unit-only af sikkerhedshensyn.

## [2026-08-17] - Implementering: `settings` (#BK-03)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** `ironlog-backup-${LocalDate.now()}.json` foreslår samme navn hele dagen.
- **Tilvalgt løsning:** `backupFileName(LocalDateTime)` i `BackupScreen.kt`, format
  `ironlog-backup-yyyy-MM-dd-HHmmss.json`.
- **Fravalgte alternativer:** `HHmm` uden sekunder — to eksporter i samme minut er sjældne, men de
  er præcis dem der sker når den første fejlede og brugeren prøver igen, altså netop det tilfælde
  BK-03 findes for. Et løbenummer (`-2`) fravalgt: det kræver at appen kender mappens indhold,
  hvilket den ikke gør.
- **Evnen til at vælge en eksisterende fil er urørt** (handoffens krav) — `CreateDocument`-kontrakten
  er uændret, kun det foreslåede navn er skiftet.
- **Acceptkriterier adresseret:** AC4.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/data/backup/BackupScreen.kt`
- **Verifikation:** `BackupFileNameTest` (2). Formatteren tager `Locale.US` eksplicit, jf. CLAUDE.md
  regel 28. **Det er dog IKKE dækket af en test, og det siges her frem for at blive glattet ud:**
  `BACKUP_FILE_STAMP` er en top-level `val`, initialiseret ved klasseindlæsning, så en test der
  sætter `Locale.setDefault("da-DK")` i sin krop ville være grøn uanset om `Locale.US` stod der.
  En test der ikke kan fejle, beviser intet — den er derfor ikke skrevet.
- **Resterende risiko:** ingen. Navnet er et forslag i systemets filvælger; brugeren kan stadig
  skrive hvad som helst.

## [2026-08-17] - Implementering: `settings` (#BK-04)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** `dbVersion` har stået på literalen 32 siden v32. Room står på 39.
- **Tilvalgt løsning:** `dbVersion = db.openHelper.readableDatabase.version` i `exportBackup`.
- **Fravalgte alternativer:** en delt `const val DB_VERSION = 39` brugt både i `@Database(version=)`
  og i payloaden. Ét sted at rette, men den siger hvad koden **mener** databasen er; handoffen beder
  om den faktiske. `readableDatabase.version` læser `PRAGMA user_version` fra den fil der er åben.
- **Defaultværdien er IKKE ændret** (handoffens krav): `BackupPayload.dbVersion` står stadig på 32,
  fordi det er sandt for de filer der mangler feltet.
- **Feltet har fortsat ingen læser, og runden har ikke givet det en** — det er BK-Q3 og ejerens.
- **Acceptkriterier adresseret:** AC5, AC6.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`
- **Resterende risiko:** `readableDatabase` åbner databasen hvis den ikke allerede er åben. Kaldet
  ligger på `ioDispatcher` og følger samme mønster som `restore`s eksisterende
  `writableDatabase`-brug.

## [2026-08-17] - BK-Q2: prisen for verifikationen, MÅLT

Handoffen krævede et tal. Målt på en midlertidig benchmark i `test`-kildesættet, kørt to gange, og
**slettet igen bagefter** — en timing-assertion i suiten ville være flaky på en delt maskine og
bevogte ingenting. Metoden: en `BackupPayload` bygget i ejerens proportioner fra handoffens F1-tabel
(7.801 sæt, 463 workouts, 3.704 planned exercises, 152 øvelser, 11 muskelmål), som koder til
**6.431.633 bytes** — 3 % fra ejerens rigtige 6.234.998. Tre opvarmningsrunder, derefter fem
målinger af hver.

| | ms (5 kørsler) |
| --- | --- |
| `encodeToString` — betales allerede i dag | 25, 22, 25, 20, 22 |
| **read-back + `decodeFromString` — det BK-02 lægger til** | **35, 33, 32, 41, 40** |
| `parseToJsonElement` — handoffens "billigere variant" | 39, 37, 37, 34, 27 |

| | MB |
| --- | --- |
| Heap-delta, én `decodeFromString` | 17 |
| Heap-delta, én `parseToJsonElement` | 33 |

**Valget: den fulde typede afkodning beholdes.** Den foreslåede billigere variant er målt til at
være **lidt langsommere og dobbelt så dyr i hukommelse** — `JsonObject`/`JsonArray` bygger en
generisk træstruktur af maps og bokse, hvor serializeren streamer direkte ind i data-klasser. Der
findes altså ikke en billigere variant her, og den "dyre" er samtidig den eneste der fejler præcis
hvor en gendannelse ville fejle.

~33 ms lagt til en eksport der i forvejen læser 7.801 rækker ud af SQLite, koder 6,4 MB og skriver
dem gennem SAF. Brugeren ser en `Working`-indikator imens.

**Forbeholdet, sagt højt:** dette er en desktop-JVM med JIT varmet op, ikke ART på ejerens telefon.
Faktoren derimellem er `[UMÅLT]` og forbliver det i denne runde — at måle den kræver instrumentering
på enheden, som er forbudt. **Forholdet mellem tallene er derimod det, valget hviler på**, og det er
ikke platformafhængigt på nogen måde jeg kan se: `parseToJsonElement` laver strengt mere arbejde.

## [2026-08-17] - Verifikation, hele runden

```
./gradlew cleanTestDebugUnitTest testDebugUnitTest   BUILD SUCCESSFUL
./gradlew assembleDebug                              BUILD SUCCESSFUL
./gradlew verifyDesign                               BUILD SUCCESSFUL
./gradlew printTestCount   tests=849 failures=0 errors=0 skipped=0 suites=64, results just now
```

**`verifyDesign` er kørt, selv om runden næppe krævede den.** BK-02's fejlbesked ændrer ingen
skærmtilstand — den går gennem `uiState.message`, den samme kanal `Backup complete` og
`Restore failed` allerede bruger, og rendres af den `SnackbarHost` der stod der i forvejen. Den
eneste UI-fil runden rører (`BackupScreen.kt`) ændrer kun det navn der sendes til systemets
filvælger. Tasken blev kørt alligevel, fordi den er billig, og fordi påstanden "ingen pixels flyttede
sig" er værd at have målt frem for hævdet. `verifyRoborazziDebug` er grøn, inkl.
`BackupAgeLineScreenshotTest`, og `git status app/src/test/screenshots/` er tom — **nul goldens
rørt**.

**Testtal: +13.** Målt ved at flytte de tre nye testfiler ud af træet og køre suiten tvunget
(`836 / 61 suites`), derefter med dem inde (`849 / 64 suites`) — ikke ved at trække fra.
`docs/baseline.md` har fået rækken med `+13` og det absolutte felt som `—`.

**Ingen enhedskørsel.** Runden rører backup og restore, og enhver instrumentering i det område er
forbudt efter 2026-08-12. `importBackup` er ikke kørt mod nogen database, hverken rigtig eller
in-memory: **restore-stien er slet ikke ændret** i denne runde, og de eksisterende
`BackupRepositoryTest`-tests af den kører mod mockede DAO'er som før. Ejerens filer i
`C:\Users\thyge\Downloads` er ikke læst, flyttet eller rørt.

### Én eksisterende test rettet, ingen slettet

`BackupRepositoryTest.export fails cleanly when the output stream cannot be opened` stubbede
`openOutputStream(any())`. BK-01 flytter kaldet til to-argument-overloadet, som stubben ikke
matcher — testen ville derfor være blevet grøn på en relaxed mock i stedet for på den gren den
hedder efter. **Stubben er rettet til overloadet; assertionen er uændret.**

### Kandidatfund — IKKE bygget, jf. husregel 5

1. **`BackupViewModel`s beskeder er strenge i koden, ikke string resources.** Gælder alle fire
   (`Backup complete`, `Restore complete — restart recommended`, og de to fejl). Jeg fulgte filens
   eksisterende mønster frem for at flytte én af fire ud. `BACKUP_NOT_VERIFIED` er dog hejst til en
   `internal const`, så testen kan referere den frem for at gentage ordlyden.
2. **`importBackup` verificerer ikke noget før den sletter.** `restore` rydder samtlige tabeller
   inde i transaktionen; afkodningen sker før, så en ulæselig fil når aldrig dertil. Men en fil der
   afkoder til en **tom** payload rydder databasen og indsætter ingenting. Ikke i denne rundes
   scope, og det er en beslutning om adfærd, ikke en fejlrettelse.
3. **`formatVersion` har samme form som `dbVersion` havde:** literal `1`, ingen læser
   (`grep -rn "formatVersion" app/src --include=*.kt` → **ét hit**, `BackupPayload.kt:15`). Den er
   ikke forkert i dag, i modsætning til `dbVersion`, så den er ladt urørt.
4. **Der findes fortsat ingen `SettingsViewModelTest`.** Hullet stod allerede i runde 1's log.

**Gemt i:**
- `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`
- `app/src/main/java/com/example/mymenuapp/data/backup/BackupViewModel.kt`
- `app/src/main/java/com/example/mymenuapp/data/backup/BackupScreen.kt`
- `app/src/test/java/com/example/mymenuapp/data/repository/BackupExportIntegrityTest.kt`
- `app/src/test/java/com/example/mymenuapp/data/repository/BackupRepositoryTest.kt`
- `app/src/test/java/com/example/mymenuapp/ui/screens/backup/BackupViewModelTest.kt`
- `app/src/test/java/com/example/mymenuapp/ui/screens/backup/BackupFileNameTest.kt`
- `docs/baseline.md`
- `docs/settings/implementation_log.md`
- `docs/settings/owner_decisions.md`

---

## 2026-08-21 - Implementering: `settings` (#S4-2026-08-21 — About-kortet blev en række)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff.md` (§3 under S4 rejste spørgsmålet;
  ejeren afgjorde det 2026-08-21, se `owner_decisions.md`)
- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** et helt `IndustrialSectionCard` — hårlinje, titel "About" og 12 dp polstring — om
  én statisk linje `IronLog 1.0 (1)`.
- **Tilvalgt løsning:** kortet fjernet. `IronLogSettingRow` står nu direkte i skærmens ydre,
  scrollende `Column` med `Modifier.padding(horizontal = 16.dp)`. Rækken selv er uændret.
- **Fravalgte alternativer:**
  - Beholde kortet uden titel — hårlinjen og de 12 dp ville stadig indramme én linje, og et kort
    uden overskrift læses som en gruppe med ét medlem.
  - Flytte rækken ind i `Data`-kortet — den hører ikke til data, og et forkert hjem er værre end
    intet kort.
  - Lade rækken stå uden vandret polstring — **prøvet og forkastet på en måling**, se nedenfor.
- **Den måling der ændrede løsningen.** Kortets indre `padding(start = 16.dp)` var det, der gav
  About-rækken samme venstrekant som de øvrige. Uden kortet ville rækken rykke 16 dp mod venstre —
  præcis den fejl S4 oprindeligt fandt (håndrullet Row, 88 px mod 166 px). Derfor bærer rækken nu
  polstringen selv.
- **Og målingen fangede en fælde i sig selv.** Første udgave af assertionen sammenlignede
  `onNodeWithText("IronLog")` mod `onNodeWithText("AI data export")` og **fejlede**:
  `expected:<32.0> but was:<60.363636>`. Det var ikke en fejljustering. En **klikbar** række
  merger sin semantik, så `onNodeWithText` returnerer hele `Row`en for de klikbare (32,0 dp =
  rækkens origo) og den bare `Text` for de ikke-klikbare (60,36 dp = origo + 18 dp ikon + 10 dp
  spacer). Assertionen sammenlignede to forskellige slags noder. Rettet til at måle mod
  `Beep when rest ends` — også en ikke-klikbar række, også inde i et kort — og begge måler
  60,36 dp, altså samme origo på 32,0 dp. Havde jeg nøjedes med at udlede de 16 dp i hovedet,
  var både fejlen og dens forklaring gået upåagtet hen.
- **Acceptkriterier adresseret:** ejerens valg af 2026-08-21. S4s oprindelige krav om samme
  venstrekant som de øvrige rækker er nu **assertet** frem for påstået.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`
  - `app/src/test/java/com/example/mymenuapp/screenshots/SettingsScreenshotTest.kt` (ny)
  - `app/src/test/screenshots/settings-light.png`, `settings-dark.png` (nye goldens)
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` grønne. `verifyDesign` fejler med
  **de samme 6 goldens som `e2adc91` bar i forvejen** (AiCoachStudio × 3, OverallCard × 2,
  LargeFontWrap × 1) — ingen af dem denne rundes; rundens egne to nye goldens består.
- **Evidens:** `docs/settings/screenshots/settings-lyst-efter-runde1.png` læst som read-only
  kontekst. **Handoffen sagde ikke hvad der skulle erstatte kortets polstring** — at der
  overhovedet var en at erstatte, læste jeg af det billede og bekræftede i
  `IndustrialSectionCard.kt:44-49`. Hullet i specen noteres her frem for at blive lukket usynligt.
- **Resterende risiko:** skærmen har nu sine første goldens nogensinde, men de er optaget af mig og
  ikke set på enheden. En reviewer bør se rækken på telefonen før S4 kaldes endeligt lukket.
- **Opfølgning:** REVIEW — bekræft på enheden at rækken uden kort stadig læses som hørende til
  skærmen og ikke som et løst element.

## 2026-08-21 - Implementering: `settings` (#BK-Q3 — `dbVersion` fik sin læser)

- **Handoff-fil:** `docs/settings/handoffs/settings-handoff-backup-integrity.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium (handoffen skrev Low, dengang feltet ingen læser havde; en gren der kan
  afvise en restore rører brugerens eneste kopi af historikken)
- **Problem:** `dbVersion` bar det rigtige tal og blev aldrig læst. BK-04 lod med vilje være at
  give det en læser, fordi valget var ejerens.
- **Efterprøvning af præmissen, FØR noget blev bygget:**
  - `grep -rn "dbVersion" app/src --include=*.kt` → **5 hits**: `BackupPayload.kt:17`
    (erklæring), `BackupRepository.kt:39` (skrivning), og 3 i `BackupExportIntegrityTest.kt`.
  - `grep -rn "\.dbVersion" app/src/main --include=*.kt` → **0 hits**, exit 1.

    Præmissen holdt: ingen læser i produktionskode. Søgningen står her frem for konklusionen.
- **Tilvalgt løsning:** `importBackup` sammenligner `payload.dbVersion` mod den åbne databases
  version og kaster `BackupTooNewException(fileDbVersion, appDbVersion)` hvis filens er højere.
  Ældre og lig går igennem uændret.
- **Placeringen er det halve af rettelsen:** kastet ligger **før** `restore(payload)`. `restore`
  rydder samtlige tabeller før den indsætter, og der er ingen fortrydelse. En afvist fil efterlader
  databasen fuldstændig urørt, og det er asserteret — `coVerify(exactly = 0)` på `clearSets`,
  `clearExercises` og `importSnapshot`.
- **Én definition, ikke to:** versionen læses nu ét sted, `private val currentDbVersion`, som både
  eksporten og importen bruger. Udtrykket `db.openHelper.readableDatabase.version` stod ellers til
  at optræde to gange i samme fil — husreglen "ingen ny definition af noget der har én".
- **Fravalgte alternativer:**
  - Advare ved begge retninger og importere alligevel — **ejerens fravalg**.
  - Afvise alt der ikke matcher præcist — **ejerens fravalg**; ville gøre enhver backup ældre end
    i dag ubrugelig, og det er de fleste af dem der findes.
  - Sammenligne mod en konstant frem for mod den åbne database — en konstant kan komme i utakt med
    Room-annotationen; databasen kan ikke.
  - Lade `BackupTooNewException` arve `BackupVerificationException` — de betyder ikke det samme.
    Den ene siger "filen kan ikke bruges", den anden "filen kan ikke bruges af DENNE build", og en
    fælles type ville gøre de to beskeder til én.
- **Acceptkriterier adresseret:** BK-Q3 (ejerens valg af 2026-08-21). AC7 er stadig opfyldt:
  `importBackup` er uændret for enhver fil med lavere eller lig `dbVersion`, hvilket er alle
  eksisterende filer.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`
  - `app/src/main/java/com/example/mymenuapp/data/backup/BackupViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/data/repository/BackupRepositoryTest.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/backup/BackupViewModelTest.kt`
- **Verifikation:** 5 nye tests — begge retninger og selve grænsen: nyere afvist uden at røre
  databasen; ældre (32) restorer; lig (41) restorer. Grænsetesten findes fordi en off-by-one her
  ville afvise appens egne eksporter. Plus ordlyden, og at den nye gren ikke sluger den generiske
  fejlbesked.
- **Rettet, ikke slettet:** `BackupRepositoryTest.setUp` stubber nu
  `db.openHelper.readableDatabase.version`. Uden den returnerede den relaxed mock `0`, og
  `BackupPayload()`s default på 32 ville have været "nyere" end databasen — de eksisterende tests
  ville være fejlet på en fixture-detalje, ikke på adfærd. **Målt:** med testfilerne rullet tilbage
  til `HEAD` og produktionskoden inde fejler præcis 2 af dem, som forventet.
- **Om regel 28, ærligt:** `%d` gennem `Locale.US` er skrevet eksplicit, men jeg har IKKE skrevet
  en da-DK-test for det, fordi den ikke ville kunne fejle: `%d` uden grupperingsflag giver samme
  ASCII-cifre på `Locale.US` og `da-DK`. Det eksplicitte locale står mod den reelle hazard
  (locales med ikke-latinske cifre, og at strengen senere får et tal med decimal eller gruppering),
  ikke mod en fejl der findes i dag. En test der ikke kan fejle, beviser ingenting.
- **Resterende risiko:** grenen kan ikke nås uden en rigtig fil fra en nyere build, og den er ikke
  prøvet på enheden — `[UMÅLT]` på selve snackbaren. Instrumentering er forbudt i dette område
  (regel 3b), og ordlyden er i stedet dækket af en JVM-test på `uiState.message`.
- **Opfølgning:** ejer-review af ordlyden, `[AUTO-BESLUTTET]` i `owner_decisions.md`.

## 2026-08-21 - Lukning uden kode: `settings` (#BK-Q4, #IronLogSettingRow-begge-forbrugere)

- **Status:** `SKIPPED` — bevidst; begge lukkes uden kodeændring.
- **BK-Q4:** ejerens valg er at lade filerne være. Ingen filer i `C:\Users\thyge\Downloads` er
  læst, flyttet eller rørt. Mappen ligger uden for repoet, og ingen agent har adgang til den.
- **`IronLogSettingRow` for begge forbrugere: præmissen var forkert.** Handoffens §6 påstod at
  `ProgramBuilderScreen.kt` havde samme mangel på fem kaldsteder. Efterprøvet i kilden: fire af de
  fem (`:666`, `:702`, `:765`, `:788`) bærer allerede `onClick` på rækken og måler 904 px klikbar
  bredde i et UI-dump; den femte (`:722`, Rotation length) er ikke klikbar med vilje, som
  stepper-analogi til kontakten, med to navngivne `IconButton`s.

  **Og retningen er omvendt.** Dokkommentaren i `IronLogSettingRow.kt` siger at komponenten blev
  skrevet **for** program builderen (PB8) og forfremmet **til** settings; `git log -S` peger på
  `082a2eb` (2026-08-12), mens §6 er fra 2026-08-13. §6 var altså usand allerede da den blev
  skrevet — ikke overhalet siden.

  Ingen kode ændret. `ProgramBuilderScreen.kt` er ikke rørt herfra. Målingen er foretaget af
  agenten på `agents/pb-kontrast-settingrow` og efterprøvet i kilden af koordinatoren.

### Kandidatfund — IKKE bygget, jf. husregel 5

1. **`ProgramBuilderScreen.kt:722` har ingen skreven begrundelse for at være ikke-klikbar.**
   Handoffens AC5 kræver netop det af en ikke-klikbar række. Filen er en anden skærms, så det er en
   note til dens ejer, ikke en opgave her.
2. **Settings-skærmen havde ingen Roborazzi-goldens overhovedet** før denne runde. `verifyDesign`
   var dermed blind for den, og en UI-ændring kunne passere alle tre porte. Nu dækket af
   `settings-{light,dark}` — men kun i de to temaer, ikke ved forhøjet font scale.
3. **Der findes fortsat ingen `SettingsViewModelTest`.** Hullet stod i runde 1s log og i den
   forrige runde; det står stadig.
4. **`SettingsScreenshotTest` mocker `SettingsViewModel`** frem for at køre den rigtige mod et fake
   repository. Det gør billedet deterministisk, men beviser ikke at skærmen kan **nås**, eller at
   ViewModelen leverer de viste værdier — jf. husreglernes punkt 4.

**Gemt i:**
- `app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt`
- `app/src/main/java/com/example/mymenuapp/data/backup/BackupViewModel.kt`
- `app/src/test/java/com/example/mymenuapp/screenshots/SettingsScreenshotTest.kt`
- `app/src/test/java/com/example/mymenuapp/data/repository/BackupRepositoryTest.kt`
- `app/src/test/java/com/example/mymenuapp/ui/screens/backup/BackupViewModelTest.kt`
- `app/src/test/screenshots/settings-light.png`
- `app/src/test/screenshots/settings-dark.png`
- `docs/baseline.md`
- `docs/settings/owner_decisions.md`
- `docs/settings/implementation_log.md`
