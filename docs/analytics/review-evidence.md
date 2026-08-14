# Review-evidens — Analytics

Reviewer ejer denne fil. Builder må læse den, aldrig skrive den.

Alle filer ligger i `docs/analytics/screenshots/`. Hentes i ÉN runde på enheden, ikke løbende.

---

## Krævet efter implementering af handoff v6

| Filnavn | Tilstand der skal være på skærmen | Lukker |
| --- | --- | --- |
| `analytics-ex-sparse-02-efter.png` | Exercise, 3 mdr, et løft med **1 session** (Back Squat), scrollet til Relative Strength | A2 |
| `analytics-ex-sparse-03-efter.png` | Samme løft, scrollet til tomt Form Gap + Volume | A8, A9 |
| `analytics-ex-1y-02-efter.png` | Exercise, **1 år**, 45° Leg Press, scrollet til Relative Strength | A3, A6 |
| `analytics-ex-rich-02-efter.png` | Exercise, 3 mdr, 45° Leg Press, scrollet til Relative Strength | A5, A6 |
| `analytics-ex-rich-03-efter.png` | Samme, scrollet til Form Gap med RPE-advarslen synlig | A4 |
| `analytics-ex-4w-02-efter.png` | Exercise, **4 uger**, Relative Strength synlig | A6 |
| `analytics-body-4w-01-top-efter.png` | Whole Body, 4 uger, toppen med RPE Adherence og Readiness | A4, A7 |

## Skal lukkes uden billede

| ID | Metode | Hvorfor ikke et screenshot |
| --- | --- | --- |
| A1 | `adb logcat -b crash -d`, tælling af FATAL efter den fulde sekvens i handoff §4 | Et crash er fravær af noget; et billede kan ikke vise det |
| A9 | Måling af korthøjde i UI-dumpet | Højde aflæses ikke pålideligt på et billede |
| A10 | UI-dump, `content-desc` pr. graf | Accessibility-træet er ikke synligt |

## Huller der SKAL lukkes i næste runde

Disse blev ikke fanget i runden 2026-08-14 og står som huller, ikke som noget der var i orden:

| Tilstand | Filnavn der mangler |
| --- | --- |
| Whole Body på 3 måneder | `analytics-body-3m-01-top-foer.png` |
| Whole Body på 1 år | `analytics-body-1y-01-top-foer.png` |
| Løft med **nul** sessioner i perioden | `analytics-ex-tom-01-foer.png` |
| Balance-heatmap i tom tilstand | `analytics-body-balance-tom-foer.png` |
| Begge faner i **mørkt tema** | `analytics-ex-moerk-foer.png`, `analytics-body-moerk-foer.png` |

Mørkt tema er den vigtigste: kontrasten dér er kun målt på tokens, og den blå ratio-linje ligger
på 3,37:1 — over WCAG's 3:1 for ikke-tekst, under domænets eget mål på 7:1 for kritiske tal.

---

## Evidens brugt i runde v6 (2026-08-14)

Gyldig, med det forbehold at `ex-1y-*`, `ex-4w-*` og `body-4w-*` er taget på en build der
crashede (#A1). Fejlen sad i en Vico-transaktion og påvirker ikke hvad der er tegnet.

| Fil | Tilstand |
| --- | --- |
| `analytics-ex-1y-01-top-foer.png` … `-06-foer.png` | Exercise, 1 år, 45° Leg Press, top → bund |
| `analytics-ex-4w-01-top-foer.png` … `-07-foer.png` | Exercise, 4 uger, Daisy Chain Triceps, top → bund |
| `analytics-ex-rich-01-top-foer.png` … `-06-foer.png` | Exercise, 3 mdr, 45° Leg Press (efter crash-rettelsen) |
| `analytics-ex-sparse-01-top-foer.png` … `-05-foer.png` | Exercise, 3 mdr, Back Squat, 1 session |
| `analytics-body-4w-01-top-foer.png` … `-07-foer.png` | Whole Body, 4 uger, top → bund |
| `analytics-picker-foer.png` | Øvelsesvælgeren åben |
| `analytics-restore-efter.png` | **Launcheren.** Gendannelsen mislykkedes — enheden blev koblet fra USB undervejs |

Tilhørende UI-dumps: `docs/analytics/dump-<tilstand>.xml`, ét pr. tilstand ovenfor.
