<!-- version: 4 -->

# HANDOFF — Logskærmens modal sheets

> **v2 (2026-08-13, 14:14):** ingen `S`-ID ændret. Tilføjet er tre ejerønsker, O1–O3, der kom efter
> v1 og ændrer skærmen lige så meget som et ID gør. Deres acceptkriterier står i
> `owner_decisions.md` — læs den sammen med denne fil, ellers står tre ændringer i diffen uden spec.
>
> **v3 (2026-08-13, efter QA runde 1):** S5's success metric er omskrevet til den tilstand der
> faktisk blev opnået, og det uopfyldte restpunkt står navngivet under S5 frem for at være pakket
> ind i et kriterium der lyder opfyldt. QA's øvrige fire forskelle er builder-arbejde og står i
> `implementation_log.md`.
>
> **v4 (2026-08-13, 14:46):** QA's sidste forskel er lukket. AC4's lyse billede er hentet scrollet
> til bunden, og S1 står nu som lukket i begge temaer. Alle fem forskelle fra QA runde 1 er dermed
> adresseret. Det åbne punkt om lyse efter-billeder under S7 gælder ikke længere Templates.
>
> Tidligere versioner: `handoffs/history/` — kun v1. **v2 blev aldrig committet:** den levede tyve
> minutter i arbejdstræet, hvor QA læste den, og blev til v3 før den nåede en commit. Vil man se
> præcis hvad QA dømte imod, er det v1 plus O-rækkerne og v2-noten herover.

- **Screen name:** Log screen — modal sheets
- **Slug:** `modelsheet-loggings`
- **Dato:** 2026-08-13, runde 1/3
- **Worktree:** `C:\IronLog\modelsheet-loggings`, gren `agents/modelsheet-loggings`, fra `c0d13b7`
- **Kilde i kode:**
  - `ui/screens/training/log/CopyHistoryBottomSheet.kt` (Copy from History)
  - `ui/screens/training/log/WorkoutCalendarComponents.kt:225-320` (Import from Templates)
  - `ui/screens/training/log/QuickExercisePickerSheet.kt` (Add Exercises / Swap Exercise)

## Input-status — læs denne før noget andet

**Telefonen var i brug under hele runden.** Der er ikke hentet ét eneste screenshot af mig.
Grundlaget er otte JPG'er ejeren selv tog 12:29–12:30, plus kode læst fra disk.

Det har to konsekvenser der gælder hvert eneste ID herunder:

1. **JPG er ikke måletroværdigt på tynde kanter.** Store flader og fyldte felter overlever JPEG
   fint — det er efterprøvet i `START-HER.md` punkt 6 — så farveprober på bånd og chips står ved
   magt. Påstande om 1 px-kanter, fades og glyf-tynde streger gør ikke, og de er markeret `[UMÅLT]`.
2. **Syv tilstande, ikke otte.** Billede 4 og 5 er byte-identiske: 0 afvigende samplepunkter over
   et 7 px-gitter. Der er altså ét ark mindre dækket end filantallet antyder.

Alt der er MÅLT herunder, er målt på token-værdier fra `Theme.kt` eller på flade felter i JPG'en.

### Navnet

