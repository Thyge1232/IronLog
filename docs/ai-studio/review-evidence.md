# Review-evidens — AI Coach Studio

Reviewer ejer denne fil. Builder må læse den, aldrig skrive den.

Hører til `handoffs/ai-studio-handoff.md` version 1.

---

## Før-evidens (runde 1)

Leveret af ejeren, ikke hentet via ADB. Filerne beholder deres oprindelige navne
fra telefonens galleri — de er ejerens filer, og en reviewer der omdøber en anden
parts committede evidens skaber præcis den forvirring CLAUDE.md regel 18 handler om.

Alle ligger i `docs/ai-studio/screenshots/`.

| Fil | Tilstand |
| --- | --- |
| Screenshot_2026-08-13-08-16-06-422_com.example.ironlog.png | Lyst tema, top (Period, Trend Exercises, Response Language) |
| Screenshot_2026-08-13-08-16-12-909_com.example.ironlog.png | Lyst tema, bund (Include Metrics, Prompt Preview & Export) |
| Screenshot_2026-08-13-08-16-20-496_com.example.ironlog.png | Lyst tema, exercise picker-ark |
| Screenshot_2026-08-13-08-16-29-900_com.example.ironlog.png | Mørkt tema, exercise picker-ark |
| Screenshot_2026-08-13-08-16-33-302_com.example.ironlog.png | Mørkt tema, bund |
| Screenshot_2026-08-13-08-16-37-948_com.example.ironlog.png | Mørkt tema, top |

**De er PNG, men de er ikke bedre end JPG.** Ejeren konverterede de oprindelige
JPG-filer til PNG 2026-08-13. En konvertering gendanner ikke det JPEG smed væk, og
det er efterprøvet frem for antaget: fire punkter blev probet i både den gamle
JPG fra git og den nye PNG, og gav identiske værdier — `#E9ECF1`, `#FFFFFF`,
`#D7E9FF`, `#DBEAFF`. PNG'en er altså en tabsfri beholder om allerede tabsgivende
data.

Konsekvensen for næste runde: PNG skal hentes DIREKTE fra enheden med
`adb exec-out screencap -p`. En konverteret fil ser ud som om kravet er opfyldt
uden at være det, og det er værre end en JPG der ærligt hedder JPG.

Ingen UI-dump findes for denne skærm. Alle bounds-afhængige påstande i handoffen
er derfor målt i pixels eller læst som tokens, og det står ved hver enkelt.

---

## Efter-evidens — LEVERET 2026-08-13

Alle elleve filer er hentet mellem 10:38 og 10:51 med
`adb exec-out screencap -p`, direkte fra enheden. **Ingen af dem er konverteret
fra JPG** — det var kravet efter runde 1, og A13 er dermed lukket.

Én afvigelse fra listen nedenfor, sagt rent ud frem for skjult: i lyst tema er
`ai-studio-top-efter-lys.png` og `ai-studio-trend-efter-lys.png` **samme frame**.
Trend Exercises-kortet ligger helt inde i top-capturen, så to filer ville være to
kopier af de samme pixels. I mørkt tema er de to forskellige frames, fordi kortet
dér blev fanget efter at markeringen var gendannet.

---

## Efter-evidens — det oprindelige krav

Tages som **PNG**, ikke JPG. JPEG er tabsgivende, og A4 og A5 lukkes på
pixel-probes hvor et par trins afvigelse er nok til at gøre resultatet
uafgørligt.

Placeres i `docs/ai-studio/screenshots/`.

| Filnavn | Tilstand | Lukker ID |
| --- | --- | --- |
| ai-studio-top-efter-lys.png | Lyst tema, top | A9 |
| ai-studio-top-efter-moerk.png | Mørkt tema, top | — |
| ai-studio-trend-efter-lys.png | Lyst tema, Trend Exercises-kort i nærbillede | A1, A3 |
| ai-studio-trend-efter-moerk.png | Mørkt tema, Trend Exercises-kort | A1 |
| ai-studio-export-efter-lys.png | Lyst tema, Prompt Preview & Export | A4, A8 |
| ai-studio-export-efter-moerk.png | Mørkt tema, Prompt Preview & Export | A4 |
| ai-studio-picker-efter-lys.png | Lyst tema, picker, ikke scrollet | A5, A6 |
| ai-studio-picker-efter-moerk.png | Mørkt tema, picker, ikke scrollet | A5 |
| ai-studio-picker-clearall-efter.png | Picker umiddelbart efter tryk på "Clear All" | A2 |
| ai-studio-metrics-fravalgt-efter-lys.png | Lyst tema, "Strength Trend" fravalgt | A10, A14, A15 |
| ai-studio-metrics-fravalgt-efter-moerk.png | Mørkt tema, "Strength Trend" fravalgt | A14 |

**Ét billede pr. anker.** A4 og A5 er kontrast-AC'er i to temaer og kræver hver
to filer. Ét billede har gentagne gange skjult netop det symptom kriteriet var
skrevet for at fange.

**Ændret i v2:** `ai-studio-metrics-fravalgt-efter.png` er delt i et lyst og et
mørkt. v1 bad om ét billede, fordi A10 kun handlede om hvorvidt kortet var der.
A14 er en kontrast-AC på samme tilstand, og den regel der gælder for A4 og A5
gælder så også her.

**To advarsler til den der henter dem.** Begge tilstande skriver til ejerens
prefs, og ingen af dem er dækket af en undo der virker af sig selv:

- **"Clear All"** tømmer den gemte øvelsesmængde. Snackbarens "Undo" skal trykkes
  mens den står, og valget skal derefter genlæses på en frisk capture. Ellers er
  ejerens fire valgte øvelser væk. `CLAUDE.md` regel 21: et tryk er ikke et bevis.
- **Fravalg af "Strength Trend"** ændrer `includedMetrics` i prefs. Den skal slås
  til igen bagefter, og også det verificeres på en capture.

Noter i `qa-report.md` hvilken tilstand prefs stod i før og efter. Et fravalg der
bliver liggende, ser ud som ejerens eget valg næste gang nogen åbner skærmen.

---

## ID'er der IKKE kan lukkes på et screenshot

Skrives her nu frem for at blive opdaget midt i runden.

| ID | Hvorfor | Lukkes i stedet på |
| --- | --- | --- |
| A7 | Orphan-tilstanden kræver en øvelse slettet fra biblioteket mens dens id stadig ligger i AI-valget. Ejeren har ingen sådan i sine data, og at fabrikere en betyder at redigere ejerens træningsdata | Token-måling: subLabel ≤ 14 sp og dæmpet farverolle, læst i kilden |
| A3 | Kan fotograferes, men "≥ 48 dp" afgøres ikke ved at se på billedet | `ui-measure fill` på ai-studio-trend-efter-lys.png, ≥ 132 px |
| A4, A5 | Kontrast aflæses ikke visuelt | `ui-measure contrast` mod tokens, bekræftet med probe på begge PNG'er |

---

## Tilstande der stadig mangler evidens efter runde 1

Ikke acceptkriterier, men huller der bør lukkes næste gang enheden er i brug.
Se handoffens afsnit 6.

- Loading, tom Trend Exercises, tomt søgeresultat i picker
- Privacy-dialog på first run
- Custom date range-arkets to fejltilstande
- Large text / skaleret font — chips på 38 dp med 14 sp label er mest udsat
- TalkBack på den removable chip, som i dag annoncerer "selected" mens et tryk sletter
