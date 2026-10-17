# Review-evidens — Program Builders modal sheets

Ejet af reviewer. Builder må læse den, aldrig skrive den.

Gælder `docs/modelsheet-program-builder/handoffs/modelsheet-program-builder-handoff.md` v4 og
QA's dom i `docs/modelsheet-program-builder/qa-report.md` (runde 1, PARTIAL).

Orchestrator tjekker at hver fil herunder findes **før** qa køres. Mangler en, hentes den først.
En runde der lukker med CANNOT VERIFY er ikke lukket.

Filen er skrevet efter runde 2 og efter builderens QA-fix, og den er skrevet **mod disken**, ikke
mod opgavesedlen. Det viste sig at være forskellen — se næste afsnit.

---

## Præmissen er efterprøvet, og den holdt ikke

QA's forskelsliste har fire punkter. **Tre af dem er lukket på disk, før denne fil blev skrevet.**
Det er ikke en formalitet: to af dem stod stadig som "mangler" i den seddel denne runde blev sat i
gang på, og en reviewer der havde troet på sedlen ville have bedt om optagelser der allerede
ligger i mappen, og om en kodeændring der allerede er merget.

| QA's forskel | Sedlens status | Målt på disk | Hvor |
| --- | --- | --- | --- |
| 1 — `review-evidence.md` mangler | Åben | **Åben.** Det er denne fil | — |
| 2 — AC3: Custom Progressions fodrække staver selv | FAIL | **Lukket i kilden** | `539819b`, 2026-08-13 14:11 |
| 3 — AC2: optagelse af listen rullet til bunds | Mangler, "ét tema er nok" | **Lukket i BEGGE temaer** | `5757a56`, 2026-08-13 14:34 |
| 4 — MS-01: beslutningen skrevet på gerningsstedet | Åben | **Halvt lukket.** Se nedenfor | `539819b` |

Begge commits er forfædre til dette træs HEAD (`git merge-base --is-ancestor`), og hele runden er
merget som `56b67d9` med beskeden "runde 1 og 2 med QA lukket". Runden blev altså merget uden den
evidensport den selv foreskriver. Det er den fejl denne fil findes for at gøre synlig.

**Forskel 4 er kun halvt lukket.** `PlannedVolumeSheet` sætter nu `skipPartiallyExpanded = false`
udtrykkeligt med en begrundelse ved sig (`ProgramBuilderScreen.kt:2672-2676`) — det var den ene
halvdel. Den anden står stadig: **kommentaren på `ProgramBuilderScreen.kt:2140-2141` nævner
fortsat `Auto-Update` som et ark der "keeps the partial state".** Arket blev slettet af MS-06 i
samme runde. Efterprøvet med `grep -n "Auto-Update\|Auto-update"` i filen: to hits, det ene er
rækkens label på `:704`, det andet er kommentaren. Arket findes ikke.

---

## Før — hvad der findes, og hvad det ikke kan bruges til

Tolv PNG'er hentet 2026-08-13 med `adb exec-out screencap -p`, navngivet
`modelsheet-program-builder-<ark>-<tema>-foer.png`. Alle tolv viser **åbningstilstanden**, altså
delvist udfoldet.

**Hvad de kan bruges til:** at vise fundet. MS-01 ER forskellen mellem disse tolv og ejerens egne
elleve JPG'er, hvor arkene var trukket op i hånden før optagelsen.

**Hvad de IKKE kan bruges til:** før/efter-sammenligning mod ejerens JPG'er. De to sæt viser ikke
samme tilstand, og forskellen er selve fundet. Dertil kan JPG'erne ikke pixelmåles på denne maskine
overhovedet — Pillow kan ikke indlæses (Python 3.14 mangler `Lib/tempfile.py`), og den håndskrevne
PNG-læser dekoder ikke JPEG. **Et tal fra ejerens JPG'er findes ikke i denne runde.**

