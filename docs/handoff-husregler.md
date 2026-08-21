# Husregler for en byggerunde

Det der gælder **hver** runde, uanset skærm og fund. En handoff linker hertil frem for at skrive
det af; står der noget i en handoff der modsiger denne fil, er handoffen den nyere og vinder —
men skriv i loggen at den gjorde.

Filen findes, fordi de samme tre afsnit stod ordret i seks handoffs i træk, skrevet forfra hver
gang. Det er ikke kun spild: to kopier af samme regel driver fra hinanden, og så er der ikke
længere én regel.

---

## 0. Læs før du skriver

**Før en handoff skrives — ikke før den bygges:**

1. **`ls .claude/skills/`.** Skriv hvilken skill runden bruger, og hvilke den fravalgte. Der er
   seks, og det er nemt at bruge dem man husker frem for dem der passer.
2. **`docs/<område>/owner_decisions.md`** for hvert område runden rører. **Citér de poster den
   rører ved.** Findes der en beslutning imod, så skriv den i handoffen sammen med hvorfor runden
   alligevel er den rigtige — eller lad være med at skrive handoffen.
3. **`docs/arkitektur/PROJEKTKORT.md`** for hvert område runden rører. Kortet navngiver skærm,
   ViewModel, repositories, domain-objekter og de relevante testklasser med sti — så handoffen
   kan pege på filerne frem for at bede byggeren om at lede. Er kortet uenigt med koden, **vinder
   koden**; ret kortet i samme commit som rettelsen (preamblen §9b).

De to første er sprunget over samme dag, og begge kostede:

> **SWP-01** blev en hel ekstra runde, fordi PR-12's handoff efterprøvede at koden fandtes og ikke
> at nogen nåede den. **PR-10's handoff** bad om præcis den konsolidering en stående post forbød
> med ordene *"Spørg. Ret ikke."* — byggeren fandt den, handoffen burde have. **BTB-01** satte en
> programbred linje på øvelsesfanen, fordi ingen læste hvad fanerne allerede betød.

Det er samme fejlform tre gange: at gå i gang uden at se efter hvad der allerede findes.

**En skill kan være til stede uden at kunne kaldes.** Skills registreres ved sessionsstart, så en
agent i en session der begyndte før en skill blev ændret, får `Unknown skill: <navn>`. Det skete
for begge agenter 2026-08-17. Læs `SKILL.md` fra disk og følg den derfra — og **skriv i rapporten
at du gjorde det**, så et stille fallback ikke forveksles med at skillen kørte.

---

## 1. Telefonen

**Kør ALDRIG `connectedAndroidTest` eller `connectedDebugAndroidTest`.**

AGP installerer app-APK'en og instrumenterings-APK'en, kører testene, og **fjerner begge igen**.
Intet advarer dig. 2026-08-12 blev `MigrationTest` — de tests der findes for at beskytte
historikken — kørt for at verificere `MIGRATION_36_37`, og kørslen slettede den database, de
skulle vogte: 7.799 sæt og 463 sessioner tilbage til 2024-07-30. Det var kun muligt at redde,
fordi ejeren havde taget en manuel backup ni minutter forinden.

Bemærk hvordan det begyndte: første forsøg **fejlede** med `INSTALL_FAILED_USER_RESTRICTED`, fordi
MIUI blokerede instrumenterings-APK'en. Den fejl blev behandlet som en forhindring at komme uden
om. **Fejler noget på enheden, er det beskyttelse — ikke en forhindring.**

Skal en migration verificeres: gør det fra Python mod en rigtig SQLite-fil, eller på en anden
enhed. Se CLAUDE.md regel 3b.

**Resten af adb er derimod fri** — `screencap`, `uiautomator dump`, `installDebug`, start af appen,
`input tap`. `installDebug` er sikker: samme signering, en opdatering frem for en geninstallation,
og appens data overlever. Spørg ikke om lov; gør det og rapportér.

---

## 2. Byg og test — alle tre porte, hver gang

```
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew verifyDesign
```

**Porten ejes af `CLAUDE.md`** (afsnittet "Commands"). Den siger alle tre efter enhver ændring i
produktionskode, hvorfor `testDebugUnitTest` alene ikke er nok, og at et oversprunget
`verifyDesign` kræver en runde der demonstrerbart ikke rører UI — med grunden i rapporten. At to
`./gradlew` ikke må køre samtidig er samme fils regel 9. Slå det op der frem for her.

Denne fil bar indtil 2026-08-19 sit eget svar: overskriften hed "begge, hver gang", og
`verifyDesign` stod under "rører runden UI". Den var dermed den mildeste af tre uenige filer —
mens både `CLAUDE.md` og `docs/arbejdsgang.md` beskrev den som den strengeste. Den peger nu opad
frem for at svare selv; rangordenen står i `docs/arbejdsgang.md` afsnit 0.

Det denne fil ejer, er målingen af hvorfor den tredje port ikke kan udledes af de to første:

**`testDebugUnitTest` kører screenshot-testene, men sammenligner INTET.** Uden en Roborazzi-task i
graffen er `captureRoboImage` en no-op, så testene består uanset hvad pixlerne siger. Efterprøvet,
ikke antaget: `DividerHairline` blev flyttet 0,65 → 0,40, og `testDebugUnitTest` svarede BUILD
SUCCESSFUL, mens `verifyRoborazziDebug` fejlede begge token-ark.

