<!-- version: 3 -->

# Settings — HANDOFF, runde 1

Skrevet 2026-08-13 af revieweren. Worktree: `C:\IronLog\settings`, gren `agents/settings`.

Skærmen er `ui/screens/settings/SettingsScreen.kt` + `SettingsViewModel.kt`, og den bruger to
delte komponenter: `ui/components/IronLogSettingRow.kt` og `IndustrialSectionCard.kt`. Alt
herunder er målt mod kode eller mod de captures der ligger i `../screenshots/`. Ingen påstand
her er `[UMÅLT]`.

---

## 1. Hvad skærmen er

Fire kort, fem rækker, én skærm uden scroll. Indholdet slutter ved y=1690 px i en viewport
der går til y=2050 px, så `verticalScroll` er der men bliver aldrig brugt på denne enhed.

| Kort | Række | Kontrol |
| --- | --- | --- |
| Appearance | Theme | menu: System / Light / Dark |
| Rest Timer | Default rest | menu: 1:00 / 1:30 / 2:00 / 3:00 / 4:00 / 5:00 |
| Rest Timer | Duck music when rest ends | Switch |
| Data | Backup & Restore | hele rækken navigerer, viser dato |
| Data | AI data export | hele rækken navigerer |
| About | IronLog | statisk, viser version |

Ejerens tilstand under optagelsen: Dark, 3:00, duck ON, sidste backup 13 Aug 2026. Den blev
sat tilbage og verificeret på et frisk capture efter sidste måling.

## 2. Hvad der ikke fejler

Skrevet ned fordi det ellers bliver undersøgt igen næste runde.

**Kontrasten holder overalt, i begge temaer.** Målt mod de faktiske tokens
(`dynamicColor` er `false`, så skemaerne i `Theme.kt` er dem der kører):

| Rolle | Lyst (kort = `#FFFFFF`) | Mørkt (kort = `#1A1A1A`) |
| --- | --- | --- |
| værdi, `primary` 14sp bold | 5,17:1 | 4,73:1 |
| dato/version/korttitel, `onSurfaceVariant` | 10,31:1 | 6,86:1 |
| label, `onSurface` | 17,74:1 | 15,81:1 |
| "Never", `error` | 4,83:1 | 6,29:1 |
| flueben i menuen, `primary` på `surfaceContainer` | — | 4,48:1 |

Alt tekst-krav er 4,5:1: `bodyMedium` er 14sp, og 14sp bold er ikke WCAG's "14pt bold", så
undtagelsen for stor tekst gælder ikke her. Fluebenet er ikke-tekst og skal 3:1.

**Trykfladernes højde holder.** Framework'et rapporterer 48dp for hver kontrol, også for
pickerne der visuelt kun fylder ~32dp — `Modifier.clickable` udvider selv til
minimumsmålet. Målt i `dump-moerkt.xml`. Det er højden der er i orden; se S3 for bredden.

**"Never"-tilstanden kan ikke nås på enheden** uden at slette ejerens backup-tidsstempel.
Farven er derfor lukket på token-måling (4,83:1 / 6,29:1), ikke på et screenshot. Den skal
ikke fremtvinges.

---

## 3. ID'er

### S1 — Tre af fire kontroller har intet tilgængeligt navn

**Alvorlighed: høj.** Målt i `dump-moerkt.xml`; noden er gengivet råt herunder.

Tema-vælgeren:

```
t='Theme'                        [166,425][292,471]      <- søskende, uden for knappen
CLICK t='' d=''                  [778,383][992,515]      <- selve kontrollen
    t='Dark'                     [811,426][898,472]
    t='' d='Change'              [904,421][959,476]
```

Ordet **Theme** ligger uden for den klikbare nodes undertræ. En skærmlæser der lander på
kontrollen har "Dark" og "Change" at gå ud fra og intet der siger hvad der ændres. Samme
form på Default rest ("3:00" + "Change"). Kontakten er værre — dens undertræ indeholder
ingen tekst overhovedet:

```
t='Duck music when rest ends'    [166,864][665,910]      <- søskende
CLICK CHECK t='' d=''            [849,821][992,953]      <- unavngiven kontakt
```

Til sammenligning ligger `Backup & Restore` og `AI data export` inde i deres egen klikbare
node. De to Data-rækker er altså allerede rigtige; det er de tre kontroller i Appearance og
Rest Timer der ikke er.