**Autoupdate-parret er evidens for et ark der ikke findes mere.**
`modelsheet-program-builder-autoupdate-{lys,moerk}-foer.png` viser `AutoSyncSettingsSheet`, som
MS-06 slettede. De bevarer hvad ejeren traf sin beslutning på, og de lukker ingen AC. Slet dem
ikke; citér dem ikke som tilstand i den nuværende app.

---

## Efter — de filer runden lukkes på

Alle er PNG hentet med `adb exec-out screencap -p`, ikke konverterede JPG'er. Alle ligger i
`docs/modelsheet-program-builder/screenshots/` med præfikset `modelsheet-program-builder-`, som er
udeladt i tabellen for læsbarhedens skyld. **Temaet er verificeret i pixels på hver enkelt fil,
ikke på filnavnet** — `#FFFFFF` mod `#1A1A1A` på arkfladen. Runde 1's første pas navngav fem filer
`-lys-` efter hvad `cmd uimode night no` svarede; de var dubletter af det mørke sæt og er slettet.

| Fil | Lukker | Skal bære |
| --- | --- | --- |
| `configurevolume-lys-efter-runde1.png` | AC1, AC2 led 1, AC3 led 1 | Fodrækken `CANCEL` + `SAVE ALL` inde på skærmen; QUADS dæmpet mod hele rækker |
| `configurevolume-moerk-efter-runde1.png` | AC1, AC2 led 1, AC3 led 1 | Samme i mørkt |
| `customprog-lys-efter-runde1.png` | AC1, AC4 | Fodrækken inde på skærmen; alle tre Backoff-chips inkl. den yderste under fadens kant |
| `customprog-moerk-efter-runde1.png` | AC1, AC4 | Samme i mørkt |
| `editblock-lys-efter-runde1.png` | AC1, AC3 led 1 | Fodrækken `CANCEL` + `APPLY BLOCK` inde på skærmen |
| `editblock-moerk-efter-runde1.png` | AC1, AC3 led 1 | Samme i mørkt |
| `plannedvolume-lys-efter-runde1.png` | AC5 | `Under -29%` i lyst tema, som flade at probe |
| `plannedvolume-moerk-efter-runde1.png` | AC5 | Samme i mørkt |
| `configurevolume-lys-bund-efter-runde2.png` | **AC2 led 2** | Muskellisten rullet i bund; stepperkortets flade konstant i det bånd hvor bund-fadet ville stå |
| `configurevolume-moerk-bund-efter-runde2.png` | **AC2 led 2** | Samme i mørkt |
| `customprog-lys-fodraekke-efter-runde2.png` | **AC3 led 1, tredje fodrække** | `CANCEL` ved siden af `APPLY STRATEGY` efter rettelsen i `539819b` |
| `autosyncrow-moerk-foer-tryk.png` | AC6 led 1 | Rækken på `OFF`, intet ark åbent |
| `autosyncrow-moerk-efter-tryk.png` | AC6 led 1 | Rækken på `ON`, intet ark åbent, topbaren skiftet til `Editing · Saved` |

**Alle tretten findes.** Kontrolleret med `md5sum`: ingen to af dem er samme fil, så ingen af dem
er ét mål talt som to. Det gælder også de fire fra runde 2, som er de nyeste og de eneste der er
hentet efter QA.

### Rækkefølgen er evidensens, ikke filnavnets

`customprog-lys-fodraekke-efter-runde2.png` er hentet 14:34, rettelsen er commit'et 14:11. Den er
altså **efter** rettelsen. Det er ikke selvindlysende af navnet, og det er den slags der ellers
afgøres på hukommelse. `git log --oneline -- <fil>` er beviset.

### AC3 kræver ikke en mørk optagelse af Custom Progressions fodrække

Den findes ikke: `customprog-moerk-efter-runde1.png` er hentet før rettelsen. Den er heller ikke
nødvendig. AC3 led 1 er en påstand om **bogstavform**, og versalisering er ikke tema-afhængig.
Skillens krav om begge temaer gælder målte farve- og afstandspåstande, og AC3 rejser ingen.

