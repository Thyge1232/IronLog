<!-- version: 1 -->

# HANDOFF — PR-15: backup-eksporten kan skrive en fil, der ikke kan gendannes

- **Screen name:** settings
- **Slug:** backup-integrity
- **Dato:** 2026-08-17
- **Kilde:** `PR-15` i `docs/product-review/2026-08-17-product-review.md`, prioritet **Critical**. Bekræftet uafhængigt af koordinatoren mod ejerens egen fil.

## Executive summary

**Dette er den eneste åbne post, der handler om ejerens data frem for om en skærm.**

Appen kan skrive en backup, der ikke kan læses tilbage, og den kan ikke selv mærke det. Tre uafhængige fejl falder sammen: skrivningen afkorter ikke filen, filnavnet er det samme hele dagen, og kvitteringen stemples når skrivningen ikke kastede — ikke når filen kan læses.

Konsekvensen er målt, ikke udledt: **ejerens backup af 2026-08-13 kunne ikke gendannes.** Appen har hele tiden vist "Last backup N days ago" om den.

## Measured findings

### F1 — skrivningen afkorter ikke en eksisterende fil

`BackupRepository.kt:42`:

`context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }`

Uden mode-argument bruger SAF `"w"`, som **ikke** afkorter. Skrives en kortere eksport oven i en længere fil, bliver halen af den gamle stående efter den nye.

**Målt på ejerens fil**, 2026-08-17:

| | |
| --- | --- |
| Filstørrelse | 6.246.159 bytes |
| Første komplette JSON-dokument | slutter ved byte 6.234.998 |
| Hale fra en anden, længere eksport | **11.161 bytes** |
| `json.loads` på hele filen | fejler: `Extra data: line 200412 column 9` |
| Første dokuments indhold | 7.801 sæt, 463 workouts, 152 øvelser, 11 muskelmål — **komplet** |

`importBackup` (`:51`) bruger `json.decodeFromString`, som kræver EOF. Halen får derfor **hele** gendannelsen til at fejle, selv om alle data står i filen.

### F2 — filnavnet er det samme hele dagen

`BackupScreen.kt:101`: `backupLauncher.launch("ironlog-backup-${LocalDate.now()}.json")`

To eksporter samme dag foreslår samme navn. Vælger brugeren den eksisterende fil, rammer F1.

### F3 — kvitteringen beviser ikke noget

`BackupViewModel.kt:36` kalder `setLastBackupAt(timeSource.wallClockMs())` når `exportBackup` returnerer success. `exportBackup` returnerer success når `write` ikke kastede. **En fil kan skrives uden fejl og alligevel være uigenkaldelig** — det er præcis, hvad der skete.

`WorkoutSessionComponents.kt:1629-1664` bygger "No backup taken" / backup-alderen på netop det stempel, så appens eneste udsagn om backup-sundhed hviler på en test, der ikke tester noget.

### F4 — `dbVersion` er en hardkodet konstant, syv versioner bagud

`BackupPayload.kt:17`: `val dbVersion: Int = 32`

**Ét hit i hele træet.** Ingen sætter den fra den faktiske database, og ingen læser den. Room står på **39** (`AppDatabase.kt:58`). Hver eneste backup — også den gyldige fra i dag — påstår at komme fra skema 32.

I dag er det harmløst, fordi ingen læser det. Men det er det ene felt, der skulle fortælle en fremtidig import hvilket skema en fil stammer fra, og det svarer forkert.

## Prioriteret action-tabel

| ID | Severity | Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| BK-01 | **Critical** | `BackupRepository.exportBackup` | Skrivningen afkorter ikke | Åbn med truncate-mode | En kortere eksport oven i en længere fil giver en fil, der parser |
| BK-02 | High | `BackupViewModel` | Kvittering uden dækning | Læs filen tilbage og parse den, før `lastBackupAt` stemples | En uparsbar fil stempler ikke, og siger det til brugeren |
| BK-03 | Medium | `BackupScreen` | Samme filnavn hele dagen | Forslaget skal være unikt pr. eksport | To eksporter samme dag foreslår to navne |
| BK-04 | Medium | `BackupPayload` | `dbVersion` er hardkodet 32 | Sæt den fra den faktiske databaseversion | En ny backup bærer 39 |

## Detailed specifications

### BK-01 — truncate

Åbn strømmen i en mode, der afkorter. På SAF er det `"wt"`.

**Faldgrube, som skal efterprøves og ikke antages:** ikke alle `DocumentsProvider`-implementeringer honorerer `"wt"`. Understøttes den ikke, kaster `openOutputStream` eller ignorerer moden stiltiende. **Skriv i loggen hvordan du sikrer dig, at afkortningen faktisk skete** — den billigste vej er at verificere længden efter skrivning, hvilket BK-02 alligevel gør.

### BK-02 — kvitteringen skal bevise noget

`lastBackupAt` må først stemples, når filen er læst tilbage og har parset.

**Måltilstand:** efter skrivning åbnes filen igen, læses, og afkodes med samme `Json`-instans som `importBackup` bruger. Lykkes det, stemples kvitteringen. Fejler det, stemples den **ikke**, og brugeren får det at vide.

**To ting skal specificeres, ikke gættes:**

- **Hvad brugeren ser ved fejl.** En fejlbesked der siger at backuppen ikke kunne verificeres, er hele pointen — den skal ikke være tavs. Ordlyden er `[FORSLAG — ejerens ordlyd]`.
- **Prisen.** Verifikationen læser 6 MB tilbage og afkoder dem. **Mål den, og skriv tallet.** Er den mærkbar, er en billigere variant at parse uden at bygge objektgrafen; vælg og begrund.