Dette er samme familie som ai-studios A17, hvor `Role.Checkbox` blev annonceret på en knap
der sletter. Løsningen dér var at sætte semantikken yderst i kæden med `clearAndSetSemantics`
frem for at skifte komponent. Bemærk at det her ikke er en rolle der er forkert, men et navn
der mangler — `Modifier.semantics { }` uden `clear` er derfor sandsynligvis det rigtige
værktøj, men det er builderens måling, ikke min.

**AC1.** *Rettet i v2 — v1's ordlyd var forkert og ville have dumpet en korrekt rettelse.*

v1 krævede at selve den klikbare node bar et `text` eller `content-desc` med labelen i.
Det er ikke sådan skærmen virker nogen steder: `Backup & Restore`-rækken, som fungerer,
har også `text=''` på sin klikbare node — labelen ligger som barn i undertræet, fordi
`Modifier.clickable` ikke fletter semantik. Kriteriet ville altså have underkendt netop
den struktur det peger på som forbilledet.

Det målbare er hvor labelen ligger i forhold til kontrollen, og det er præcis dér de tre
skiller sig fra de to der virker: hos Theme og Default rest ligger labelen som **søskende
uden for** den klikbare node, hos Backup ligger den **inde i** den.

Verificeres i `dump-efter-runde1.xml`:

- Den klikbare node for Theme har "Theme" i sit undertræ. Samme for Default rest.
- Kontakten bærer selv et `content-desc` med "Duck music when rest ends" — den kan ikke
  løses ved indlejring, for dens undertræ indeholder ingen tekst og skal ikke gøre det.

**AC2.** Kontakten bevarer `checkable=true` og `checked` der følger tilstanden. Et navn må
ikke koste rollen — det gjorde det i A17's første forsøg, hvor `clearAndSetSemantics` også
fjernede klik-handlingen og noden kom ud som `clickable=false`.

**AC3.** De to Data-rækker er uændrede i dumpet. De fejler ikke, og en oprydning der "mens
vi er her" også omskriver dem kan ikke verificeres som en forbedring.

### S2 — Månen lyser også når temaet er lyst

**Alvorlighed: medium. Billig at rette.**

`SettingsScreen.kt:99` sætter `icon = Icons.Default.DarkMode` fast. Ikonet er dermed en måne
uanset værdien. Se `screenshots/settings-lyst-foer.png`: rækken læser **🌙 Theme … Light**.
Ikonet siger det modsatte af værdien ved siden af.

Rækken har i forvejen sin værdi i klartekst, så ikonet bærer ikke information — men et ikon
der aktivt modsiger værdien er værre end et neutralt. Tre veje, og valget er ejerens:

1. Følg tilstanden: `DarkMode` / `LightMode` / noget for System.
2. Ét neutralt ikon der ikke påstår en tilstand (`Palette`, `Contrast`).
3. Lad den stå, og skriv i koden hvorfor.

Vej 1 har en hage værd at kende: `ThemeMode.SYSTEM` er den tredje værdi, og der findes ikke
et oplagt M3-ikon for "følg systemet" — det bliver enten telefonens ikon eller et kompromis.
Vej 2 undgår det problem helt.

**AC4.** Tema-rækkens ikon modsiger ikke værdien i noget af de tre valg. Verificeres på tre
screenshots, ét per `ThemeMode`, i det tema valget giver.

### S3 — Halvdelen af rækkerne er døde uden for højre hjørne

**Alvorlighed: høj.** Målt i `dump-moerkt.xml`.

Rækkerne ser ens ud og opfører sig ikke ens. `Backup & Restore` og `AI data export` har
`onClick` på hele rækken og er klikbare i 904 px bredde. Theme, Default rest og kontakten
har kun deres kontrol i højre kant:

| Række | Klikbar bredde | Død bredde | Død andel |
| --- | --- | --- | --- |
| Theme | 214 px (77,8 dp) | 690 px (250,9 dp) | 76 % |
| Default rest | 213 px (77,5 dp) | 691 px (251,2 dp) | 76 % |
| Duck music | 143 px (52,0 dp) | 761 px (276,7 dp) | 84 % |
| Backup & Restore | 904 px | 0 | 0 % |
| AI data export | 904 px | 0 | 0 % |