`verifyDesign` = `designRules` + `verifyRoborazziDebug`.

**Den kendte rækkefølgefejl er rettet 2026-08-17 (GO-01), og `verifyDesign` er grøn.**
`relative strength card light` / `... with a single session` fejlede, fordi Vico leverer sin model
over `Dispatchers.Default` — en rigtig tråd, som hverken `waitForIdle` eller Roborazzi kan vente
på — så capture'en kunne vinde kapløbet og fotografere kortet uden diagram. Screenshot-testen
renderer nu under `LocalInspectionMode`, hvor Vico leverer synkront. Forløbet står i
`docs/analytics/implementation_log.md` [2026-08-17].

**Fejler `verifyDesign` nu, er det dit.** Rør ikke goldens for at få den grøn — en fornyet golden
cementerer bare fejlen. Spørgsmålet om den skulle være en hård port i `CLAUDE.md`s loop er
afgjort 2026-08-19: det er den.

---

## 3. Testtallet

```
./gradlew printTestCount
```

Parser JUnit-XML'en i `app/build/test-results/testDebugUnitTest/`. **Skriv ikke din egen parser**,
og læs ikke tallet af Gradles konsoloutput — det rapporterer per-modul-totaler, der ikke overlever
en up-to-date-kørsel.

Tasken har med vilje ingen `dependsOn`, så resultaterne kan være forældede. Den skriver derfor
hvor gamle de er. Står der andet end `just now` eller få minutter, så kør testene igen før du
citerer tallet.

**Se også på `suites`.** En `--tests`-filtreret kørsel efterlader friske resultater for nogle få
klasser, så tasken svarer `tests=3 … suites=1` og kalder det `just now`. Projektet har 50+ suites;
et tal langt under betyder at sidste kørsel var filtreret — ikke at tests er forsvundet.

Ændrer runden antallet, skal `docs/baseline.md` opdateres i **samme commit** — med en linje der
siger hvad der kom til, ikke bare tallet. Filens egen indledning forklarer hvorfor: tallet blev
engang givet videre mundtligt som 262, 282, 292 og 302, alle forkerte på det tidspunkt de blev
brugt.

---

## 4. Bevis før du sletter

Enhver sletning skal have en søgning bag sig, og **søgningen skal citeres i loggen** — ikke dens
konklusion. "Ingen læsere" er en påstand; `grep -rn "feltnavn" app/src/ --include=*.kt` med fire
hits, alle fire i erklæringsfilen selv, er et bevis.

Det gælder også den anden vej. **Bygger du noget der skal vises, så find kaldsvejen fra skærmen og
ned, og skriv den i loggen.** Grønne tests beviser at en funktion regner rigtigt, ikke at nogen
kalder den — se `SWP-01` for hvad det koster.

---

## 5. Runden bliver ikke bredere

Du finder ting undervejs. **Skriv dem i `implementation_log.md` som kandidatfund. Byg dem ikke.**

Et fund der bliver bygget uden om en beslutning, er et fund ejeren aldrig fik lov at prioritere.

---

## 6. Ingen ny definition af noget der har én

Før du skriver en formateringsfunktion, en tærskel eller en omregning: søg efter den. Er den der,
så genbrug den — gør den om nødvendigt `internal` frem for at kopiere den.

To definitioner af samme regel, én fil fra hinanden, er CLAUDE.md regel 14's fejlform, og den har
kostet denne kodebase mindst tre gange.

---

## 7. Log valgene — og fravalgene

`docs/<område>/owner_decisions.md` og `docs/<område>/implementation_log.md`.

**Fravalgene er den halvdel der glemmes, og den der er værd mest.** At noget blev valgt, kan
læses af koden; at tre alternativer blev overvejet og hvorfor de faldt, kan kun læses her. Uden
det genforeslår næste runde det ejeren allerede har sagt nej til.

Træffer du selv en beslutning, der ændrer hvad appen **siger** til brugeren, så markér den
`[AUTO-BESLUTTET - Kræver ejer-review]` og skriv begrundelsen. Du skal træffe den — men den skal
kunne rulles tilbage billigt.

---

## 8. Commit ikke

Efterlad ændringerne i arbejdstræet, medmindre du udtrykkeligt bliver bedt om andet.

---

## 9. Statuslinjens vokabular

En statuslinje skal kunne læses af `tools/open-items.sh` og af den næste agent uden at gætte.
I dag findes ti forskellige `[LUKKET …]`-varianter og to stavemåder af `[AUTO-BESLUTTET]`.

**Klammen skal begynde med ét af tre ord:**

| Form | Betyder |
| --- | --- |
| `[ÅBEN]` | Ingen har afgjort den. En agent kan tage den |
| `[AUTO-BESLUTTET — kræver ejer-review]` | Builderen valgte konservativt. Ejeren skal se den |
| `[LUKKET <dato> — <hvorfor>]` | Afgjort. Begrundelsen er fri tekst og bør være der |

Friteksten efter tankestregen er velkommen — den er ofte det mest brugbare i posten. Det er kun
**det første ord i klammen** der skal være ét af de tre, så en søgning kan skelne en åben post
fra en lukket uden at læse sætningen.

Gamle poster skrives ikke om med tilbagevirkende kraft; reglen gælder fra 2026-08-19 og fremad.