**Dette er rundens vigtigste ID.** BK-01 fjerner den kendte årsag; BK-02 fanger den næste, uanset hvad den er.

### BK-03 — filnavn

Forslaget skal være unikt pr. eksport. Dato alene er ikke nok. Tid med i navnet er den oplagte vej.

**Rør ikke evnen til at vælge en eksisterende fil** — brugeren skal stadig kunne overskrive med vilje. BK-01 gør det sikkert.

### BK-04 — `dbVersion`

Sæt feltet fra den faktiske databaseversion frem for fra en literal.

**Ændr ikke defaultværdien til 39.** En gammel fil uden feltet skal fortsat afkode som 32, hvilket er sandt for de filer. Det er den nye *skrivning*, der skal bære det rigtige tal.

**Ingen læser feltet i dag, og runden skal ikke give det en læser.** Det er en anden beslutning — hvad en import skal gøre ved en ældre skemaversion — og den er ejerens.

## Acceptance criteria

| ID | Kriterie | Verificeres ved |
| --- | --- | --- |
| AC1 | En kort eksport oven i en lang fil giver en fil, der parser helt igennem | Unit-test: skriv lang, skriv kort ovenpå, afkod hele filen |
| AC2 | `lastBackupAt` stemples ikke, når filen ikke kan afkodes | Unit-test med en strøm, der producerer ugyldig JSON |
| AC3 | Brugeren får besked, når verifikationen fejler | Test på tilstanden, plus Roborazzi hvis en skærmtilstand ændres |
| AC4 | To eksporter samme dag foreslår to forskellige navne | Unit-test på navnegenereringen |
| AC5 | En ny backup bærer den faktiske databaseversion | Unit-test |
| AC6 | En gammel fil uden `dbVersion` afkoder stadig som 32 | Unit-test på en payload uden feltet |
| AC7 | `importBackup` er uændret i adfærd for en gyldig fil | Eksisterende backup-tests urørte og grønne |

## Ufravigeligt om sikkerhed

**Kør ALDRIG `connectedAndroidTest`.** Denne runde rører backup og restore — netop det område, hvor en instrumenteringskørsel 2026-08-12 slettede 7.799 sæt og 463 sessioner.

**Test aldrig `importBackup` mod en rigtig database.** Robolectric og in-memory, intet andet.

**Rør ikke ejerens filer** i `C:\Users\thyge\Downloads`. De er evidens og den eneste kopi af historikken før i dag.

## State-gaps

| Tilstand | Krav |
| --- | --- |
| Ingen skriverettighed til uri | Fejler i dag med `Cannot open output stream`. Uændret |
| Disken løber fuld midt i skrivningen | Verifikationen i BK-02 skal fange det. Skriv hvad brugeren ser |
| Filen kan skrives men ikke læses tilbage | BK-02's kerne |
| Brugeren vælger en eksisterende fil | Skal stadig kunne lade sig gøre, og skal nu være sikkert |
| Tom database | En backup med tomme lister skal stadig parse |

## Open issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| BK-Q1 | `[LUKKET 2026-08-19 — ejeren godkendte ordlyden]` | Medium | Ordlyden af fejlbeskeden ved mislykket verifikation | Afgjort. `BACKUP_NOT_VERIFIED` i `BackupViewModel.kt` |
| BK-Q2 | `[LUKKET 2026-08-19 — ejeren godkendte]` | Medium | Prisen for at læse 6 MB tilbage ved hver eksport | Afgjort på en måling: fuld typet `decodeFromString` beholdt |
| BK-Q3 | `[LUKKET 2026-08-21 — ejerens valg: afvis kun nyere, tillad ældre]` | Low | Hvad en import skal gøre ved en ældre `dbVersion` | Implementeret i `BackupRepository.importBackup` |
| BK-Q4 | `[LUKKET 2026-08-21 — ejerens filer, uden for repoet; ingen agent har adgang]` | Low | Ejerens fil af 2026-08-13 findes kun i repareret form ved siden af originalen | Ejerens valg: lad filerne være. Ingen filer rørt |

**Statuslinjerne flippet 2026-08-21 af den runde der lukkede posterne.** BK-Q1 og BK-Q2 stod som
`ÅBEN` her, mens `owner_decisions.md` havde båret `[LUKKET 2026-08-19]` for dem begge i to dage —
netop den fejlform CLAUDE.md beskriver: opgørelsen beholder sin gamle dom, fordi den skrives af
den runde der FINDER problemet og ikke af den der LØSER det. Begrundelserne står i
`owner_decisions.md`; denne tabel citerer dem kun.

## Verification plan

1. `./gradlew testDebugUnitTest` og `./gradlew assembleDebug`.
2. `verifyDesign` kun hvis en skærmtilstand ændres af BK-02's fejlbesked. Skriv hvorfor, hvis den springes over.
3. `printTestCount`, og `docs/baseline.md` med `+N` og det absolutte felt som `—`.
4. **AC1 er rundens vigtigste test.** Den skal reproducere fejlen først — en lang fil, en kort eksport ovenpå, og en afkodning der fejler **før** rettelsen. En test, der ikke har været rød, beviser ikke at den fanger noget.

## Ikke i denne runde

- Hvad en import skal gøre ved en ældre skemaversion.
- Automatiske eller planlagte backups.
- At give `dbVersion` en læser.

## Review history

Ingen. Version 1.