Et tryk på ordet **Theme** gør ingenting. Der er intet på skærmen der skelner de to slags
rækker — samme kort, samme ikon, samme labelstil, samme højde. Det er en indlært regel man
ikke kan lære, fordi der ikke er noget at lære den af.

Bemærk at S3 og S1 har samme rod og kan lukkes af samme ændring: en klikbar række der
omslutter både label og kontrol, giver kontrollen både navnet og fladen. Det er den
oplagte vej, men den har en pris der skal afvejes: en kontakt der aktiveres af hele rækken
kan slås til ved et fejltryk et sted langt fra kontakten. Byg ikke uden ejerens svar.

**AC5.** Hver af de fem rækker er enten klikbar i hele kortets indholdsbredde (904 px) eller
har en begrundelse skrevet i koden for hvorfor ikke. Verificeres i `dump-efter-runde1.xml`.

**AC6.** Et tryk midt på en rækkes label udløser rækkens handling. Verificeres på ét
efter-screenshot per ændret række, taget efter et tryk i labelens midte.

### S4 — About-rækken følger ikke rækkegrammatikken

**Alvorlighed: medium.**

About-rækken er håndrullet (`SettingsScreen.kt:160-175`) i stedet for `IronLogSettingRow`,
og det ses. Målt i `dump-moerkt.xml`:

- **Venstrekanten hopper.** "IronLog" begynder ved x=88 px. De fire andre labels begynder
  ved x=166 px, fordi de står efter et 18dp-ikon plus 10dp mellemrum. Forskellen er 78 px
  = 28,4 dp, og den er synlig som en ujævn kant ned gennem kortene.
- **Højden er en anden.** Rækken er tekst (46 px) plus `padding(vertical = 8.dp)`
  = ca. 90 px ≈ 33 dp, mod 132 px = 48 dp for de øvrige.
- **Ikonet mangler.** Fire rækker har et; denne har ikke.

Rækken er ren information og skal ikke være klikbar. Det er kun grammatikken der er
forskellig, og forskellen tjener ikke noget.

**AC7.** "IronLog" begynder ved samme x som de fire andre labels, eller About-kortet
erstattes af noget der ikke er en række. Verificeres i `dump-efter-runde1.xml`: `x0` for
"IronLog" er 166, eller noden findes ikke længere.

Der er en fjerde mulighed som er ejerens at afvise: et helt kort med hårlinje, titel og
12dp-polstring om én statisk linje "IronLog 1.0 (1)" er meget indpakning om lidt indhold.
Det er ikke en defekt, det er et spørgsmål.

---

## 4. Til builderen

**Der findes ingen `SettingsViewModelTest`.** `app/src/test/.../ui/screens/settings/` er ikke
oprettet. Alle tre `set*`-metoder på ViewModel'en er utestede, og `stateIn`-pipelinen med to
kombinerede flows er det også. Det er ikke et af ID'erne herover — ingen af dem rører
ViewModel'en — men hvis en rettelse ender med at gøre det, skal testen med i samme commit,
og `docs/baseline.md` skal opdateres i samme commit (CLAUDE.md, "Current test coverage").

Ved en ny test: `UserPreferencesRepository` har to flows som `init` rører
(`userPreferencesFlow`, `lastBackupAt`). Begge skal stubbes, ellers fejler en **anden**
testfil — CLAUDE.md regel 10.

**Kør `testDebugUnitTest` og `assembleDebug`**, ikke kun den ene.

## 5. Ejerens afgørelser (2026-08-13)

Truffet før implementering, skrevet her fordi de ellers kun findes i en samtale.

**S3 — hele rækken klikbar, undtagen kontakten.** Theme og Default rest åbner deres menu
fra hele kortets indholdsbredde. `Duck music when rest ends` beholder kun selve kontakten
som trykflade. Begrundelsen er ejerens: en kontakt der kan slås om fra hele rækken kan
rammes ved et fejltryk midt i en session, og lyden er den ene indstilling hvor det opdages
først når den mangler.

Det gør AC5 opfyldt for kontakten ved den skrevne begrundelse, ikke ved en ændring — og
`settings-tryk-duck-efter-runde1.png` udgår af evidenskravene.

