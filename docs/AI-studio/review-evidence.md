# Review-evidens — AI Coach Studio

Reviewer ejer denne fil. Builder må læse den, aldrig skrive den.

Hører til `handoffs/ai-studio-handoff.md` version 1.

---

## Før-evidens (runde 1)

Leveret af ejeren, ikke hentet via ADB. Filerne er JPG fra telefonens eget
galleri og beholder deres oprindelige navne — de er ejerens filer, og en reviewer
der omdøber en anden parts committede evidens skaber præcis den forvirring
CLAUDE.md regel 18 handler om.

| Fil | Tilstand |
| --- | --- |
| Screenshot_2026-08-13-08-16-06-422_com.example.ironlog.jpg | Lyst tema, top (Period, Trend Exercises, Response Language) |
| Screenshot_2026-08-13-08-16-12-909_com.example.ironlog.jpg | Lyst tema, bund (Include Metrics, Prompt Preview & Export) |
| Screenshot_2026-08-13-08-16-20-496_com.example.ironlog.jpg | Lyst tema, exercise picker-ark |
| Screenshot_2026-08-13-08-16-29-900_com.example.ironlog.jpg | Mørkt tema, exercise picker-ark |
| Screenshot_2026-08-13-08-16-33-302_com.example.ironlog.jpg | Mørkt tema, bund |
| Screenshot_2026-08-13-08-16-37-948_com.example.ironlog.jpg | Mørkt tema, top |

Ingen UI-dump findes for denne skærm. Alle bounds-afhængige påstande i handoffen
er derfor målt i pixels eller læst som tokens, og det står ved hver enkelt.

---

## Efter-evidens — KRÆVES før QA kan køre

Tages som **PNG**, ikke JPG. JPEG er tabsgivende, og A4 og A5 lukkes på
pixel-probes hvor et par trins afvigelse er nok til at gøre resultatet
uafgørligt.

Placeres i `docs/AI-studio/screenshots/`.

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
| ai-studio-metrics-fravalgt-efter.png | "Strength Trend" fravalgt | A10 |

**Ét billede pr. anker.** A4 og A5 er kontrast-AC'er i to temaer og kræver hver
to filer. Ét billede har gentagne gange skjult netop det symptom kriteriet var
skrevet for at fange.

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
