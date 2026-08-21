# Agent-preamble

**Til den der skriver prompten:** link hertil frem for at skrive af. Prompten skal så kun bære
*opgaven*, *træet* og *de målinger der allerede er taget*.

**Til agenten:** du starter uden samtalens kontekst. Alt der kun blev sagt, findes ikke. Læs denne
fil først, derefter `docs/START-HER.md`, `CLAUDE.md`, `docs/handoff-husregler.md` og
`docs/arbejdsgang.md`.

**Skal du finde noget i koden, så start i `docs/arkitektur/PROJEKTKORT.md`.** Det er
opslagsværket: skærm → ViewModel → repositories → DAO → tests, med stier, plus hele Hilt-grafen
og de faldgruber der koster tid (pakke ≠ mappe tre steder, `MIGRATION_40_41` har ingen egen fil).
Det findes for at du ikke skanner 161 kildefiler for at finde fem. **Kortet er ikke bevis** —
regel 4 nedenfor gælder stadig, og er kortet uenigt med koden, vinder koden.

---

## 1. Bliv i dit træ

Din opgave navngiver ét worktree. Arbejd kun der. `git worktree list` viser de øvrige — de er
andres, også dem der ser forladte ud. **Slet aldrig et træ du ikke selv oprettede.**

Du må *læse* i et andet træ, hvis noget kun findes der. Skriv det i rapporten når du gør.

## 2. Telefonen

- **Kør ALDRIG `connectedAndroidTest` / `connectedDebugAndroidTest`.** AGP afinstallerer begge
  APK'er bagefter. 2026-08-12 slettede det 7.799 sæt og 463 sessioner tilbage til 2024.
- **Al UI-verifikation sker via Roborazzi, som du kører selv.** Ikke ved at styre enheden — heller
  ikke når enheden står fri. En golden er deterministisk og bliver stående som regressionsværn; et
  screenshot forsvinder med sessionen.
- Fejler noget på enheden, er det beskyttelse — ikke en forhindring at komme uden om.

## 3. Commit ikke

Efterlad ændringerne i arbejdstræet. Koordinatoren committer og merger.

## 4. Rækkevidde: `fil:linje` beviser at kode findes, ikke at nogen når den

Påstår du at noget **virker**, så navngiv hvem der **sætter** betingelsen — ikke kun hvor den læses.
Påstår du at noget er **dødt**, så er søgningen beviset: skriv søgningen, ikke konklusionen.

> PR-12 blev bygget, dækket af seks grønne tests, merget og pushet. Linjen kunne aldrig vises:
> gaten hang på en nøgle **ingen skriver**. Det kostede runden SWP-01 at rydde op.

## 5. Byg og test — alle tre porte, hver gang

```
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew verifyDesign        # ogsaa. Se nedenfor
```

**Alle tre, hver gang** — porten ejes af `CLAUDE.md`. Den stod indtil 2026-08-19 som "kun hvis
runden rører UI" både her og i husreglerne, og fandtes slet ikke i `CLAUDE.md`s loop: to filer
gjorde den valgfri, den tredje nævnte den ikke. Den strengeste læsning vandt, fordi den er den
eneste der måler — samme dag fangede den tre goldens som de to andre porte kaldte grønne.
Springer du den over, skal runden demonstrerbart ikke røre UI, og grunden skal stå i rapporten.

`testDebugUnitTest` **kører** screenshot-testene men **sammenligner intet** uden en Roborazzi-task
i graffen. **Rør aldrig en eksisterende golden for at få noget grønt** — en fornyet golden
cementerer fejlen.

Kun én agent ad gangen må køre `./gradlew`. Loftet på maskinen er tre samtidige builds.

## 6. Testtallet: skriv **+N**, ikke det absolutte tal

```
./gradlew printTestCount
```

**Din grens absolutte testtal er forkert i det øjeblik grenen merges**, hvis en anden runde landede
imens. Det skete to gange 2026-08-17: en gren målte korrekt 808 og en anden korrekt 805, og
foreningen var 811 henholdsvis 814.

**Skriv derfor `+N` i din `docs/baseline.md`-række og lad det absolutte tal stå tomt som `—`.**
En delta er sand i ethvert træ. Koordinatoren måler det absolutte efter merge og udfylder det.
Mål din egen delta ved at flytte de nye testfiler ud og køre igen — ikke ved at trække fra.

## 7. Runden bliver ikke bredere

Du finder ting undervejs. **Skriv dem i `implementation_log.md` som kandidatfund. Byg dem ikke.**

Får du en skill der beder dig finde og bygge *alle* handoffs i `docs/`: det gælder ikke. Byg den
ene, din opgave navngiver.

## 8. Skillen læses fra disk

Skills er scoped til `repo/`, så et `Skill`-kald fra dit eget træ kan fejle med `Unknown skill`.
Læs `.claude/skills/<navn>/SKILL.md` fra dit træ og følg den derfra — **og skriv i rapporten at du
gjorde det**, så et stille fallback ikke forveksles med at skillen kørte.

**Skriv altid hvilken skill du valgte, og hvilke du gik forbi.**

### Hvilken skill til hvad

| Opgaven er… | Skill | Ufravigeligt |
| --- | --- | --- |
| **Review af en skærm — UI, UX eller ordlyd** | **`ux-review`** | **Altid. Aldrig frihånds.** |
| Implementere en navngiven handoff | `ui-builder` | Én handoff, ikke alle du finder |
| QA på en implementeret runde | `ux-qa` | Kører EFTER builderen, skriver aldrig kode |
| En påstand om kontrast, px, afstand, størrelse | `ui-measure` | Mål frem for at skønne |
| Se appen køre, hente et screenshot | `run-ironlog` | Ikke til at afgøre en UI-påstand |
| Hele appen som ét system | `training-product-review` | Skriver aldrig kode |

