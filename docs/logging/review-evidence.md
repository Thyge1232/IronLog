# Review-evidens — Logging (Workout Session)

## REVIEW runde 1 — 2026-08-13 08:20-08:30. Samlet: PARTIAL

Build `ab6aec0` installeret på enheden med `installDebug` (ingen signaturkonflikt). Alle mål er
taget på den installerede build, ikke på tokens alene.

| ID | AC | Resultat | Evidens / måling |
| --- | --- | --- | --- |
| L1 | AC-L1a | **PASS** | `Finish Workout` synlig uden menu i `logging-list-top-efter-1.png` |
| L1 | AC-L1b | **PASS** | Klikbar flade `[44,1901][1036,2033]` = 361x48dp, centrum **y=715dp** af 873dp. Krav: under 580dp |
| L1 | AC-L1c | **PASS** | Ingen anden solid primary-flade i listetilstanden |
| L2 | AC-L2a | **PARTIAL** | Lyst tema, samme scroll-position før/efter: x=1040 3,00→17,74:1, x=1048 2,30→**15,74:1**, x=1056 1,82→6,92:1, x=1064 1,47→**3,12:1**. Værdien er læsbar; den yderste glyf-kolonne ligger stadig under 4,5:1 |
| L2 | AC-L2b | **PASS** | Fade bevaret som scroll-markør; slukket i begge yderpositioner (`canScroll*`=false) |
| L3 | AC-L3a | **PASS** | Mellemrum RPE → `Log set` = **8,0dp** målt i `dump-oevelse-udvidet-efter.xml` |
| L3 | AC-L3b | **PASS** | Vægt 102,5 / reps 76,4 / RPE 73,5 / log 56,0 dp, alle 48,0dp høje |
| L4 | AC-L4a | **PASS** | Hviledags-"—" måler **4,83:1** lys og **4,53:1** mørk, målt på skærmen |
| L4 | AC-L4b | **PASS** | Cellen er stadig 48dp, labelen på én linje |
| L5 | AC-L5a | **PASS** | De rigtige dagtyper er `LOWER 2 - HINGE` og `UPPER 2 - VOLUME`. Text-noden er 72dp = cellebredden, ellipsen er synlig |
| L6 | AC-L6a | **PASS — lukkes** | `dump-raekke-foer-tryk.xml` → `dump-raekke-efter-tryk.xml`: tryk på (200,520) midt i rækken gav `Collapse`. Reviewerens oprindelige observation var et slugt tryk. Ingen kodeændring |
| L7 | AC-L7a | **PASS funktionelt — AC formuleret forkert** | Sliverne er `enabled=false focusable=false`; de fem hele celler `enabled=true focusable=true`. Tryk på 9,8dp-sliveren ændrede ikke datoen. Compose beholder `clickable`-flaget på en disabled node, så AC'et skal måle `enabled`, ikke `clickable` |
| L8 | AC-L8a | **PASS** | Echo-striben viser `KG 11` og `Bench Press (Speed) · Set 1` lige over tasterne |
| L9 | AC-L9a | **CANNOT VERIFY** | Top-bar-menuen blev ikke fotograferet i denne runde |
| L10 | AC-L10a | **TRUKKET TILBAGE** | M3-adfærd, ikke appens. Se `implementation_log.md` (#L10) |
| L11 | AC-L11a | **PASS** | `long-clickable=true`: **0**, var 9 |

### Ny observation — hører til næste handoff-version

**Muskelstribens vandrette scroll slår igennem til dag-pageren når den rammer sin ende.** Målt ved
et uheld: seks swipes mod højre på chip-rækken scrollede først striben tilbage til start og
flyttede derefter skærmen fra 13. til 14. august. En løfter der fejer gennem sine muskelvolumener
kan dermed skifte den dag de logger i, uden at have rørt datostrimlen. Samme klasse som L7 — en
gestus med større konsekvens end den ser ud til.

### Utestet efter ændringen

L9 (menuen), samt de tilstande der stod i handoffens afsnit 8 og stadig gør: offline, large text,
TalkBack, rest-timer aktiv sammen med finish-baren, og en delvist logget session.

---


Ejet af `reviewer`. Builder må læse, aldrig skrive.

Hører til `docs/logging/handoffs/logging-handoff.md` v1. Orchestrator tjekker at hver
fil herunder findes FØR qa køres. Mangler en, hentes den først — en runde der lukker
med `CANNOT VERIFY` er ikke lukket.

Alt gemmes i `docs/logging/screenshots/` og `docs/logging/dumps/`.

## Før-tilstanden (allerede hentet)

| Fil | Tilstand |
| --- | --- |
| `screenshots/logging-list-top-foer.png` | Planlagt dag, kollapset, top. Lys. |
| `screenshots/logging-list-bund-foer.png` | Samme dag, bund. |
| `screenshots/logging-oevelse-udvidet-foer.png` | Sætbord, 3 uloggede sæt. Lys. |
| `screenshots/logging-numpad-vaegt-foer.png` | Numpad på vægt. Lys. |
| `screenshots/logging-numpad-rpe-foer.png` | Numpad på RPE. Lys. |
| `screenshots/logging-oevelse-menu-foer.png` | Øvelsens overflow. |
| `screenshots/logging-topbar-menu-foer.png` | Top-bar overflow. |
| `screenshots/logging-dag-gennemfoert-foer.png` | Gennemført dag. |
| `screenshots/logging-hviledag-tom-foer.png` | Tidligere dag uden session. Lys. |
| `screenshots/logging-idag-tom-moerk-foer.png` | I dag uden session. Mørk. |
| `screenshots/logging-list-top-moerk-foer.png` | Kollapset, top. Mørk. |
| `screenshots/logging-oevelse-udvidet-moerk-foer.png` | Sætbord. Mørk. |
| `screenshots/logging-numpad-vaegt-moerk-foer.png` | Numpad på vægt. Mørk. |
| `screenshots/logging-hviledag-tom-moerk-foer.png` | Hviledag. Mørk. |
| `dumps/dump-list-top.xml`, `dump-list-bund.xml`, `dump-oevelse-udvidet.xml`, `dump-numpad-vaegt.xml`, `dump-numpad-rpe.xml`, `dump-oevelse-menu.xml`, `dump-topbar-menu.xml`, `dump-dag-gennemfoert.xml`, `dump-hviledag-tom.xml`, `dump-idag.xml`, `dump-list-top-moerk.xml`, `dump-numpad-vaegt-moerk.xml` | Ét pr. tilstand ovenfor. |

## Kræves EFTER implementering

Fase-suffiks er `-efter-1` i første runde, `-efter-2` i anden, osv.

### L1 — Finish Workout

| Fil | Viser | Lukker |
| --- | --- | --- |
| `screenshots/logging-session-aktiv-efter-1.png` | Session med mindst ét logget sæt, ingen menu åben | AC-L1a, AC-L1c |
| `dumps/dump-session-aktiv-efter.xml` | `bounds` på afslutte-handlingen | AC-L1b |

Kan kun tages på ejerens enhed, af ejeren, ved at logge ét rigtigt sæt. Kør ikke
instrumenterede tests for at fremkalde den.

### L2 — Fade over chip-værdien

**Fire filer, ikke én.** Ét billede har allerede skjult symptomet én gang: fejlen
afhænger af scroll-position, og en enkelt position kan tilfældigvis stå med en hel chip
ved kanten.

| Fil | Viser | Lukker |
| --- | --- | --- |
| `screenshots/logging-chips-venstre-efter-1.png` | Chip-rækken scrollet helt til venstre. Lys. | AC-L2a, AC-L2b |
| `screenshots/logging-chips-hoejre-efter-1.png` | Chip-rækken scrollet helt til højre. Lys. | AC-L2a, AC-L2b |
| `screenshots/logging-chips-venstre-moerk-efter-1.png` | Samme, venstre. Mørk. | AC-L2a |
| `screenshots/logging-chips-hoejre-moerk-efter-1.png` | Samme, højre. Mørk. | AC-L2a |

Mål med en kolonneprofil hen over de yderste 80px, ikke med et enkelt punkt.

### L3 — Mellemrum i sætrækken

| Fil | Viser | Lukker |
| --- | --- | --- |
| `dumps/dump-oevelse-udvidet-efter.xml` | Bounds på vægt-, reps-, RPE- og `Log set`-targets | AC-L3a, AC-L3b |
| `screenshots/logging-oevelse-udvidet-efter-1.png` | Samme tilstand visuelt | AC-L3b |

### L4 — Hviledags-markøren

| Fil | Viser | Lukker |
| --- | --- | --- |
| `screenshots/logging-list-top-efter-1.png` | Datostrimmel med mindst én hviledag. Lys. | AC-L4a |
| `screenshots/logging-list-top-moerk-efter-1.png` | Samme. Mørk. | AC-L4a |
| `dumps/dump-list-top-efter.xml` | Cellehøjde og at labelen står på én linje | AC-L4b, AC-L7a, AC-L10a |

Begge temaer er obligatoriske. Fejl der kun findes i ét tema er set flere gange her, og
lige så ofte i det lyse som i det mørke.

### L5 — Afkortet dagtype

| Fil | Viser | Lukker |
| --- | --- | --- |
| `screenshots/logging-datostrimmel-lang-label-efter-1.png` | En dag hvis type er mindst 8 tegn | AC-L5a |

Findes ikke i ejerens nuværende program (UPPER og LOWER er begge 5). Skal fremkaldes,
eller ID'et står åbent med `CANNOT VERIFY` — ikke lukkes på en kodelæsning.

### L6 — Rækketrykket (verifikation, ikke en rettelse)

| Fil | Viser | Lukker |
| --- | --- | --- |
| `dumps/dump-raekke-foer-tryk.xml` | Kollapset øvelse, `Expand` i træet | AC-L6a |
| `dumps/dump-raekke-efter-tryk.xml` | Samme række efter ét tryk i rækkens midte | AC-L6a |

**Ret ikke noget her før de to dumps foreligger.** Kilden siger hele headeren folder ud
(`IronLogRows.kt:265-279` + `WorkoutSessionComponents.kt:363`); min ene observation på enheden
sagde det modsatte og er ikke reproduceret. Falder det ud til at kilden har ret, lukkes ID'et
uden en kodeændring.

### L11 — Fantom long-press

| Fil | Viser | Lukker |
| --- | --- | --- |
| `dumps/dump-oevelse-udvidet-efter.xml` | Antal `long-clickable=true` i sætbordet | AC-L11a |

Før-tallet er **9** (målt i `dumps/dump-oevelse-udvidet.xml`): vægt-, reps- og RPE-cellen i alle
tre sætrækker. `Log set` er ikke iblandt dem, og skal ikke blive det.

### L8, L9, L10

| Fil | Viser | Lukker |
| --- | --- | --- |
| `screenshots/logging-numpad-vaegt-efter-1.png` | Numpad åben, med den værdi der redigeres | AC-L8a |
| `screenshots/logging-topbar-menu-efter-1.png` | Top-bar overflow | AC-L9a |
| `dumps/dump-list-top-efter.xml` | Fem clickable nav-noder | AC-L10a |

## Stående krav til enhver runde

- **Ingen accept lukkes med en løsning der hæver en skriftstørrelse.** Ejerens regel.
  Datostrimlen er det målte eksempel: 123px indhold i en 132px celle, altså 3,3dp luft.
- Kontrast måles på tokens i `Theme.kt` OG bekræftes med en pixel-probe på et rigtigt
  screenshot. Koden kan have en død kopi; billedet kan ikke.
- Kontrollér at `dynamicColor` stadig er slået fra før nogen hex-baseret påstand
  accepteres. Er den slået til, er hver eneste kontrastpåstand i handoffen ugyldig.
- Screenshots skal md5-verificeres som forskellige før de kaldes forskellige tilstande.
- Telefonen skal afleveres i den tilstand den blev fundet i, bevist med et sidste
  screenshot sammenlignet mod det første.

## Endnu ikke dækkede tilstande

Ikke acceptkriterier for v1, men de skal hentes før skærmen kan kaldes færdig-auditeret.
Se handoffens afsnit 8.

- Offline sætlogning
- Large text
- TalkBack, med lyd — semantik-træet alene er ikke evidens
- Rest-timer-baren aktiv
- Delvist logget session — den hyppigste rigtige tilstand på skærmen, og den eneste
  ufotograferede
