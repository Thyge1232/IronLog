# Venter på ejeren

Ting Claude ikke kan eller ikke bør afgøre alene. Slet en linje når den er afgjort — og skriv
afgørelsen ind i det dokument den hører til, ikke kun her.

Sidst opdateret: 2026-08-12.

---

## Åbne beslutninger

**Ingen.** Alle otte punkter fra `docs/app-coherence-audit.md` er afgjort 2026-08-12. AC5
(fire filer over 2.000 linjer), AC6 (opvarmning, kropsvægt, PR-liste) og AC7 (indsætningsrester
i `Screen.kt`) er ikke beslutninger, men arbejde der ikke er taget.


**AC3 + AC4 er afgjort og udført 12/8:** AI-eksporten er flyttet til Analytics' topbar og
Settings > Data; den frigjorte faneplads er nu en Settings-skærm. To indstillinger virker for
første gang: hviletiden persisteres, og timer-lydens kontakt findes.

**AC2 er afgjort og udført 12/8:** deload-tabellerne er fjernet — `MIGRATION_37_38`, skema 38,
verificeret på enheden: `user_version` 38, alle tre tabeller væk, 7.799 sæt urørte.

**AC8 er afgjort og rettet 12/8:** id-0-rækker omnummereres ved gendannelse, og de ti forældreløse
triceps-sæt fra maj–juni er samlet med den levende "Daisy Chain Triceps" efter ejerens valg.

**AC1 er afgjort 12/8:** noter hører på øvelsen, hvor de allerede virkede. `set_inputs.note`,
`painLevel` og `painLocation` er slettet — se `app-coherence-audit.md`. Migrationen er
verificeret mod SQLite, men `MigrationTest` kunne ikke køre på telefonen (MIUI afviser
test-APK'en), så Room's skemavalidering ved åbning er ikke bevist på enheden.

---

## Afgjorte beslutninger

Alt hvad der stod her før er afgjort. Det sidste punkt, PL1, blev lukket ved at måle frem for
at vælge — se `program-screens-audit.md`.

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
3. **Sæt-kortets to knapper** (LX29 → LX29f, fire forsøg). De er nu **to ens piller**, 36 dp
   høje, tynd kant, ingen fyld, centreret under tabellen med 144 dp bredde hver.
   Frekvensforskellen bæres af farven (Add i blå, Remove i grå), ikke af formen. Formen er den
   samme familie som `0/3`-badgen og timerens interval-chip. **Ikke set på skærm** — bygget og
   installeret, men `installDebug` lukkede appen.
4. **Talstørrelserne i sæt-rækken** (LX30 + LX31). Kg/reps/RPE gik fra 20 til 18 sp efter din
   beslutning, og SET-tallet fra 14 til 16 sp. Hierarkiet er nu: værdi 18 > indeks 16 >
   øvelsesnavn 16. Sig til hvis værdierne er for små eller SET-tallet stadig for stille — for
   det sidste er næste håndtag farven, ikke størrelsen.
5. **De længste knaplabels** — "APPLY BLOCK" og "COPY TO WED, AUG 13" — krymper nu automatisk
   frem for at ombryde. Sig til hvis en af dem står mærkbart mindre end sine naboer.