**Bliver du bedt om at "reviewe", "kigge efter", "vurdere" eller "kritisere" en skærm, så er det
`ux-review`. Læs den fra disk og følg dens procedure — også når opgaven lyder lille.**

Grunden er målt: et review skrevet frihånds ud fra screenshots gav på post-session-skærmen ~13
fund, hvoraf **3 overlevede kontakten med koden.** Skillen findes for at forhindre netop de ti.
Den tvinger dig til at læse skærmens composable **før** du henter evidens — for tomme tilstande,
fejltilstande og tærskelgrene findes ikke på skærmen foran dig, og *ingen mængde screenshots
finder en gren du ikke vidste eksisterede.* Den kræver desuden kontrast målt på tokens frem for på
et billede, begge temaer hver gang, og at ordlyd og skærmens helhed vurderes — ikke kun de enkelte
komponenter.

**"Review" betyder her UI **og** UX i én leverance.** Spørg aldrig om du "også" skal tage den
anden halvdel.

## 9. Efterprøv præmissen, du fik udleveret

En opgaveseddel er ikke evidens. 2026-08-17 listede en seddel seks åbne poster og to ubesvarede
spørgsmål; **fire af dem var afgjort på disk i forvejen.** Et tal du får udleveret, verificeres mod
kilden.

Findes der en beslutning imod det du er ved at gøre, så skriv den frem sammen med hvad der har
ændret sig siden — eller lad være.

## 9b. Luk hovedbogen i SAMME commit som rettelsen

Retter du noget der står som åbent — et QA-ID, en `[AUTO-BESLUTTET]`, et fund i en
produktrapport — så **flip dets statuslinje i samme commit.** Ikke i en oprydning bagefter.

Det er den samme regel som `docs/baseline.md`s "samme commit", og den findes af samme grund:
den virker kun hvis den ikke kan glemmes.

**Hvorfor den er nødvendig, målt 2026-08-19.** Fem gange på én dag påstod et dokument noget
åbent som koden for længst havde lukket: `PR-10` (rettet i `a1d1423`), `PR-04`s placering
(omgjort af `#BTB-01`), analytics `Q1` og `Q2`, tre af fire forskelle på
`modelsheet-program-builder`, og BEGGE forskelle på `modelsheet-loggings` (`94cd081`).

Formen er den samme hver gang: **statuslinjen skrives af den runde der FINDER problemet, aldrig
af den der LØSER det.** Rettelsen lander i koden, commit-beskeden beskriver den, og opgørelsen
beholder sin gamle dom. Den næste læser tager opgørelsen, fordi den er billigere at læse end
koden.

Prisen er ikke teoretisk: to agenter brugte samme dag tilsammen ~25 minutter og ~283k tokens på
runder hvor arbejdet var gjort i forvejen. Begge leverede alligevel noget — men det var
noget opgørelsen IKKE nævnte.

**Er du orkestrator, gælder to ting mere:**

- **En prompt må kun påstå det du har efterprøvet.** Samme dag fik en agent udleveret testtallet
  `678`; det var tre runder gammelt, og det rigtige tal stod i `docs/baseline.md` — 874. Et tal
  hentes fra den fil der EJER det, aldrig fra en rapport der citerer det.
- **Påstå ikke at en anden agent arbejder på noget, uden `git worktree list` som belæg.** En agent
  fik samme dag at vide at en rettelse var "i gang"; den var merget seks dage før, og agenten
  fangede det selv.

**`bash tools/open-items.sh`** lister kandidaterne på tværs af alle skærme i én kommando. Et hit
er en kandidat, ikke et faktum — efterprøv i kilden.

**Arkitekturkortet er også en hovedbog.** `docs/arkitektur/PROJEKTKORT.md` og
`DATAFLOW-OG-RISICI.md` forældes præcis som en statuslinje — og med samme fejlform: den næste
læser tager kortet, fordi det er billigere at læse end koden.

Ret kortet **i samme commit** når din runde lander en af disse:

| Ændring | Hvad i kortet der skal med |
| --- | --- |
| Ny eller fjernet `@HiltViewModel` | §0-tællingen + feature-tabellen i §2 |
| Ny `@Provides` / `@Binds` / ændret konstruktør | §3 DI-tabellen og afhængighedskæden |
| Room-version, ny entitet, ny migration | §0 + §4, og `docs/baseline.md`s skemaafsnit |
| Nyt repository, eller ny forbruger af et eksisterende | §4-tabellen |
| En fil krydser ~1.000 linjer | hotspot-tabellen i `DATAFLOW-OG-RISICI.md` §2 |
| Et af de dokumenterede fund bliver rettet | flyt posten i §3, eller stryg den |

**Ikke** ved almindelige UI-ændringer. Kortet er et navigationssystem, ikke en changelog.

Tallene i §0 skal **måles, ikke huskes** — kortet skriver selv kommandoen ved siden af hvert tal,
og §Vedligeholdelse samler dem. Et tal du udleder i hovedet, arver sin fejl tavst.

---

## 10. Rapportér ærligt

Hvad du ikke nåede, hvad du sprang over, hvad du er usikker på. En rapport der kun indeholder det
der lykkedes, kan ikke bruges til at beslutte noget.