De kontrastal der står ved siden af i `implementation_log.md` (`CANCEL` 10,31:1, `APPLY STRATEGY`
5,17:1) er **kun lyse**, og de lukker derfor ikke nogen mørk kontrastpåstand. Det er heller ikke
det de er der for; de er kontrol af at knapperne overhovedet er læsbare i det bånd hvor de blev
fundet.

---

## Hvad der stadig mangler

Én fil. Ikke et screenshot.

| Fil | Lukker | Skal bære |
| --- | --- | --- |
| `dump-autosyncrow-efter-tryk-runde3.xml` | **AC6 led 2** | Rækkens knude med `class="android.widget.Switch"`, `checkable="true"` og `checked="true"` |

Hentes med `adb shell uiautomator dump` + `adb pull`, i den samme tilstand som
`autosyncrow-moerk-efter-tryk.png` allerede viser. Temaet er ligegyldigt: påstanden er om semantik,
ikke om farve. Der skal ikke trykkes noget nyt for at få den — tilstanden er den rækken allerede
står i.

**Der findes ingen `dump-*.xml` for denne skærm overhovedet.** Efterprøvet:
`find docs/modelsheet-program-builder -name "dump*"` giver nul hits, mens `analytics`, `logging` og
`ai-studio` alle har dem. Det har en konkret følge for AC1, se næste afsnit.

---

## Hvad der IKKE kan lukkes på et billede

Det her er den halvdel der ellers opdages midt i næste runde, når nogen står med telefonen i hånden
og prøver at fotografere noget der ikke er visuelt.

### AC3 led 2 — "et kaldsted kan ikke vælge anderledes uden at gå uden om komponenten"

**Lukkes på kilden plus en søgning. Aldrig på en optagelse.**

Et billede kan ikke skelne den rettede fra den urettede tilstand her, og det er ikke et teoretisk
forbehold: **før rettelsen stavede kaldstedet `Text("CANCEL", fontWeight = Bold)`.** Bogstavformen
var altså allerede rigtig. Det der ændrede sig, var sporing 0sp → 0,5sp og at `autoSize` kom til —
`labelLarge` sætter ingen `letterSpacing` (`Theme.kt:282-287`; feltet er `fontFamily`, `fontWeight`,
`fontSize`, `lineHeight`, intet andet), så slot-varianten rendrede på 0sp ved siden af en primær på
0,5sp. En halv sp fordelt over seks glyffer aflæses ikke af et screenshot af en 1080px-skærm.

`customprog-lys-fodraekke-efter-runde2.png` ville altså have set ud som en PASS uanset. **Den lukker
led 1, ikke led 2.** Den der senere ser den optagelse og krydser AC3 helt af, krydser noget af der
ikke er målt.

Led 2 lukkes på `IronLogButtons.kt:209-244`, hvor `text`-overloaden bærer hele opskriften
(`uppercase(Locale.ENGLISH)`, labelLarge, Bold, 0,5sp, `maxLines = 1`, `softWrap = false`, `autoSize`
med gulv på 11sp) — plus søgningen, kørt frem for citeret:

`grep -rn "IronLogTertiaryButton(" app/src/main/java --include=*.kt`

Tolv hits. Ét er overloadens egen delegering (`IronLogButtons.kt:220`). **Tre er rundens fodrækker,
og alle tre sender `text =`:** `MuscleTargetEditorSheet.kt:351`, `ProgramBuilderScreen.kt:2326`,
`CustomProgressionBottomSheet.kt:392`. De øvrige otte ligger i `BackupScreen.kt`, `AiExportScreen.kt`
og `WorkoutSessionComponents.kt` — andre skærme, uden for runden.

**Vær præcis om hvad søgningen beviser.** Slot-varianten findes stadig og er stadig kaldbar;
handoffen beholder den med vilje til indhold der ikke er en label. AC3 led 2 er derfor opfyldt i den
forstand at *rundens tre fodrækker* går gennem konventionen — ikke i den forstand at et kaldsted er
forhindret i at vælge om. Vil man have den stærkere version, er det en lint-regel, og det er en
anden runde.

### AC6 led 2 — "skærmlæseren annoncerer rækken som en kontakt med sin tilstand"

