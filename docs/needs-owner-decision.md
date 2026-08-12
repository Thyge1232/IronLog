# Venter på ejeren

Ting Claude ikke kan eller ikke bør afgøre alene. Slet en linje når den er afgjort — og skriv
afgørelsen ind i det dokument den hører til, ikke kun her.

Sidst opdateret: 2026-08-12. **Listen er tom for beslutninger.**

---

## Ingen åbne beslutninger

Alt hvad der stod her er afgjort. Det sidste punkt, PL1, blev lukket ved at måle frem for at
vælge — se `program-screens-audit.md`.

| Punkt | Afgørelse |
|---|---|
| Bundnavigationens ikonstørrelse | Behold 24 dp (M3-standard) |
| Tomme tilstandes ikon (2,63:1) | Lad det være dæmpet — WCAG-undtagelsen er reel |
| Push og merge | Udført, flere gange |
| AI-exportens "Scheme:" | Var allerede lukket af den anden agent 11/8 ad vej 2 |
| PL1 — "Create Program"s vægt | **Lukket uden ændring.** FAB'en måler 4,08:1 / 3,96:1 mod baggrunden og 4,83:1 for labelen. Ingen defekt; alternativet var ikke målbart bedre |

---

## Parkeret: LX23 — ark ignorerer BACK

Det eneste ægte åbne punkt i hele kodebasen, og det kan ikke lukkes herfra.

Alle `ModalBottomSheet` ignorerer BACK på denne enhed — injiceret keyevent og fysisk
navbar-knap, med og uden `enableOnBackInvokedCallback`. Tre hypoteser elimineret på enheden,
M3 1.4.0's kilde læst fra Gradle-cachen. **Kræver en anden enhed eller en M3-versions-bisektion.**
Detaljer i `docs/log-ux-audit.md` LX23.

Praktisk indtil da: ark forlades via scrim, X eller deres knapper, og alle redigerende ark har
veto-guarden, så intet arbejde kan gå tabt ad den vej.

---

## Hold øje med tre ting i almindelig brug

Ingen af dem er opgaver. De er ændringer jeg ikke kunne se virke selv, fordi de kræver en
tilstand jeg ikke kan fremkalde uden at røre rigtige træningsdata eller uden en enhed jeg ikke
har.

1. **Målvægten i sæt-cellen** gik fra 1,94:1 til 4,68:1. Den vises kun på et ulogget sæt i en
   aktiv session. Den skal være tydeligt læsbar, men stadig lettere end et indtastet tal.
2. **Landskab.** Appen låser ikke orienteringen, og auto-rotate er slået til, men MIUI lader
   mig ikke fremtvinge det. Ser noget forkert ud når telefonen drejes, er den billige løsning
   at låse appen til portræt i manifestet.
3. **Sæt-kortets to knapper** (LX29 + LX29b). De stod i hver sin ende af kortet og var rå
   tekstknapper uden container. De er nu husets footer-mønster: to lige brede knapper 12 dp
   fra hinanden, "Add Set" i sekundær-tier og "Remove Sets" i tertiær. **Du kan se formen
   allerede** — "Copy from History" på den tomme log-skærm er nøjagtig den behandling "Add
   Set" har fået.
4. **Talstørrelserne i sæt-rækken** (LX30 + LX31). Kg/reps/RPE gik fra 20 til 18 sp efter din
   beslutning, og SET-tallet fra 14 til 16 sp. Hierarkiet er nu: værdi 18 > indeks 16 >
   øvelsesnavn 16. Sig til hvis værdierne er for små eller SET-tallet stadig for stille — for
   det sidste er næste håndtag farven, ikke størrelsen.
5. **De længste knaplabels** — "APPLY BLOCK" og "COPY TO WED, AUG 13" — krymper nu automatisk
   frem for at ombryde. Sig til hvis en af dem står mærkbart mindre end sine naboer.
