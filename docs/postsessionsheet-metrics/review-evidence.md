# review-evidence — postsessionsheet-metrics

Evidensen bag `handoffs/postsessionsheet-metrics-handoff.md` (version 1), og listen over hvad en
senere REVIEW skal hente for at kunne lukke hvert ID.

## Runde 1 — før implementering

### Kilde

Ejeren leverede billederne 2026-08-13. **Ingen ADB-session i denne runde**: skærmen kan ikke
frembringes på kommando, den kræver at en rigtig træning afsluttes. Der findes derfor **intet
UI-dump** for denne skærm, og ingen påstand herunder hviler på `bounds`, `content-desc` eller
`selected` fra accessibility-træet.

Billederne er **JPG**. Fladefarver er pålidelige; glyf-pixels er det ikke, fordi JPEG ringer
omkring tekstkanter. Derfor er hver kontrastpåstand målt på tokens i `Theme.kt` og kun *bekræftet*
i pixels på en flade.

### Filer

| Fil | Tilstand | Tema, verificeret i pixel | md5 |
| --- | --- | --- | --- |
| `screenshots/postsessionsheet-metrics-ark-lys-foer.jpg` | Session Metrics, alle tre skalaer besvaret (4 / 2 / 9.5), bodyweight tom | Lys — flade målt `#FFFFFF` | 2b69dc7e… |
| `screenshots/postsessionsheet-metrics-ark-moerk-foer.jpg` | Samme tilstand | Mørk — flade målt `#1A1A1A` | 5d9e041e… |
| `screenshots/postsessionsheet-metrics-rapport-lys-top-foer.jpg` | Session Report, toppen | Lys — baggrund målt `#E9ECF1` | facdf85f… |
| `screenshots/postsessionsheet-metrics-rapport-lys-scrollet-foer.jpg` | Session Report, scrollet til Periodization | Lys | 7499be0a… |

Fire forskellige md5 — fire tilstande, ikke det samme billede fire gange.

Tema er afgjort på en pixelprobe i hvert billede, ikke på filnavnet.

### Tokens bekræftet på skærmen

Otte prober, alle inden for ét niveau pr. kanal af det token koden angiver. Det er beviset for at
de tokens jeg målte på, er dem der nåede skærmen:

| Flade | Token i koden | Målt i billedet |
| --- | --- | --- |
| Arkets flade, mørk | `#1A1A1A` | `#1A1A1A` |
| Arkets flade, lys | `#FFFFFF` | `#FFFFFF` |
| Valgt celle, mørk | `#1E3A5F` | `#1E3A5F` |
| Valgt celle, lys | `#DBEAFE` | `#DBEAFF` |
| Kritisk celle, mørk | `#342A18` (amber @0,12 over `#1A1A1A`) | `#352A18` |
| Kritisk celle, lys | `#FEF3E2` (amber @0,12 over `#FFFFFF`) | `#FEF3E1` |
| Primærknappens fyld, mørk | `#3B82F6` | `#3B82F6` |
| Rapportens baggrund | `#E9ECF0` | `#E9ECF1` |

### Geometri

`ui-measure rhythm`, boks x 70-1010, `--px-per-dp 2.75`, på `ark-lys-foer.jpg`:
segmenterede rækker 132px = 48,0dp hver; 12px = 4,4dp mellem RPE's to bånd; SAVE & FINISH 154px =
56,0dp; CANCEL 131px = 47,6dp; CANCELs underkant y=2203 af 2400.

Samme kommando på `rapport-lys-top.jpg`, to bokse: Duration-tallet y 661-701, Volume-tallet
y 614-663 — 38px = 13,8dp forskel ved underkanten. Flisernes labels y 541-566 mod y 543-566.

---

## Hvad en REVIEW skal hente

Filnavne er bindende. En REVIEW der henter færre, kan ikke lukke tabellen.

| ID | Kræver | Filnavn |
| --- | --- | --- |
| PSM-01 | Ark med en normal (ikke-kritisk) markering, begge temaer | `…-ark-lys-valgt-efter-runde1.png`, `…-ark-moerk-valgt-efter-runde1.png` |
| PSM-02 | Ark efter genklik på den valgte celle — kontrollen tom | `…-ark-lys-ryddet-efter-runde1.png` |
| PSM-03 | **TalkBack tændt.** Kan ikke lukkes på et screenshot | Noter fra manuel test + `dump-ark.xml` med `selected`/`Role` |
| PSM-04 | Samme to billeder som PSM-01 — kanten måles i dem | genbrug PSM-01's filer |
| PSM-05 | Kan ikke fremkaldes uden at efterlade ulogede sæt. Lukkes på tokens + kodelæsning | mærkes `[UMÅLT]` |
| PSM-06 | Samme. Kræver en session med nul fuldførte sæt | mærkes `[UMÅLT]` |
| PSM-07 | Rapportens top, lys | `…-rapport-lys-top-efter-runde1.png` |
| PSM-08 | Samme to billeder som PSM-01 | genbrug PSM-01's filer |
| PSM-09 | Rapportens top, lys | genbrug PSM-07's fil |
| PSM-10 | Ark i hviletilstand, bodyweight urørt | genbrug PSM-01's lyse fil |
| — | **Rapporten i mørkt tema**, som aldrig er set | `…-rapport-moerk-top-efter-runde1.png` |

Alle efter-billeder skal være **PNG**, ikke JPG, så glyf-kontrast kan måles direkte i stedet for
kun på tokens.

Tema skal verificeres med en pixelprobe i hver fil, ikke antages ud fra filnavnet.