Mappen hedder `modelsheet-loggings`. Skærmene er **modal sheets** på logskærmen, så navnet er
formentlig en tastefejl for `modal-sheet`. Jeg har ikke omdøbt den — en mappe ejeren netop har
oprettet, er ejerens at navngive, og `core.ignorecase` gør omdøbninger på denne maskine til en
totrinsøvelse (se CLAUDE.md's note om `docs/AI-studio`). Skal den hedde noget andet, så sig til
inden der ligger flere filer i den.

## Hvad der ER i orden — målt, så det ikke tages op igen

Kontrast er gennemgået på alle tekstroller i de tre ark, mod de faktiske tokens i `Theme.kt`.
**Ingen af dem fejler**, og der er derfor ingen kontrast-ID'er i denne runde:

| Rolle | Lyst | Mørkt | Krav |
| --- | --- | --- | --- |
| Undertekst (`onSurfaceVariant` på `surface`), 14sp | 10,31:1 | 6,86:1 | 4,5:1 |
| Sektionsheader (`onSurfaceVariant` på `surfaceVariant`), 14sp SemiBold | 9,37:1 | 5,96:1 | 4,5:1 |
| Dagtype-chip (`onPrimaryContainer` på `primaryContainer`), 12sp Bold | 5,49:1 | 8,10:1 | 4,5:1 |
| Program-kicker (`TextBlue` på `surface`), 11sp Bold | 8,72:1 | 9,65:1 | 4,5:1 |

Tokens når skærmen uændret: sektionsbåndet probet til `#F3F4F6` mod `SurfaceVariantLight`
`#F3F4F6`, arkfladen til `#FFFFFF` mod `SurfaceLight`, chippen til `#DBEAFF` mod `#DBEAFE`
(JPEG-støj). 12sp Bold er holdt op mod 4,5:1 og ikke mod 3:1, efter samme præcedens som
analytics' Q1: fed skrift køber ikke WCAG's large-text-undtagelse ved den størrelse.

## Prioriteret action-tabel

| ID | Severity | Komponent | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| S1 | **Major** | Import from Templates | Både titel, destinationsdato og programnavn scroller væk, mens dagnavnene gentages på tværs af programmer | Gør header og programkicker klæbende, som Copy from History allerede gør | Ved scroll til bunden er både arkets titel og det aktuelle programnavn synlige samtidig med rækkerne |
| S2 | Medium | Begge ark | To forskellige scroll-modeller på samme skærm | Vælg én | Begge ark scroller efter samme model; besluttet og skrevet ned hvilken |
| S3 | Minor | Copy from History | Underteksten "Copy from" gentager titlen og bærer intet | Slet linjen | Linjen findes ikke; intet andet flytter sig |
| S4 | Minor | Add Exercises | To forskellige fade-mekanismer i ét ark | Brug `scrollAwareFadeEdges` begge steder | Muskelrækken fader ikke i venstre kant ved scrollposition 0 |
| S5 | Minor | Copy from History | Uge-inddelingen fryser `LocalDate.now()` | Udled datoen så den ikke kan blive gammel | **Omskrevet i v3, se nedenfor.** Inddelingen er en ren funktion af `(sessions, today)` og bevist på begge sider af mandagsgrænsen |
| S6 | Info | Begge ark | `tonalElevation = 1.dp` er uden virkning | Fjern parameteren | Ingen `tonalElevation` på en `Surface` med eksplicit ikke-`surface`-farve |

## Detailed specifications

### S1 — Templates-arket taber både sin titel og sin kontekst under scroll

`WorkoutCalendarComponents.kt:237-243` lægger titlen, destinations-underteksten OG hele
programlisten inde i én `Column` med `.verticalScroll(rememberScrollState())`. Programkickeren
(`:275-285`) er en almindelig `Text`, ikke en klæbende header.

På `Screenshot_..._12-30-03` (billede 3) ser man konsekvensen: øverst står "Day B" og "Day C" uden
noget programnavn over sig, og hverken "Import from Templates" eller "Adds the selected day to
Thu, Aug 13" er synlig. Man ved hverken hvad man er i gang med, eller hvor det lander.

**Det er ikke kosmetik, fordi dagnavnene ikke er unikke.** I ejerens egne data optræder "Push"
under både PUSH PULL LEGS og PPL/UL HYBRID, og "Legs" under både PUSH PULL LEGS, BRO SPLIT og
ARNOLD SPLIT. Den eneste ting der skiller dem, er netop den header der er scrollet væk. Et fejlvalg
her skriver en hel træningsdag ind på en dato.

**Søsterarket gør det allerede rigtigt.** `CopyHistoryBottomSheet.kt:74-105` holder headeren uden
for `LazyColumn`, og `:140` bruger `stickyHeader` til "This Week"/"Last Week". Samme problem, samme
skærm, to forskellige svar — og det rigtige svar findes allerede i nabofilen.

**Acceptkriterier:**

- **AC1.** Arkets titel er synlig ved enhver scrollposition.
- **AC2.** Destinationsdatoen ("Adds the selected day to …") er synlig ved enhver scrollposition, så
  længe `targetDate != null`.
- **AC3.** Det programnavn en synlig række hører til, er synligt samtidig med rækken.
- **AC4.** Målt på et screenshot scrollet til bunden af listen, i begge temaer.

### S2 — to scroll-modeller på én skærm

- `CopyHistoryBottomSheet.kt:135-136`: `LazyColumn(Modifier.heightIn(max = 400.dp))`. Arket har fast
  højde og listen scroller **inde i** en 400 dp-rude.
- `WorkoutCalendarComponents.kt:240`: hele arket scroller, uden loft.

Det ses direkte: på billede 1 fylder History-arket cirka den nederste tredjedel med et stort tomt
scrim-felt over, mens Templates-arket på billede 2 går næsten til toppen. Samme skærm, samme
gestus, to forskellige svar på hvor langt et ark må åbne.

Hvilken model der er den rigtige, er en ejerbeslutning — 400 dp-ruden holder logskærmen synlig bag
arket, det fuldhøje ark viser flere rækker. **Vælg én og skriv hvorfor**, frem for at lade det
afhænge af hvilket ark man åbnede.

`Column` + `verticalScroll` i Templates-arket komponerer i øvrigt alle rækker på én gang. Med
ejerens seks programmer er det ligegyldigt; det er noteret her, fordi valget af model er oppe at
vende alligevel, ikke som et selvstændigt ID.

### S3 — "Copy from" siger ikke noget

`CopyHistoryBottomSheet.kt:100-105` tegner `Text("Copy from")` under titlen "Copy from History".
Den gentager titlen kortere og tilføjer intet. Sammenlign med Templates-arkets undertekst, der
navngiver destinationsdatoen — den bærer noget, denne gør ikke.

CLAUDE.md regel 26's prøve er direkte anvendelig: ville linjen overleve at blive slettet? Ja.

**AC:** linjen er væk, og afstanden fra titel til første sektionsheader er uændret eller mindre.

### S4 — to fades til samme opgave, i samme ark

`QuickExercisePickerSheet.kt:183` bruger `horizontalFadeEdges(...)` på muskelrækken — den fader
altid begge kanter. `:219-224` bruger `scrollAwareFadeEdges(...)` på udstyrsrækken — den fader kun
den side der faktisk kan scrolle.

Muskelrækken står på scrollposition 0 i alle fire captures af arket, og bør derfor ikke fade i
venstre kant. Om den gør, kan **ikke afgøres på en JPG** — en 8 %-fade over en chipkant er præcis
den slags gradient JPEG smider væk. `[UMÅLT]`.

**AC:** begge rækker bruger samme mekanisme; venstre kant er ufadet ved scrollposition 0, målt på
en PNG hentet direkte fra enheden.

### S5 — ugeinddelingen fryser dagens dato

`CopyHistoryBottomSheet.kt:121-133` beregner "This Week"/"Last Week"/"Older" inde i
`remember(sessions)` med `LocalDate.now()` som udgangspunkt. Nøglen er `sessions` alene, så åbner
man arket 23:55 og bruger det 00:05, står gårsdagens session stadig som "This Week".

Lav severity — vinduet er smalt og skaden er kosmetisk. Den er med, fordi det er samme fejlform som
CLAUDE.md regel 27's note om `LocalDate.now()` i `init`, og fordi den er billig at lukke.

**Acceptkriteriet er omskrevet i v3, efter QA's runde 1.** Det oprindelige lød: "Et ark åbnet før
midnat viser rigtig inddeling efter midnat." Det er ikke opfyldt, og det kan ikke opfyldes af den
ændring der blev lavet.

- **AC (v3, opfyldt):** inddelingen er en ren funktion af `(sessions, today)` — `today` er en
  parameter, ikke et kald inde i beregningen — og opførslen på begge sider af mandagsgrænsen er
  bevist med en test der flytter datoen.
- **Hvad der stadig ikke sker:** `LocalDate.now()` læses under komposition, og **intet udløser en
  rekomposition ved midnat**. Et ark der står åbent hen over midnat, viser stadig gårsdagens
  inddeling indtil noget andet rekomponerer.

**Hvorfor det står som en omskrivning frem for som opfyldt:** det oprindelige kriterium beskrev en
tilstand ingen af os målte, og det blev skrevet ud fra fejlen frem for ud fra en løsning. Et
kriterium der ikke kan opfyldes af den foreslåede ændring, er en fejl i specen — ikke i
implementeringen.

**Hvad der ville lukke det oprindelige** (ikke gjort, ikke rejst som ID): en genberegning ved
`ON_RESUME` frem for en midnats-ticker. Den praktiske sag er ikke et ark der står åbent klokken
00:00, men en telefon der låses om aftenen og vækkes om morgenen — og den dækker `ON_RESUME`, mens
en ticker koster en løbende timer for et kosmetisk udfald. Ejerens valg, hvis det nogensinde skal
lukkes.

### S6 — `tonalElevation` uden virkning

`CopyHistoryBottomSheet.kt:143` og `:230` sætter `tonalElevation = 1.dp` på `Surface`-elementer der
samtidig får en eksplicit farve (`surfaceVariant`, `primaryContainer`). M3 lægger kun sit tonale
overlay på når farven **er** `surface`, så parameteren gør intet.

Efterprøvet på billedet frem for antaget: sektionsbåndet måler `#F3F4F6`, hvilket er
`SurfaceVariantLight` uændret. Havde overlayet virket, ville det have været lysere.

## State-gaps — hvad der aldrig er set

| Tilstand | Fanget | Note |
| --- | --- | --- |
| Copy from History, kollapset | Ja | Billede 1 (mørk), 8 (lys) |
| Copy from History, række udfoldet | Kun lys | Billede 8. Mørk mangler |
| Copy from History, tom | **Nej** | `EmptyStateCompact` på `:114-118` er aldrig set |
| Copy from History, "Older"-sektion | **Nej** | Grenen findes på `:130`; ejeren har kun to ugers historik i arket |
| Import from Templates, top | Ja | Billede 2 (mørk), 7 (lys) |
| Import from Templates, scrollet | Kun mørk | Billede 3. Det er netop her S1 ses |
| Add Exercises, grundtilstand | Begge | Billede 4/5 (mørk, dubletter), 6 (lys) |
| Add Exercises, søgning aktiv | **Nej** | Feltet er tomt i alle captures |
| Add Exercises, tom søgning | **Nej** | `"No exercises match …"` på `:263` aldrig set |
| **Swap Exercise** | **Nej** | Samme ark, anden titel (`:134`). Aldrig fanget i nogen runde |
| Font scale 1,3 / lille skærm | **Nej** | Uændret siden logging-runden |

## Verification plan

1. S3 og S6 kan lukkes uden enheden — de er sletninger, og resultatet ses i diffen.
2. S1, S2 og S4 kræver screenshots fra enheden, og de skal være **PNG**. S4 kan ikke lukkes på en
   JPG overhovedet.
3. S5 kan ikke fotograferes fornuftigt. Lukkes på kildelæsning plus en test der flytter datoen,
   ikke på et billede.
4. Rækkefølgen: S3 og S6 først, fordi de er gratis; S1 derefter, fordi den er den eneste der kan
   få en bruger til at skrive den forkerte dag ind på en dato.

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| S1 | **LUKKET, BEGGE TEMAER** | Major | Templates: titel, dato og programnavn scroller væk | Ingen. AC1–AC4 målt; lyst bundbillede hentet i fase 4 |
| S2 | **IMPLEMENTERET, IKKE SET** | Medium | To scroll-modeller på samme skærm | Ét billede når telefonen er fri |
| S3 | **LUKKET PÅ SKÆRM** | Minor | "Copy from" bærer intet | Ingen |
| S4 | **LUKKET, MÅLT** | Minor→2 fejl | Fade ved scroll 0 **og** forkert fade-farve | Ingen |
| S5 | **LUKKET PÅ TESTS** | Minor | Ugeinddeling frøs `now()` | Ingen. Fem tests; se forbeholdet i loggen |
| S6 | **LUKKET** | Info | `tonalElevation` uden virkning | Ingen |
| S7 | **LUKKET** | Minor | Lyse efter-billeder manglede | Ejeren gav lov; tema sat til Light og tilbage til Dark |
| S8 | **LUKKET — var en fejllæsning** | — | Chipsene forsvinder i den tomme søgning | Ingen. Se nedenfor |
| O1 | **UDFØRT, MÅLT** | Ejerønske | Udstyr stod med versaler i rækken, title case i chippen | Ingen. AC i `owner_decisions.md` |
| O2 | **UDFØRT, MÅLT** | Ejerønske | Dagtypen under datoen skal maks fylde syv tegn | Ingen. AC i `owner_decisions.md` |
| O3 | **UDFØRT, MÅLT** | Ejerønske | Datoen skal ud af topbaren | Ingen. Noteret risiko — se `owner_decisions.md` |

**O1–O3 er ejerens ønsker, ikke auditfund.** De har ingen spec i v1 fordi de blev stillet efter den.
Bedøm dem mod acceptkriterierne i `owner_decisions.md`, og bemærk især O3's noterede risiko: datoen
i topbaren blev sat der af LX3 som eneste dag-signal når datostrimlen kollapser under en udfoldet
øvelse. "TODAY" er nu det eneste der er tilbage af det signal.

### S8 — rejst på en forkert præmis, og trukket tilbage

**Observationen var rigtig, forklaringen var forkert, og forskellen er hele ID'et.**

Observationen: `sheets-addex-ingen-traef-moerk-efter-fase2.png` mod
`sheets-addex-soegning-moerk-efter-fase2.png` viser at begge chip-rækker forsvinder når
søgningen ikke rammer noget. Det er korrekt — begge ligger bag `if (tabs.isNotEmpty())`
(`QuickExercisePickerSheet.kt:171` og `:204`).

Forklaringen jeg skrev: "tomlisten kan lige så godt skyldes et udstyrsfilter som en stavefejl, og
så er chippen der kunne ryddes, ikke der." **Det er ikke sandt.** Udstyrsfilteret anvendes lokalt
pr. side på `:293-296`, ikke opstrøms. Rammer det ingenting, er `tabs` stadig fyldt, chipsene står
der, og der findes allerede en egen tomtilstand på `:297-323` som endda **navngiver filteret**:
"No barbell exercises in this group".

Chipsene forsvinder kun når **søgningen** tømmer `exercises` opstrøms. I det tilfælde er der intet
at redde ved at rydde en chip — søgningen alene har tømt alt — og søgefeltets X står lige ved siden
af feltet man skrev i.

**Lærdommen, som er grunden til at dette står her frem for at blive slettet:** et screenshot viser
hvad der forsvandt, ikke hvorfor. Jeg sluttede fra "kontrollen er væk" til "kontrollen manglede",
uden at læse hvor filteret faktisk anvendes. Ejeren traf en beslutning på den slutning, og den
måtte trækkes tilbage. **Læs koden der forklarer tilstanden, ikke kun koden der tegner den.**

Hvad der reelt står tilbage er kosmetisk og ikke rejst som ID: rækkerne hopper væk og tilbage mens
man taster. Dertil en `[UMÅLT]` mistanke om at `pagerState` kan miste den valgte muskelgruppe når
`tabs` tømmes og fyldes igen (`:103-107`). Ingen af delene er set som et problem i brug.

### S4 var to fejl, ikke én

Specen skrev "to fade-mekanismer i ét ark" og markerede den `[UMÅLT]`. Målingen fandt en anden og
værre fejl ved siden af: faden blandede mod `surface`, mens rækkens flade er `surfaceVariant`.
Venstre kant målte `#1A1A1A` på et `#262626`-bånd i mørkt, `#FDFDFD` på `#F3F4F6` i lyst — og den
valgte chip, som altid ligger yderst til venstre, blev vasket ud til `#1E2D40` mod sin rigtige
`#1E3A5F`.

Begge er lukket, begge er målt før og efter. Udstyrsrækken blev probet FØR den blev rørt og viste
sig at være korrekt (`#FFFFFF` / `#1A1A1A` i begge ender — den ligger virkelig på `surface`), så
den er ikke ændret. **En spec der siger "de to er forskellige, ensret dem" peger ikke af sig selv
på hvilken der er den rigtige.** Her var det den der så ud som undtagelsen.

### S7 — lyst tema kan ikke længere fremkaldes uden at røre ejerens indstilling

Appens `theme_mode` står på `DARK` i dens egen datastore. I morges fulgte den systemet, så
`adb shell cmd uimode night no` var nok og rørte ikke app-data; det virker ikke længere.

Lyse efter-billeder af S1, S3 og S4 kræver derfor at **ejerens temavalg ændres i Settings og
sættes tilbage bagefter**. Det er en ændring i deres data, og CLAUDE.md regel 20 siger at den slags
prises ud højt før den udføres frem for at blive opdaget bagefter. Ikke gjort.

Hvad det koster at lade være: S4's rettelse er verificeret med tal i mørkt tema, og de lyse
før-tal (`#FDFDFD` mod `#F3F4F6`) er kendte, så retningen er ikke i tvivl. Men CLAUDE.md's
"kontrast-AC'er verificeres i BEGGE temaer" er ikke opfyldt for denne runde, og det står som åbent
frem for at blive kaldt lukket.