**Kan ikke lukkes på et billede. Kan lukkes til og med knuden, ikke til og med udsagnet.**

Et dump beviser at knuden reklamerer med rolle og tilstand, altså præcis det TalkBack læser op af.
Det er den stærkeste evidens der kan hentes uden at høre efter. **Det beviser ikke oplæsningen.**
Skal selve udsagnet afgøres, er det ejerens øre, og så er evidensen ikke en fil men en note om hvem
der lyttede og hvad de hørte. Vælges den vej, er dumpet overflødigt; vælges dumpet, står AC6 led 2
som lukket på knuden med forbeholdet skrevet.

Semantikken sidder på kaldstedet (`ProgramBuilderScreen.kt:684-691`), ikke i `IronLogSettingRow`,
fordi den komponent deles med fire navigerende rækker der ikke skal være kontakter. Et dump af **en
af de fire** ville være den rigtige kontrolprøve, hvis nogen tvivler på at rollen kun ramte den ene
række — men den er ikke krævet for at lukke AC6.

### AC1's bounds — lukkes på et billede, men handoffens tal kan ikke efterprøves

AC1 er et bounds-kriterium, og handoffens tabel (`y=2137-2183`, `y=2133-2188`) stammer fra et
`uiautomator dump` **der aldrig blev gemt**. De tal kan ikke efterprøves fra disk af nogen.

De er erstattet, ikke reddet: QA målte AC1 selvstændigt i pixels på de seks optagelser, på
primærknappens fyldfarve (`#2563EB` lyst, `#3B82F6` mørkt), og fandt fodrækken inde på skærmen i
alle seks. **Det er den måling AC1 lukkes på.** Handoffens bounds-tabel skal læses som en note om
hvad der blev set på dagen, ikke som evidens. Der kræves ikke et nyt dump for AC1.

### MS-01's dokumentationsled og den forældede kommentar

Ingen af delene er visuelle. `ProgramBuilderScreen.kt:2672-2676` lukker den ene halvdel og kan
læses. `ProgramBuilderScreen.kt:2140-2141` er stadig åben og lukkes ved at rette kommentaren —
builderens, ikke reviewerens.

### MS-06's undo-post

`docs/modelsheet-program-builder/owner_decisions.md` bærer den som "truffet af builder, ejerens at
afvise". Den er ikke markeret `[AUTO-BESLUTTET - Kræver ejer-review]` i en Status-linje, og
`grep -rn "AUTO-BESLUTTET - Kræver" docs/*/owner_decisions.md` giver derfor ingen hits for denne
skærm. **Den er alligevel en åben ejerbeslutning.** Et screenshot afgør den ikke; det gør ejeren.

---

## Tilstande der aldrig blev hentet

Navngivet frem for at stå som tavse huller. Ingen dom i denne runde hviler på nogen af dem.

| Tilstand | Hvorfor ikke hentet | Hvad den ville koste |
| --- | --- | --- |
| Configure Volume, tom liste | **Findes ikke.** Listen er `items(MuscleGroup.entries)` (`MuscleTargetEditorSheet.kt:205`), altså et enum — den kan ikke være tom. Ingen `isEmpty()`, ingen `isLoading`, ingen fejlgren i filen | Intet at hente |
| Custom Progression, tom eller loading | **Findes ikke.** Samme søgning i `CustomProgressionBottomSheet.kt` giver nul hits på `isEmpty()`, `EmptyState`, `isLoading` | Intet at hente |
| Custom Progression med en gemt strategi genindlæst | Kræver at `APPLY STRATEGY` trykkes, altså en skrivning i ejerens program | Regel 20. Ikke gjort, med vilje |
| Edit Training Block med `APPLY BLOCK` trykket | Samme — en skrivning | Ikke gjort, med vilje |
| Auto-update-rækken på det **aktive** program | Rækken ER kontakten nu; ét tryk skriver og autosaver | AC6 blev afprøvet på det inaktive `5x5 Strength` i stedet. Tilvalgt beslutning, ikke en mangel |
| TalkBack på auto-update-rækken | Kræver at skærmlæseren tændes på ejerens telefon | Ejerens øre. Se AC6 led 2 |
| Planned Volume, mørkt tema, trukket op og scrollet | Kun den lyse blev hentet | Hører til et ID der endnu ikke er skrevet — se næste afsnit |