**S2 — ikonet følger tilstanden.** `DarkMode` / `LightMode`, og `BrightnessAuto` for
`SYSTEM`. `BrightnessAuto` frem for `PhoneAndroid` (siger "telefon", ikke "følg telefonen")
og frem for `SettingsBrightness` (læses som lysstyrke, ikke tema). Alle tre findes i
`material-icons-extended` 1.7.8, som allerede er en afhængighed — efterprøvet i artefaktets
kildejar, ikke antaget.

## 6. Parkeret — ikke i denne runde

**`IronLogSettingRow` har samme mangel for sin anden forbruger.** Komponenten bruges også
af `ProgramBuilderScreen.kt` på fem kaldsteder. Rettes S1 i den delte komponent frem for på
kaldstederne, retter det program builderens rækker med det samme — hvilket er den bedre
rettelse og den jeg ville anbefale, hvis den kunne verificeres.

Den kan den ikke i denne runde: program builderens skærm er en anden skærms evidens, og en
ændring der ikke er set på enheden må ikke committes på en delt gren (CLAUDE.md regel 19).
Runde 1 retter derfor på settings' egne kaldsteder.

`agents/projekt-visibility-check` har ucommittet arbejde i `ProgramBuilderScreen.kt`, men
ikke i `IronLogSettingRow.kt` — så en senere fælles rettelse støder ikke tekstuelt sammen
med deres. Det er adfærden på deres skærm der skal ses, ikke filen der skal deles om.


---

**Korrektion 2026-08-21 — afsnittets præmis var forkert, ikke forældet.**

Teksten ovenfor står uændret, fordi den beskriver hvad runde 1 troede. Den var usand allerede
da den blev skrevet, og det er værd at kunne se begge dele.

Efterprøvet i kilden 2026-08-21: **`ProgramBuilderScreen.kt` har ikke samme mangel.** Fire af de
fem kaldsteder (`:666`, `:702`, `:765`, `:788`) bærer allerede `onClick` på selve rækken og måler
904 px klikbar bredde i et UI-dump — præcis den bredde settings *fik* af runde 1. Det femte
(`:722`, Rotation length) er ikke klikbar med vilje: det er stepper-analogien til kontakten, med to
`IconButton`s der selv hedder `Shorter rotation` / `Longer rotation`.

Retningen er desuden omvendt af hvad afsnittet antager. Dokkommentaren i `IronLogSettingRow.kt`
siger at komponenten blev skrevet **for** program builderens command-centre-rækker (PB8) og
forfremmet **til** settings; `git log -S` peger på `082a2eb` (2026-08-12), mens dette afsnit er fra
2026-08-13. Program builderen var kilden til mønstret, ikke en efternøler der manglede det.

**Ingen kode ændret nogen af stederne.** Posten er lukket i `owner_decisions.md` som
`[LUKKET 2026-08-21 — manglen findes ikke i program builderen; efterprøvet i kilden]`.

Kandidatfund, ikke bygget: `:722` har ingen skreven begrundelse for at være ikke-klikbar, hvilket
AC5 kræver. Filen er en anden skærms.

## 7. Status

| ID | Emne | Status |
| --- | --- | --- |
| S1 | Tre kontroller uden tilgængeligt navn | **Lukket** — pickerne rent, kontakten med et forbehold skrevet ud i `qa-report.md` |
| S2 | Måne-ikon i lyst tema | **Lukket** — tre captures, ét per `ThemeMode` |
| S3 | 76-84 % død rækkebredde | **Lukket** — 214 → 904 px; kontakten undtaget efter §5 |
| S4 | About-rækkens grammatik | **Lukket** — x=88 → 166, højde 33 → 48 dp. **Kortet omkring rækken fjernet 2026-08-21** på ejerens valg; venstrekanten holdt, målt til 60,36 dp mod en ikke-klikbar kortrække |

**Runde 1/3 — 0 forskelle tilbage.** Alle fire lukket.

Én ting rettede sig selv og blev målt bagefter frem for påstået: pickerens 12 dp
vandrette polstring forsvandt sammen med klikket, og caret'en flugter nu med chevronerne
(31 px skæv → 2 px). Det stod ikke i specen. Se implementeringsloggen.

**Ikke verificeret, og ikke påstået:** hvad TalkBack faktisk siger. Alt om semantik i denne
runde er målt i tilgængelighedstræet. Det kræver TalkBack slået til på ejerens telefon at
komme videre, og det er ikke gjort.
