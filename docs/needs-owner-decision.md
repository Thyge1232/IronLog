# Venter på ejeren

Ting Claude ikke kan eller ikke bør afgøre alene. Ført løbende, så en autonom omgang ikke
skal stoppe for at spørge. Slet en linje når den er afgjort — og skriv afgørelsen ind i det
dokument den hører til, ikke kun her.

Sidst opdateret: 2026-08-12, efter auditen af programlisten og -byggeren.

---

## Tilbage: tre ting kun ejeren kan gøre

Ingen af dem er beslutninger — de er observationer der kræver øjne eller en enhed, jeg ikke
kan skaffe.

### 1. Se målvægten ved næste session (P29)

Pladsholderen i sæt-cellen — **den programmerede målvægt/reps/RPE** — er gjort mørkere:
alpha 0,3 → 0,60. Den målte 1,94:1 i lyst tema, altså langt under 4,5:1-gulvet, på det tal
man læser for at vide hvad der skal på stangen.

Cellen findes kun i en aktiv, ufuldført session, så den kan ikke fremkaldes uden at oprette
træningsdata. **Ved næste session:** se på et ulogget sæt. Målvægten skal være tydeligt
læsbar, men stadig lettere end et indtastet tal (Bold — vægtforskellen er bevaret med
vilje). 0,60 er den laveste værdi der består i begge temaer på begge skærme, så vejen ned
kræver en anden mekanisme end alpha.

### 2. Drej telefonen én gang (runde 9)

Appen låser ikke orienteringen, og auto-rotate er slået til — **landskab er nåeligt**, og
ingen har set skærmene den vej. Jeg kan ikke teste det: MIUI nulstiller `user_rotation`
inden for sekunder, og `wm set-user-rotation` findes ikke på denne Android-version.

Drej telefonen på log-skærmen og på analytics. Ser noget forkert ud, er den billige løsning
at låse appen til portræt i manifestet — en gymlogger har ingen grund til landskab.

### 3. Kig efter de lange knaplabels (P35)

"APPLY STRATEGY" blev klippet fordi tekst-overloaden versaliserer og lægger bogstavafstand
på. Komponenten krymper nu labelen frem for at ombryde, med 11 sp som gulv. De næstlængste
er **"APPLY BLOCK"** i blok-arket og **"COPY TO WED, AUG 13"** i kopi-arket. Sig til hvis en
af dem nu står mærkbart mindre end sine naboer; alternativet er en kortere tekst.

### 4. Er "Create Program" for stille? (PL1 — designvalg)

Listeskærmen har to opgaver: vælg et program, og lav et nyt. Den første er en solid blå
56 dp-knap (CONTINUE); den anden er en **grå** FAB.

Det er bevidst — koden dokumenterer at CONTINUE skal være *"skærmens eneste solide primary
(north star)"*. Men den beslutning stammer fra log-skærmens logik. På listeskærmen er
CONTINUE en genvej til noget LOG-fanen allerede er indgangen til, mens "lav et nyt program"
kun findes her.

**Jeg har ikke rørt det** — at flytte emfase mellem to knapper er et designvalg, ikke en fejl.
Sig til hvis skabelses-knappen skal have mere vægt.

### 5. Se at gemme-knappen opfører sig rigtigt (PB1)

Byggeren autosaver. Den permanente **SAVE PROGRAM**-FAB vises nu kun når den har noget at
udrette: mens programmet er en kladde der aldrig er committet, eller mens der er en ændring
inde i debounce-vinduet. For et eksisterende, rent program er den væk — undertitlen bærer
tilstanden alene.

Det kan ikke miste data (autosave skriver allerede committede programmer, og BACK flusher),
men det er en synlig adfærdsændring. **Kig efter:** at knappen kommer tilbage så snart du
redigerer, og at et helt nyt program stadig har den fra start.

---

## Parkeret: LX23 — ark ignorerer BACK

Alle `ModalBottomSheet` ignorerer BACK på denne enhed — injiceret keyevent og fysisk
navbar-knap, med og uden `enableOnBackInvokedCallback`. Tre hypoteser elimineret, M3 1.4.0's
kilde læst. **Kræver en anden enhed eller en M3-versions-bisektion.** Detaljer i
`docs/log-ux-audit.md` LX23. Praktisk indtil da: ark forlades via scrim, X eller deres
knapper, og alle redigerende ark har veto-guarden.

---

## Afgjort 2026-08-12

| Punkt | Afgørelse |
|---|---|
| Bundnavigationens ikonstørrelse | **Behold 24 dp** (M3's `NavigationBarItem`-standard). 22 dp fandtes kun to steder og var ubegrundet |
| Tomme tilstandes ikon (2,63:1) | **Lad det være dæmpet.** WCAG-undtagelsen er reel — ikonet er dekoration, titlen bærer betydningen. At løfte det ville få "ingenting her" til at råbe |
| Push og merge | **Udført** — ni commits fra runde 3-9 pushet og merget til main |
| AI-exportens "Scheme:" | **Var allerede lukket** af den anden agent 11/8 ad vej 2: linjen OG feltet fjernet, fordi appen ikke kender et scheme på programniveau. Punktet stod forældet på denne liste |
