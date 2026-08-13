# Owner decisions

Valg truffet af `ui-builder` som ikke entydigt fulgte af handoffen. Alle kræver ejer-review.

**Denne fil bærer også de tre ejerønsker O1–O3.** De er ikke fund fra auditten og har derfor intet
`S`-ID i handoff v1 — de kom direkte fra ejeren efter at handoffen var skrevet. De står her frem for
kun i implementeringsloggen, fordi `ux-qa` læser loggen SIDST og med vilje som builderens ræsonnement.
Acceptkriterierne herunder er det QA skal dømme O1–O3 imod.

---

## [2026-08-13] - Ejerønske for skærm: `modelsheet-loggings` (#O1)

- **Ejerens ord:** "På qickpicker sakl equipment ikke stå med caps."
- **Hvad der var:** `QuickExercisePickerSheet` skrev `equip.name.replace("_", " ")` i øvelsesrækken —
  enum-konstanten som den står i koden: "MACHINE", "BARBELL". Filter-chippen for samme værdi tre
  rækker længere oppe skrev "Machine". Samme ord, to kasser, på én skærm.
- **Beslutning:** begge går nu gennem `EquipmentType.displayLabel()`.
- **Autonomt undervalg:** tomlistens `"No ${...lowercase()} exercises in this group"` er **ikke** rørt.
  Den står midt i en sætning, hvor små bogstaver er korrekt engelsk; `displayLabel()` ville give
  "No Barbell exercises in this group".
- **Fravalgt:** at rette kun rækken. De to ville kunne drifte fra hinanden igen næste gang nogen rører
  den ene — det var netop sådan afvigelsen opstod.
- **AC1:** ingen tekstknude i Add Exercises indeholder et udstyrsnavn med versaler.
- **AC2:** chip og rækkeunderetiket viser samme kasse for samme værdi.
- **Lukket på:** `dump-addex-udstyr-case-efter-fase3.xml`. Chips y=1924–1968: `Barbell`,
  `Bodyweight`, `Cable`. Rækker x=44, y=2124 og y=2299: `Machine`, `Barbell`. Nul knuder med
  `MACHINE`/`BARBELL`/`CABLE`/`DUMBBELL`/`BODYWEIGHT`.
- **Status:** `[EJERØNSKE - Udført og målt]`

---

## [2026-08-13] - Ejerønske for skærm: `modelsheet-loggings` (#O2)

- **Ejerens ord:** "på looging sidne skaL TEKSTEN UNDER DATOEN MAX VÆRE 7 TEGN."
- **Hvad der var:** strimlen viste "LOWER 2 - HI…" og "UPPER 2 - VO…", afkortet af bredden frem for
  af en regel.
- **Beslutning:** `capDayTypeLabel()` i `DateStrip.kt`, `DayTypeMaxChars = 7`, efterfulgt af et
  synligt "…" når der er klippet. `maxLines = 1` + `TextOverflow.Ellipsis` bliver stående til den
  smallere sag hvor otte glyffer alligevel ikke er plads.
- **Autonomt undervalg — læsningen af "maks 7 tegn":** syv tegn INDHOLD, plus afkortningstegnet som
  ottende glyf.
  - **Fravalgt:** seks tegn plus "…" for at ramme syv glyffer i alt. Det ville koste blok-nummeret —
    "UPPER…" i stedet for "UPPER 2…" — og dermed netop den halvdel der identificerer dagen.
  - Valget er pinnet i testen `the cap counts content, not the mark`, så en anden læsning bliver en
    bevidst ændring frem for en tavs.
- **Det er ikke `take(5)` der kommer tilbage.** LX18 fjernede en `take(5)` præcis fordi den klippede
  lydløst og gjorde `Ellipsis` til død kode. Her er et snit altid mærket.
- **AC1:** ingen dagtype-etiket i strimlen er længere end syv tegn plus mærket.
- **AC2:** en etiket der er klippet, ender på "…". En etiket på syv tegn eller derunder gør ikke.
- **Lukket på:** `DayTypeLabelTest` (5 tests, inkl. LX18's "FULLBODY" — otte tegn, ét over grænsen)
  plus `dump-strimmel-syv-tegn-efter-fase3.xml`: `LOWER 1…`, `LOWER 2…`, `UPPER 2…`.
- **Konsekvens:** syv tegn rammer godt på ejerens nuværende data, hvor navnene hedder "UPPER 2 -
  VOLUME". Det er held, ikke design. Hedder en dagtype "LOWER/UPPER SPLIT A", er de syv første tegn
  ikke nødvendigvis den informative del.
- **Status:** `[EJERØNSKE - Udført og målt]`

---

## [2026-08-13] - Ejerønske for skærm: `modelsheet-loggings` (#O3)

- **Ejerens ord:** "Fjern datoen i topbaren på llogging siden."
- **Hvad der var:** `IronLogScaffold` skrev "TODAY · Thu, Aug 13 · UPPER 3 - SPEED".
- **Beslutning:** datoen er ude. Nu "TODAY · UPPER 3 - SPEED", og på en anden dag bare
  "LOWER 2 - HINGE". `TOP_BAR_DATE`-formatteren er slettet med sin sidste bruger.
- **AC1:** topbaren indeholder ingen datostreng på nogen dag.
- **AC2:** "TODAY"-præfikset står stadig på dagens side og er fraværende på andre dage.
- **Lukket på:** `dump-topbar-idag-efter-fase3.xml` (`Intensification · Wk 2\nTODAY · UPPER 3 -
  SPEED`) og `dump-topbar-ikke-idag-efter-fase3.xml` (11. august: `Intensification · Wk 2\nLOWER 2 -
  HINGE`).

### Risikoen ved O3, som er ejerens at bære — men som skal være set

Kommentaren LX3 samme sted siger hvorfor datoen kom: **datostrimlen kollapser når en øvelse foldes
ud**, så topbaren kan være det eneste på skærmen der siger hvilken dag der logges i. At logge i den
forkerte dag kan appen ikke fortryde.

Det der overlever er "TODAY": til stede i dag, fraværende alle andre dage. **Fravær er en stillere
advarsel end en dato.** Derfor:

- Fjern ikke også "TODAY"-præfikset.
- Indtræffer fejl-dag-hændelsen nogensinde, er det denne linje der skal ses på først.

Ejeren har fået dette forelagt og har bedt om fjernelsen alligevel. Det er noteret som en accepteret
risiko, ikke som et overset hensyn.

### Ikke omfattet

Topbarens dagtype er **ikke** cappet til syv tegn. O2 gjaldt teksten under datoen i strimlen;
topbaren har plads og viser hele navnet ("UPPER 3 - SPEED"). De to steder viser med vilje forskellig
længde af samme felt.

- **Status:** `[EJERØNSKE - Udført og målt, med noteret risiko]`
