<!-- version: 2 -->

# HANDOFF — Modal sheets, Program Builder

Auditeret 2026-08-13 på ejerens fysiske telefon (`22101316G`, 1080x2400), begge temaer,
på det aktive program `Upper/Lower Bench` — samme tilstand som ejerens egne billeder.

Seks ark hører til builderen. Fem af dem åbnes fra kortet øverst på skærmen, det sjette
fra en øvelsesrækkes menu:

| Ark | Kilde | Åbnes fra |
| --- | --- | --- |
| Planned Volume | `ProgramBuilderScreen.kt:2656-2762` | Kortets `Planned Volume`-række |
| Configure Volume | `log/MuscleTargetEditorSheet.kt:66-353` | Kortets `Weekly targets`-række |
| Auto-Update Weights | `ProgramBuilderScreen.kt:2354-2414` | Kortets `Auto-update weights`-række |
| Edit Training Block | `ProgramBuilderScreen.kt:2051-2274` | Blyanten i `Periodization`-rækken |
| Progression Strategy | `ProgramBuilderScreen.kt:1859-1988` | Øvelsesrækkens menu |
| Custom Progression | `CustomProgressionBottomSheet.kt:88-414` | `Custom…` i Progression Strategy |

Linjenumre er fra `agents/modelsheet-program-builder` (base `c0d13b7`). De ligger 8 linjer
under `agents/program-builder`, som har BLD-10 ovenpå.

## Evidens

Alle tolv er hentet i denne runde med `adb exec-out screencap -p`, i
`screenshots/modelsheet-program-builder-<ark>-<tema>-foer.png`.

**Alle tolv viser åbningstilstanden**, altså delvist udfoldet — se MS-01. Ejerens egne
elleve JPG'er i `repo/docs/modelsheet-program-builder/` (utracket) viser de samme ark
**udfoldet**, fordi de blev trukket op i hånden før optagelsen. De to sæt er derfor ikke
det samme, og forskellen er selve fundet.

JPG kan ikke pixelmåles her: Pillow kan ikke indlæses på maskinen (Python 3.14 mangler
`Lib/tempfile.py`), og den håndskrevne PNG-læser dekoder ikke JPEG. Derfor blev der hentet
PNG'er.

**Mangler stadig:** ét sæt af de tre fodræk-ark i udfoldet tilstand. MS-04, MS-05 og MS-06
kan ikke lukkes uden dem.

## Status

| ID | Severity | Status | Ark |
| --- | --- | --- | --- |
| **MS-01** | **High** | **IMPLEMENTERET — mangler enhedsverifikation** | Configure Volume, Custom Progression, Edit Training Block |
| MS-02 | Medium | ÅBEN — AC omskrevet i v2 | Configure Volume |
| MS-03 | Low-Med | **IMPLEMENTERET — verificeret i build** | Configure Volume, Edit Training Block |
| MS-04 | Medium | ÅBEN — `[UMÅLT]` | Custom Progression |
| MS-05 | Low | ÅBEN — `[UMÅLT]` | Planned Volume |
| MS-06 | Medium | **EJERBESLUTNING** | Auto-Update Weights |

**Ændret i v2:** AC2 var uopfyldeligt som skrevet og er omskrevet — se MS-02. MS-01 og MS-03
er implementeret 2026-08-13; detaljerne står i `implementation_log.md`.

---

## MS-01 — Fem af seks ark åbner i halv højde, tre af dem med deres primære knap under skærmkanten

`ModalBottomSheet`s `sheetState` har som standard `skipPartiallyExpanded = false`. Ét ark
sætter den:

| Ark | Linje | `skipPartiallyExpanded` | Fodrække |
| --- | --- | --- | --- |
| Progression Strategy | 1876 | **true** | ingen |
| Edit Training Block | 2068 | ikke sat | `CANCEL` / `APPLY BLOCK` |
| Planned Volume | 2663 | ikke sat | ingen, kun `X` |
| Auto-Update Weights | 2359 | ikke sat | ingen, kun `X` |
| Custom Progression | 153 | ikke sat | `CANCEL` / `APPLY STRATEGY` |
| Configure Volume | 100 | ikke sat | `Cancel` / `SAVE ALL` |