**At de to første ikke findes, er selv et resultat.** Skillen kræver at tomme tilstande og
tærskelgrene læses ud af koden frem for at blive ledt efter på skærmen, netop fordi et blik på en
fyldt skærm aldrig afslører at der findes en tom udgave. Her er der læst efter, og der er ingen. Det
er ikke det samme som at ingen kiggede.

---

## Optagelser der ikke lukker noget i denne runde

`plannedvolume-lys-udfoldet-scrollet-efter-runde2.png` er hentet i runde 2, men hører ikke til nogen
af de seks ID'er. Den er forarbejde til det ID QA bad revieweren om at åbne: Planned Volumes
nederste række under systemets navigationslinje, målt til **1,22:1 i lyst** mod hele rækkers
17,74:1 — og **15,81:1 i mørkt** i nøjagtigt samme pixelbånd.

Årsagen er læsbar i koden og efterprøvet her: `grep -n "navigationBarsPadding"` giver hits i
`ProgramBuilderScreen.kt` på `:1954` og `:2322` og i `CustomProgressionBottomSheet.kt:388` og
`MuscleTargetEditorSheet.kt:348` — men `PlannedVolumeSheet` (fra `:2664`) har ingen. Den er ikke
indført af runden; før-optagelserne måler det samme.

**Åbnes som ID i næste handoff. Runden lukkes ikke på det.** Optagelsen ligger klar, sammen med
bounds-målingen i `implementation_log.md`: i åbningstilstanden er 4 af 12 muskler læsbare, ved fuld
udfoldelse rendrer `Triceps` 4 pixels høj, og først efter scroll bliver den 46 og læsbar. To gestus,
ingen af dem antydet.

---

## Hvad en senere commit har gjort forældet

Runden er merget, og syv commits har siden rørt skærmen. Én af dem ændrer noget der er fotograferet.

**`c5ddc28` (2026-08-17) gav fodrækkerne en synlig overkant i mørkt tema.** `footerTopEdge()`
(`Theme.kt:519-532`) tegner en 1px `SlateGray`-streg — og **kun i mørkt**: funktionens første linje
er `if (!isDark) return this`. Den er sat på Custom Progressions fodrække
(`CustomProgressionBottomSheet.kt:383`) og på Edit Training Blocks (`ProgramBuilderScreen.kt:2317`).

Følgen for evidensen, præcist:

- **`customprog-moerk-efter-runde1.png` og `editblock-moerk-efter-runde1.png` viser ikke længere den
  nuværende fodrække.** De mangler stregen.
- **De lukker stadig AC1 og AC4.** AC1 er om hvorvidt fodrækken er inde på skærmen; AC4 er om
  chippernes glyffer. En 1px-streg i fodrækkens overkant flytter ingen af delene.
- **Ingen lys fil er berørt**, fordi funktionen returnerer uændret uden for mørkt tema.

Der kræves altså **ingen ny optagelse** for denne runde. Men et dark-mode-billede herfra må ikke
citeres som "sådan ser fodrækken ud" i en senere runde uden at nogen har set på datoen.

**Kandidatfund, ikke et krav:** Configure Volumes fodrække (`MuscleTargetEditorSheet.kt:348`) fik
ikke overkanten, selv om den er et af rundens tre fodrækkeark og deler mørkt tema med de to andre.
`grep -rn "footerTopEdge"` giver fire kaldsteder, og den er ikke iblandt dem. Det kan være besluttet
— `c5ddc28`'s beskrivelse tæller fire bjælker og nævner den ikke — men jeg har ikke kunnet finde
beslutningen skrevet ned noget sted. Til næste handoff, ikke til denne runde.

---

## Ingen golden dækker disse ark

