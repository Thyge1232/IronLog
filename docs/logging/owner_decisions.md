# Owner decisions — logging

Valg truffet under implementeringen af `docs/logging/handoffs/logging-handoff.md` (v1) som ikke
entydigt fulgte af handoffen. De to første blev truffet AF ejeren undervejs; resten er tekniske
valg jeg tog selv og som kræver ejer-review.

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L1-a)

- **Konflikt/Tvetydighed:** Handoffen kræver en vedvarende afslutte-handling i nederste tredjedel, men siger ikke hvilken form. Skærmen har allerede én solid primary-flade i `Log set`, så den nye må ikke også være solid blå.
- **Beslutning:** **Truffet af ejeren.** Vedvarende bar over bundnavigationen, samme sted som `RestTimerBar` allerede bor.
- **Fravalgte alternativer:** Knap nederst i øvelseslisten (skal scrolles frem — "uden at åbne en menu" bliver "efter en swipe"); extended FAB (bedste tommelfinger-position, men en FAB er en fremhævet flade, og analytics-runden målte allerede at en FAB blev skærmens tungeste element).
- **Konsekvens:** ~48dp permanent højde under en aktiv session. Baren vises også på en fremtidig planlagt dag, fordi `hasActiveWorkout` er sand dér — uændret fra menupunktet, men nu synligt.
- **Status:** `[EJER-VALGT]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L2-a)

- **Konflikt/Tvetydighed:** AC-L2a siger "ingen glyf under 4,5:1 i NOGEN scroll-position". Det kan kun holdes hvis en chip aldrig er halvt synlig, altså med snap-scroll. En smallere fade fjerner det målte symptom, men ikke kriteriet som skrevet.
- **Beslutning:** **Truffet af ejeren.** Smal, absolut fade i dp. Snap-scroll fravalgt til denne runde.
- **Konsekvens:** AC-L2a er kun delvist opfyldt. En chip der er halvt scrollet ud har stadig svage glyffer i sine yderste 12dp. Revieweren skal enten løsne kriteriet eller åbne snap som eget ID.
- **Status:** `[EJER-VALGT — AC-L2a skal justeres]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L1-b)

- **Konflikt/Tvetydighed:** Handoffen siger "outline- eller neutral flade", ikke hvilken farve teksten skal have. `primary` er det oplagte valg og måler 4,70:1 lys / **4,11:1 mørk** mod `surfaceVariant`.
- **Autonom Beslutning:** Kanten beholder `primary` (ikke-tekst-grænse, gulv 3:1). Labelen bruger `TextBlue`, målt 7,93:1 / 8,39:1.
- **Fravalgte alternativer:** Lade labelen være `primary` og læne sig på WCAG's large-text-undtagelse — 14sp bold rammer præcis 14pt-bold-grænsen. Det er den undtagelse repoet har taget fejl af før (`titleLarge` er 18sp, ikke 22), og den er ikke værd at bruge på det ene ord der navngiver handlingen.
- **Begrundelse:** To forskellige blå på samme knap ser umiddelbart forkert ud, men de har hver sin tærskel at klare, og `TextBlue` er appens eksisterende blå-tekst-token — ikke en ny farve.
- **Konsekvens:** Labelen er en anelse lysere end kanten i mørkt tema.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L2-b)

- **Konflikt/Tvetydighed:** `scrollAwareFadeEdges` findes i to eksemplarer med forskellige defaults — `ui/components/FadeEdges.kt` (0.14) og `ProgramBuilderScreen.kt:200` (0.08). Den førstes kommentar påstår at den er den fælles, promoverede version. Fire kaldsteder peger stadig på den anden, heriblandt log-skærmen. Min første rettelse gik i den kopi der ikke bliver brugt.
- **Autonom Beslutning:** Log-skærmen flyttet til den delte kopi. Den screen-lokale kopi er **ikke** slettet, og de tre øvrige kaldsteder er ikke flyttet.
- **Fravalgte alternativer:** Slette duplikatet og flytte alle fire kaldsteder — den rigtige varige rettelse. Fravalgt fordi det er en anden skærms fil med tre andre kaldsteder, uden for denne handoffs scope, og filen var i brug af en anden agent samme dag (regel 18).
- **Begrundelse:** Adfærden er uændret for alle andre, fordi log-skærmen nu sætter en absolut bredde og dermed ikke rører nogen af de to fraktioner.
- **Konsekvens:** Duplikatet består. To implementationer af samme modifier med forskellige defaults er en fælde der allerede kostede denne runde et fejlslagent build — næste gang koster den måske en rettelse der ikke virker og ikke fejler. **Det bør åbnes som eget ID på program-builder-skærmen.**
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L3-a)

- **Konflikt/Tvetydighed:** Den godkendte PLAN sagde at de 8dp skulle betales af vægt-kolonnen, som er den bredeste.
- **Autonom Beslutning:** De betales proportionalt af alle fire vægtede kolonner.
- **Fravalgte alternativer:** Følge PLANen bogstaveligt. Det ville brække spejlingen mellem gitterets header og dens værdirækker, som `COL_WEIGHT_SET`-kommentaren udtrykkeligt kalder en del af specen — headeren fordeler de samme fire vægte, så en ændring i én kolonne skal ske begge steder eller ikke nogen af dem.
- **Begrundelse:** Afvigelsen er teknisk og har samme UX-resultat: 8dp mellem RPE og `Log set`, ingen celle under 48dp.
- **Konsekvens:** KG går fra 105,4dp til 102,9dp, REPS fra 78,3 til 76,4, RPE fra 75,3 til 73,5. `SET` fra 42,1 til 41,2 — en label, ikke et target.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L10-a)

- **Konflikt/Tvetydighed:** AC-L10a kræver fem clickable nav-noder i dumpet.
- **Autonom Beslutning:** ID'et er `SKIPPED`, og kriteriet bør trækkes tilbage.
- **Begrundelse:** Verificeret mod M3's egen kilde, læst ud af Gradle-cachen: `NavigationBar.kt:246-253` sætter `selectable(..., role = Role.Tab)` ubetinget. Både appen og M3 leverer en click-handler for det valgte punkt; det er Compose' oversættelse til `AccessibilityNodeInfo` der udelader handlingen for en valgt fane. Noden er `focusable=true selected=true`, så en skærmlæser når den og får at vide at den er valgt.
- **Fravalgte alternativer:** Håndrulle `semantics { onClick(...) }` oven på `selectable` — det ville give TalkBack en handling der ikke gør noget, udelukkende for at få et flag i et dump til at se rigtigt ud.
- **Konsekvens:** Kriteriet kan ikke opfyldes uden at slås med M3, og der er intet en bruger mister.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Noteret afvigelse: hvad handoffen ikke sagde

Handoffens L2 beskrev symptomet præcist og målt, men ikke årsagen. **Årsagen — at komponenten
findes i to eksemplarer, og at log-skærmen bruger den kopi handoffen ikke omtaler — læste jeg i
koden, ikke i specen.** Compileren fangede at min første rettelse gik i den forkerte fil.

Det er noteret her frem for lukket i stilhed, jf. skillens regel om at et hul i specen skal
være synligt for revieweren. Handoffen er ikke forkert; den er skrevet uden at nogen havde
grebet duplikatet, og det er værd at vide til næste runde.