Målt på enheden: Configure Volume åbner med overkant ved y≈1212 af 2400. Synligt indhold er
titlen, hjælpeteksten og **tre** af tolv muskelgrupper (CHEST, BACK, SHOULDERS). Fodrækken
er ikke delvist synlig — den er helt uden for skærmen. Custom Progression åbner tilsvarende
og klipper midt i `Backoff Intensity`.

Det tunge er sammenfaldet med den vagt de to redigerbare ark allerede har:
`MuscleTargetEditorSheet.kt:100-107` og `CustomProgressionBottomSheet.kt:153-160` sender
`sheetState` udelukkende for at hænge en `confirmValueChange`-vagt på, der fanger et swipe
nedad når der er urejste ændringer. Vagten beskytter altså præcis de redigeringer brugeren
ikke kan gemme, fordi `SAVE ALL` ligger under kanten. Den der justerer en stepper og
derefter swiper ned — den naturlige måde at lukke et ark — møder "Discard changes?" uden at
have set at der fandtes en gemme-knap.

Regel 21 er skrevet om netop dette ark, og handler om at `Save All` engang så ud til at
virke uden at gemme. Det her er samme skade fra den modsatte ende: knappen er der og virker,
men er ikke synlig.

**Specifikation:** de tre ark med en fodrække skal åbne fuldt udfoldet. Planned Volume og
Auto-Update Weights er læse-/etkontrol-ark uden fodrække og må gerne beholde den delvise
åbning — men afgør det bevidst, ikke ved at lade defaulten stå.

**Acceptkriterium AC1:** Configure Volume, Custom Progression og Edit Training Block viser
alle deres fodrække-knapper i åbningstilstanden, uden at brugeren trækker. Ét screenshot pr.
ark pr. tema, taget umiddelbart efter åbning.

---

## MS-02 — Configure Volume klipper en rækkes glyffer midt over, uden at vise at der er mere

Gælder den **udfoldede** tilstand, altså efter MS-01 er rettet, og er synlig i ejerens
JPG-evidens: QUADS-rækken skæres vandret gennem teksten af fodrækken ovenfra.

Årsagen er ikke fodrækken, men listen: `LazyColumn` har
`weight(1f, fill = false).heightIn(max = 450.dp)` (`MuscleTargetEditorSheet.kt:180-183`) mod
tolv muskelgrupper à mindst 56dp plus divider. Der er hverken fade, divider eller anden
markør ved snittet, så det læses som et layout der er gået i stykker frem for en liste der
kan rulles.

**Specifikation:** snittet skal bære en markør for at der er mere. Loggens L2 er fortilfældet
— dér måtte en fade ikke ramme en glyf. `scrollAwareFadeEdges` i `ui/components/FadeEdges.kt`
er vandret; en lodret variant findes ikke endnu.

**Acceptkriterium AC2, omskrevet i v2:** listens nederste kant bærer en synlig
rulle-markering når der er mere under, i begge temaer, og markeringen forsvinder når listen
er rullet til bunds.

> **AC2 var uopfyldeligt i v1.** Der stod "ingen glyf er delvist tegnet i nogen
> scroll-position" — det kan en frit rullende liste aldrig opfylde, kun en med snap-scroll,
> som ingen har bedt om. Samme fejl som AC5 i program-builder-runden: et kriterium skrevet
> ud fra symptomet i stedet for ud fra hvad der skal være sandt. Fundet står, kriteriet er
> rettet.

**Ikke implementeret endnu, og det er bevidst.** Retningen afhænger af hvordan listen ser ud
når MS-01 har gjort arket fuldt udfoldet — `weight(1f, fill = false)` + `heightIn(max = 450.dp)`
kan vise sig at være rigtigt, forkert eller overflødigt, og det kan ikke afgøres uden at se
det. Kræver enheden.

---

## MS-03 — `Cancel` står i sætningsform ved siden af `SAVE ALL` i samme fodrække