`find app/src/test -name "*Screenshot*"` giver ni screenshot-tests, og ingen af dem rører Program
Builders modal sheets. AC1 og AC3 led 1 er dermed lukket på optagelser der forsvinder med sessionen
frem for på et regressionsværn — præcis den forskel `docs/agent-preamble.md` punkt 2 beskriver.

Det er **ikke** et krav i denne runde: en golden er en kodeændring, og den ville udvide runden. Det
er skrevet ned som kandidat, så den næste ikke skal genopdage at fodrækken kun er beskyttet af et
billede.

---

## Enheden

Ejerens fysiske telefon, `22101316G`, 1080x2400. Den bærer rigtig træningshistorik tilbage til 2024.

- Kør **aldrig** `connectedAndroidTest` mod den. Den afinstallerer begge APK'er bagefter og slettede
  7.799 sæt 2026-08-12.
- Alle optagelser i denne runde er hentet i sveb, med analysen kørt bagefter — telefonen blev ikke
  holdt optaget mellem capture og måling.
- Intet ark blev lukket med `SAVE ALL` eller `APPLY`; alle med BACK. Ingen stepper rørt.
  Auto-update-rækken bevidst ikke rørt efter MS-06, da rækken nu er kontakten selv.
- Temaet blev skiftet i appens Settings, ikke med `cmd uimode` — `Theme.kt` læser
  `LocalIsDarkTheme.current ?: isSystemInDarkTheme()`, så app-indstillingen slår systemets night
  mode. Sat tilbage til `Dark` og efterprøvet i `user_prefs.preferences_pb`, ikke kun i UI'et.

## Rollegrænsen blev krydset i runde 2, og det skal stå

De fire `-efter-runde2`-optagelser er hentet af **builderen**, ikke af revieweren, på ejerens
anmodning. Revieweren er normalt den eneste rolle der henter fra enheden. Alternativet var en
enhedssession mere for fire billeder.

Det betyder at AC2 led 2 og AC3 led 1's tredje fodrække er fotograferet af den agent hvis eget
arbejde de bedømmer. Målingerne er efterprøvet her mod kilden og holder, men den uafhængighed porten
antager, findes ikke for netop de fire filer. `ux-qa` er stadig den første udenforstående der ser
sagen.

---

## [2026-08-21] — Kandidatfundet om Configure Volumes fodrække er afgjort

Afsnittet ovenfor slutter med et kandidatfund: Configure Volumes fodrække fik ikke `footerTopEdge()`,
og *"jeg har ikke kunnet finde beslutningen skrevet ned noget sted"*. **Den fandtes ikke — der var
ingen beslutning, kun en udeladelse.** Ejeren afgjorde den 2026-08-21: arket skal have samme
fodbjælke som de tre andre. Bygget som `MS-07` på `agents/configure-volume-footer`.

**Revieweren havde ret i at rejse den, og ret i ikke at bygge den.** Posten er det eneste sted i
`docs/` hvor forskellen var skrevet ned, og den er grunden til at spørgsmålet overhovedet nåede
ejeren.

**Modgrunden blev efterprøvet frem for antaget, og den faldt.** Formodningen var at listen scroller
i sin egen `heightIn(max = 450.dp)`-boks, så intet glider ind under knapperne, og bjælken derfor
ville være dekoration. Præmissen er sand — men den gælder **lige så meget for de ark der allerede
har bjælken**. `ProgramBuilderScreen.kt:2151-2155` siger det ordret om sit eget ark:

> *"It is NOT clearance for the footer: that Surface is a sibling below this Column, which carries
> `weight(1f, fill = false)`, so it takes its own space and covers nothing."*

En grund der ikke kan skelne dette ark fra dets søskende, er ikke en grund til at behandle det
anderledes. Bjælken rangordner handlingerne mod indholdet; den er ikke overlap-friplads.

**Arket har nu sine første goldens** — `configure-volume-footer-{light,dark}.png`. Begge temaer er
et krav og ikke grundighed: `footerTopEdge()`s første linje er `if (!isDark) return this`, så en
lys optagelse alene ville fotografere nul af ændringen.

`grep -rn "footerTopEdge"` giver herefter fem kaldsteder, ikke fire.
