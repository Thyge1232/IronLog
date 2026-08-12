# Venter på ejeren

Ting Claude ikke kan eller ikke bør afgøre alene. Ført løbende, så en autonom omgang ikke
skal stoppe for at spørge. Slet en linje når den er afgjort — og skriv afgørelsen ind i det
dokument den hører til, ikke kun her.

Sidst opdateret: 2026-08-12, efter runde 9 af `ui-patterns-audit.md`.

---

## 1. Se målvægten på skærmen (P29) — den vigtigste

Pladsholderen i sæt-cellen — **den programmerede målvægt/reps/RPE** — er gjort mørkere:
alpha 0,3 → 0,60. Den målte 1,94:1 i lyst tema, altså langt under 4,5:1-gulvet, på det tal
man læser for at vide hvad der skal på stangen.

**Hvorfor det venter:** cellen findes kun i en aktiv, ufuldført session. Den kan ikke
fremkaldes uden at oprette træningsdata på din rigtige log.

**Hvad du skal gøre:** ved næste session, se på et ulogget sæt. Målvægten skal være tydeligt
læsbar, men stadig lettere end et indtastet tal (som er Bold — vægtforskellen er bevaret med
vilje). Sig til hvis den nu er for kraftig; 0,60 er den laveste værdi der består i begge
temaer på begge skærme, så vejen ned kræver en anden mekanisme end alpha.

## 2. Bundnavigationens ikoner er 2 dp større (P28)

22 dp → 24 dp, som er M3's egen `NavigationBarItem`-størrelse. 22 dp fandtes kun to steder i
hele kodebasen. Det er en synlig ændring på appens mest sete kant. **Sig til hvis den skal
tilbage** — det er én linje.

## 3. Tomme tilstandes ikon er svagt (runde 6)

`EmptyStates`' store glyf måler 2,63:1 mod WCAG's 3:1 for grafik. Den er formelt undtaget
(dekorativ, `contentDescription = null`, titlen bærer betydningen), så jeg har ikke rørt den.
Men det ER det visuelle anker i hver tom tilstand. **Designvalg:** lad den være dæmpet, eller
løft alfaen så den også består som ikke-tekst.

## 3b. Se de lange knaplabels efter (P35)

Du fandt "APPLY STRATEGY" klippet i bunden — en regression fra min egen knap-ændring
(versalisering + bogstavafstand gjorde labelen for bred, og den faste 48 dp-højde klippede
anden linje). Komponenten krymper nu labelen frem for at ombryde, med 11 sp som gulv, og
arket er verificeret.

**Værd at kigge efter:** andre lange labels der nu kan stå en anelse mindre end deres naboer
— "APPLY BLOCK" i blok-arket og "COPY TO WED, AUG 13" i kopi-arket er de næstlængste. Sig
til hvis en af dem ser for lille ud; alternativet er en kortere tekst.

## 3c. Drej telefonen én gang (runde 9)

Appen låser ikke orienteringen, og auto-rotate er slået til på din telefon — **landskab er
altså nåeligt**, og ingen har nogensinde set skærmene den vej. Jeg kan ikke teste det: MIUI
nulstiller `user_rotation` inden for sekunder, og den nyere `wm`-kommando findes ikke på
denne Android-version.

**Ti sekunders opgave for dig:** drej telefonen på log-skærmen og på analytics, og sig til
hvis noget ser forkert ud. Hvis det gør, er den billige løsning at låse appen til portræt i
manifestet — en gymlogger har ingen grund til landskab.

## 4. Upushede commits på `ux/fase-1`

Flere commits fra runde 3-6 ligger lokalt. På en delt gren publicerer ethvert push begge
agenters arbejde (CLAUDE.md regel 19), så **push og merge sker kun på din udtrykkelige
anmodning**. Sig til når du vil have dem ud.

## 5. LX23 — ark ignorerer BACK (uafklaret siden 2026-08-11)

Alle `ModalBottomSheet` ignorerer BACK på denne enhed — både injiceret keyevent og den
fysiske navbar-knap, med og uden `enableOnBackInvokedCallback`. Tre hypoteser elimineret på
enheden, M3 1.4.0's kilde læst. **Kræver en anden enhed eller en M3-versions-bisektion.**
Detaljer i `docs/log-ux-audit.md` LX23. Praktisk indtil da: ark forlades via scrim, X eller
deres knapper — og alle redigerende ark har nu veto-guarden.

## 6. AI-exportens "Scheme:" (den anden agents fund)

Rapporteret i `3a36c54`: eksporten fortæller sprogmodellen et progression-scheme, appen ikke
kan kende. Tre veje blev skitseret; **valget er dit**, fordi det ændrer hvad modellen får at
vide som fakta. Ikke rørt af mig.