`IronLogPrimaryButton(text = …)` versaliserer centralt med `Locale.ENGLISH`
(`IronLogButtons.kt:146`), og dens egen dokumentation angiver formålet: *"The uppercasing
lives here so a call site passing 'Save All' and one passing 'SAVE ALL' render identically."*

`IronLogTertiaryButton` er en slot-komponent uden den konvention, så hvert kaldsted staver
selv:

| Ark | Kaldsted | Kode | Render |
| --- | --- | --- | --- |
| Configure Volume | `MuscleTargetEditorSheet.kt:336` | `Text("Cancel")` | Cancel |
| Edit Training Block | `ProgramBuilderScreen.kt:2258` | `Text("CANCEL", fontWeight = Bold)` | CANCEL |

I Configure Volume står de to former ved siden af hinanden i samme række.

**Specifikation:** giv den sekundære knap den samme centrale konvention som den primære, så
kaldsteder ikke kan stave forskelligt. En `text`-overload der spejler den primære er den
oplagte form; slot-varianten beholdes til indhold der ikke er en label.

**Acceptkriterium AC3:** de to knapper i enhver fodrække har samme bogstavform, og et
kaldsted kan ikke vælge anderledes uden at gå uden om komponenten.

---

## MS-04 — `[UMÅLT]` Fade-kanten på Backoff Intensity ligger hen over et tal

Ses i ejerens JPG: den højre fade dækker dele af `-10%`. Samme klasse som loggens L2, der
allerede er lukket dér.

Bemærk at den venstre chip er klippet **med vilje**: `LaunchedEffect` i
`CustomProgressionBottomSheet.kt:132-145` ruller rækken så den valgte chip centreres. Det er
ikke fundet, og skal ikke "rettes".

**Kan ikke afgøres endnu** — mine PNG'er viser arket delvist udfoldet, hvor rækken er
klippet af skærmkanten. Kræver et udfoldet screenshot i begge temaer.

**Acceptkriterium AC4:** ingen glyf i chip-rækken måler under 4,5:1 mod sin flade, i nogen
scroll-position, i begge temaer.

---

## MS-05 — `[UMÅLT]` Advarselsfarven i Planned Volume skifter mellem temaerne

`Under -29%` og dens ikon er mørk orange i lyst tema og gul i mørkt. Det kan være
`signalPalette(SignalRole.WARNING)` der arbejder som tilsigtet, og det kan være drift.
Afgøres mod tokens og mod rendrede pixels i begge temaer.

**Acceptkriterium AC5:** advarselsteksten måler ≥4,5:1 mod arkfladen i begge temaer, og
farveskiftet er enten bevidst og skrevet ned, eller væk.

---

## MS-06 — EJERBESLUTNING: Auto-Update Weights er et ark om én kontakt, der dublerer rækken bag det

Arket indeholder en overskrift, én sætning og én `Switch`
(`ProgramBuilderScreen.kt:2388-2410`). Rækken det åbnes fra bærer allerede en `ON`/`OFF`-pille
der viser samme tilstand, og kontaktens label — `"Update weights after each workout"` —
gentager både arkets titel `"Auto-Update Weights"` og dets beskrivelse `"Writes progressed
weights back into the plan after each session."` Tre formuleringer af samme sætning, over
hinanden.

Regel 26 rammer teksten. Men om arket overhovedet skal findes, frem for at rækken selv
skifter tilstand, er en designbeslutning der ændrer hvordan indstillingen betjenes — regel 16.
**Ikke lukket af en agent.**

---

## Ikke fund

Skrevet ned så ingen "retter" dem:

1. **Den klippede venstre chip i Backoff Intensity** er auto-centreringen i
   `CustomProgressionBottomSheet.kt:132-145`, ikke et layoutbrud.
2. **`Undo changes` er grå det meste af tiden.** Den er `enabled = isDirty`
   (`MuscleTargetEditorSheet.kt:176`), og en deaktiveret kontrol er undtaget WCAG 1.4.3.
3. **Ark uden fodrække har `X`, ark med fodrække har ikke.** Det er konsistent, ikke rod:
   øjeblikkeligt virkende ark lukkes med `X`, redigerende ark med Cancel/Apply.
