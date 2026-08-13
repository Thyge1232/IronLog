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

---

## Runde 1 — efter implementering (2026-08-13, 21:29-21:30)

Otte billeder fra ejeren, alle taget efter geninstallationen 21:24:50. Fire indbyrdes
forskellige tilstande × to temaer, alle md5-forskellige, alle 1080x2400.

**Formatet er stadig JPG**, ikke PNG som listen ovenfor krævede. Det viste sig ikke at koste
noget: målemetoden er ændret i stedet. I stedet for at tage den *mørkeste* pixel i en glyf —
som er JPEG's overshoot og derfor smigrer kontrasten — tages **modus blandt de pixels der
afviger fra fladen**, altså stregens indre. Hver eneste måling herunder landede inden for ét
niveau pr. kanal af det token koden angiver, hvilket er beviset for at metoden virker.

### Filer og tilstande

| Fil | Tilstand | Tema målt i pixel |
| --- | --- | --- |
| `…-ark-moerk-tomt-efter-runde1.jpg` | Ark, alle tre skalaer ubesvarede | Mørk, flade `#1A1A1A` |
| `…-ark-moerk-valgt-efter-runde1.jpg` | Ark, sleep 5 + stress 1 normal, RPE 10 kritisk | Mørk |
| `…-ark-lys-valgt-efter-runde1.jpg` | Ark, sleep 5 + stress 1 normal, RPE 10 kritisk | Lys, flade `#FFFFFF` |
| `…-ark-lys-kritisk-efter-runde1.jpg` | Ark, sleep 1 + stress 5 + RPE 10 alle kritiske | Lys |
| `…-rapport-lys-top-efter-runde1.jpg` | Rapport, toppen | Lys, baggrund `#E9ECF1` |
| `…-rapport-lys-scrollet-efter-runde1.jpg` | Rapport, scrollet | Lys |
| `…-rapport-moerk-top-efter-runde1.jpg` | Rapport, toppen | **Mørk, `#0F0F0F` — aldrig fotograferet før** |
| `…-rapport-moerk-scrollet-efter-runde1.jpg` | Rapport, scrollet | Mørk |

Ejeren valgte tilstandene bedre end listen bad om: ét ark med **normal** markering og ét med
**kritisk**, hvilket er præcis den sammenligning PSM-01 handlede om.

### Build-identitet — kontrolleret først

Første forsøg blev afbrudt fordi den kørende app **ikke var denne builds**. `lastUpdateTime`
flyttede sig fra 21:17:01 til 21:19:03 uden at nogen her installerede; noget andet skrev oven
i. Bevist ved at min APK's dex indeholder `All optional` (×2) og `RPE Match` og ikke
`RPE MATCH`, mens UI-dumpet fra den kørende app havde ingen af delene. Efter geninstallation
21:24:50 står linjen `All optional — a blank scale is saved as no reading.` i alle fire
ark-billeder. **Den linje er build-signaturen** — mangler den, er billedet ikke af denne build.

### Målte resultater

| ID | Før | Efter, målt i pixel | Dom |
| --- | --- | --- | --- |
| PSM-01 lys | 4,24:1 | **7,18:1** — glyf `#1E40AE` på `#DBEAFF` | PASS, over domænets 7:1 |
| PSM-01 mørk | 3,13:1 (under AA) | **8,15:1** — glyf `#BFDCFE` på `#1E3A5F` | PASS |
| PSM-04 lys | 2,53:1 | **7,54:1** — kerne `#4D5560` | PASS |
| PSM-04 mørk | 2,26:1 | **6,80:1** — kerne `#9EA2AB` | PASS |
| PSM-08 lys | 5,17:1 | **8,98:1** | PASS |
| PSM-08 mørk | 4,73:1 | **9,56:1** | PASS |
| PSM-07 øverste række | 17,1dp | **0dp** — begge tal starter y=614 | PASS |
| PSM-09 | "RPE MATCH" | **"RPE Match"** | PASS |
| PSM-10 | usynlig i hvile | **linjen står i hviletilstand** | PASS |
| PSM-06 | — | positiv gren renderer med indhold | DELVIS — tom gren ikke fremkaldelig |
| PSM-02 | — | **ikke fotograferet** | ÅBEN |
| PSM-03 | — | **kræver TalkBack** | ÅBEN |
| PSM-05 | — | sessionen havde nul ulogede sæt | ÅBEN, `[UMÅLT]` |

Uændret som tilsigtet: kritisk markering 6,46:1 lys og 8,41:1 mørk, uvalgte tal 10,26:1 og
6,79:1.

### PSM-07's pris, nu målt frem for afledt

Loggen anslog at den nederste fliserække ville gå fra 12,7dp til ~20dp. Målt på de nye
billeder: `±0.0` står y 1211-1252, `3` står y 1144-1184 — **24,4dp**, mod 12,0dp før. Altså
dobbelt så galt, ikke halvanden gang. Øverste række gik til gengæld til 0dp fra 17,1dp.

### Et fund der ikke overlevede sin egen måling

De lodrette skillelinjer i det mørke ark målte først **2,07:1** og så ud til at være et hul
PSM-04 ikke havde lukket. En pixelscanning tværs over kanten aflivede det: linjen er 4px bred
med en **2px kerne i fuld styrke** (`#9EA2AB`) flankeret af to antialiasing-pixels
(`#4A4E51`). Kerne og kant havde lige mange pixels i den smalle stribe jeg samplede, og modus
faldt på kanten. Metoden er robust mod JPEG-ringning, men ikke mod en 2px-streg samplet i en
15px-stribe. Skrevet ned fordi det var ét skridt fra at blive rapporteret som en defekt.

### Rapporten i mørkt tema — lukket

Første gang skærmen er set i mørkt tema. **Ingen tekst under 4,5:1.**

| Element | Målt |
| --- | --- |
| WORKOUT COMPLETE | 17,42:1 |
| Stort KPI-tal på kort | 13,75:1 |
| Tal på det grønne PR-kort | 15,12:1 |
| Kicker SESSION REPORT | 10,52:1 |
| Block PRs-label, grøn | 9,34:1 |
| Success-chip +14.9 KG | 8,27:1 |
| EXPORT CSV | 6,79:1 |
| Caption "all completed sets" | 5,93:1 |
| RPE Match-label | 5,90:1 |
| **DONE-label** | **4,82:1** — skærmens tyndeste margin |

DONE er en 14sp fed knaplabel og skal rydde 4,5:1. Den gør det med 0,32. Værd at kende, ikke
et fund.

### Hvad der stadig mangler

- **PSM-02** kræver ét billede: tryk et tal, tryk det samme igen, fotografér den tomme
  kontrol. Det tomme ark der findes (`…-ark-moerk-tomt-…`) er taget 21:29:53, altså **før**
  det udfyldte 21:30:04 — det er åbningstilstanden, ikke en ryddet tilstand, og beviser derfor
  ingenting om genklik.
- **PSM-03** kan ikke lukkes på et billede. TalkBack skal tændes.
- **PSM-05** og **PSM-06**'s tomme gren kan ikke fremkaldes uden at ødelægge en session.
