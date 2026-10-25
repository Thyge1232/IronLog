# IronLog — UX/UI-review: arbejdsregister

**Status:** Fase 1–3 i gang. Materialet er endnu ikke erklæret komplet.
**Sidst opdateret:** Batch 8 (dark — komplet) + `andet/`.

## 1. Materiale og afgrænsning

| Kilde | Antal | Status |
|---|---:|---|
| `lys/` | 63 | 63 registreret (S001–S063) |
| `mørk/` | 60 | 60 registreret (S064–S123) |
| `andet/` | 4 | 4 registreret (S124–S127) |
| **I alt** | **127** | **127 registreret** |

**Korrektion:** Den første optælling viste 62/59/4 = 125. Den faktiske mængde er 63/60/4 = 127. `workout-calendar-expanded-light.png` var ikke registreret i første gennemløb og er nu S063. Dark mode har 60 filer, ikke 59; `ai-coach-studio-import-empty-dark` og `workout-session-empty-dark` findes kun i dark, mens `nav-bottom-none`, `volume-cockpit-large-font`, `volume-cockpit-loading` og `program-builder-empty` kun findes i light.

**Vigtig begrænsning:** Flere filer er eksporterede *content-crops* frem for komplette skærmbilleder. Det gælder bl.a. topbar, bundnav, datostribe, muskelbar, rest-timer, stepper og tokens. Derfor kan placering i forhold til statuslinje, systemnavigation, tastatur og eventuelle faste bundbars ikke vurderes endnu. Der er ikke målt pixels, farvekoder eller kontrastværdier; alle størrelses- og farvebeskrivelser er visuelle skøn.

## 2. Referencenøgle

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S001 | `workout-session-active-light.png` | Aktiv træning — øvelse udvidet | Registrere sæt under træning | Øvelseskort, sættabel (SET/KG/REPS/RPE), sætstatus, Add Set / Remove Sets, kollapsede øvelser, Add exercise | S002–S004, S005, S008, S009 | Sæt 1 gennemført, sæt 2 aktiv. Meget stort tomt område under indholdet. |
| S002 | `workout-session-editing-light.png` | Aktiv træning — redigering | Vægtfelt i fokus | Fokusramme på kg-felt og statuscirkel, samme tabel | S001 | Viser aktiv/fokus-tilstand; tastatur ikke synligt i crop. |
| S003 | `workout-session-collapsed-light.png` | Aktiv træning — alle øvelser kollapset | Overblik over dagens øvelser | Kollapsede øvelseskort, progressionschip 1/2 og 0/3, Add exercise | S001, S012 | "1/2" har beige baggrund og prik; "0/3" er grå. Betydningen af prikken er uklar. |
| S004 | `workout-session-per-side-light.png` | Aktiv træning — per-side-øvelse | Registrere ensidig øvelse | "Per side 25 · 15", to sæt, RPE 8, Add Set / Remove Sets | S001 | Begge sæt er uafsluttede, men viste som felter; i S001 bliver gennemførte værdier ren tekst. |
| S005 | `set-status-light.png` | Komponentdokumentation — sætstatus | Vise Planned / Active / Done | Cirkel, blå firkant med afrundede hjørner, grøn scallop-badge med check | S001, S004 | Stærk tilstandsmodel: form + farve + ikon, ikke farve alene. |
| S006 | `stepper-rest-light.png` | Komponent — muskelstepper | Vise/justere muskelvolumen | "CHEST"-label, − / værdi / + i pill-container | S007 | Hvilettilstand. |
| S007 | `stepper-press-light.png` | Komponent — muskelstepper, trykket | Feedback ved tryk | Samme som S006, "+" med mørkere flade | S006 | Tydelig trykfeedback, men kun på +; − er ikke vist trykket. |
| S008 | `numpad-light.png` | Vægtinput — bottom sheet | Indtaste vægt | "WEIGHT 102.5", kontekst "Bench Press (Speed) - Set 2", −2.5/+2.5, 3×4 numerisk grid, NEXT, DONE | S001, S002 | Stor og grumvenlig tastaturflade. Hierarki mellem indtastet værdi og taster bør vurderes. NEXT/DONE kan være tvetydigt. |
| S009 | `k1-resttimer-light.png` | Hviletimer — flydende bar | Nedtælling mellem sæt | 1:42, waveform/progresslinje, −30, +30, Skip | S001, S019 | Særpræget waveform. −30 er ren tekst, +30 og Skip har flader — asymmetrisk affordance. |
| S010 | `k1-musclebar-light.png` | Muskelvolumen — "Today's muscles" | Vise dagens muskelmål | "this rotation", Open cockpit, fire muskelkolonner, segmenterede bars, 2/8, 4/4 ✓, 6/12, 10/… | S012, S024 | Fjerde muskel er afskåret ("Qua…"), hvilket antyder horisontal scroll uden tydelig affordance. Prik/mål-markør er ikke forklaret. |
| S011 | `k1-datestrip-light.png` | Ugedatostribe | Vælge dag / se status | Mon–Sun, datoer, valgt dag i cirkel, check / slash / streg / prik | S012 | Statusikoner uden legend. Prik under valgt fredag kan betyde "i dag", men er ikke entydig. |
| S012 | `workout-calendar-light.png` | Today / ugeoversigt | Dagens plan og gennemførelse | Datostribe, muskelbar, planlagt øvelseskort, Add exercise | S003, S010, S011 | Virker som "Today"-skærmens indhold. Ingen synlig start/finish-handling i croppet. |
| S013 | `nav-topbar-light.png` | Topbar | Skærmtitel og indstillinger | "Today", gear-ikon | S014 | Crop med meget tom plads; placering under statuslinje kan ikke vurderes. |
| S014 | `nav-bottom-light.png` | Bundnavigation — Today aktiv | Navigere mellem hovedområder | Today, Program, Exercises, Progress; aktiv pill + blå label | S013, S015 | Fire tabs, labels altid synlige. Standard M3-mønster, men ikonerne er konsistente og let genkendelige. |
| S015 | `nav-bottom-none-light.png` | Bundnavigation — ingen aktiv | Neutral tilstand | Samme fire tabs, alle i grå | S014 | Bruges sandsynligvis på underskærme. |
| S016 | `tokens-light.png` | Design tokens | Vise type scale, signalroller, ramps, flader | displayMedium … IronLogCellValue, Success/Warning/Danger/Neutral, volume/heat-ramps 0.0→1.3, surfaces & lines | S001–S024 | Vigtigt dokument. Viser et mere ambitiøst system end kerne-UI'et indtrykker. |
| S017 | `brand-picker-light.png` | Vælg brand/maskin | Sætte vægtstep for maskine | Bottom sheet, søgefelt, grupperet liste, stjerne + check, 3-prik-menu, Done | S018 | Valgt række er markant blå. Stjerne og check side om side kan betyde to ting. |
| S018 | `picker-light.png` | Tilføj øvelse | Filtrere og vælge øvelser | Søgning, muskelchip "Chest", udstyrschips (All/Barbell/…), rækker med checkbox, "Add 2 exercises" | S017, S001 | To filterrækker med samme chipstil; både "Chest" og "All" er valgt. Dynamisk CTA er god. |
| S019 | `settings-light.png` | Indstillinger | Tema, hvile, data | Sektionslabels, tema-segmentcontrol, switch, 2:00 · Change, Backup & Restore, AI Coach Studio, versionsfooter | S020, S021 | Tydelig sektionsstruktur. "AI Coach Studio" under DATA er IA-mæssigt tvivlsomt. |
| S020 | `backup-light.png` | Backup & Restore | Sikkerhedskopiere/gendanne data | To kort, ikoncirkler, primær "Back up now", outline "Restore from file", forklarende tekst | S019, S021 | God konsekvensformulering og god prioritering af primær/sekundær handling. |
| S021 | `restore-dialog-light.png` | Bekræftelse — gendan | Forhindre utilsigtet overskrivning | Rød advarselscirkel, titel, forklaring, Cancel/Restore | S020 | Eksplicit konsekvens og "kopi gemmes først". Stærk. |
| S022 | `undo-snackbar-light.png` | Snackbar — sæt slettet | Fortryde sletning | Mørk snackbar, "Set deleted", "Undo" | S001 | Undo er lys blå på mørk baggrund; mulig kontrastudfordring. |
| S023 | `sl-confirm-dialog-light.png` | Bekræftelse — slet træning | Destruktiv handling | Rød papirkurv, titel, "cannot be undone", Cancel/Delete | S021 | Samme dialogmønster som S021; god konsistens. |
| S024 | `sl-empty-light.png` | Tom tilstand — intet logget | Forklare manglende data | Kalender-ikon, "Nothing logged", konkret forklaring, "Log it now" | S012 | Specifik og hjælpsom copy. CTA er visuelt svag som eneste handling. |
| S025 | `program-list-empty-light.png` | Programliste — tom | Oprette første program | Header, dumbbell-ikon, "No programs created", lys "Create program", blå FAB "Create program" | S026, S027 | Samme CTA to gange med forskellig vægt; FAB er den stærkeste. |
| S026 | `program-list-populated-light.png` | Programliste — tre programmer | Vælge/aktivere/redigere program | Programkort, Active/Inactive-chips, metadata, dagschips, Continue/Edit/Activate, FAB | S025, S027 | Aktivt kort har stærk "Continue"; inaktive har "Activate". FAB overlapper nederste kort. |
| S027 | `program-builder-light.png` | Programbygger — udfyldt | Bygge program og se volumen | Dags-tabs, "Volume per rotation" (11 muskler, bars, 3/8 · −5), øvelseskort med drag handle, FAB "Add exercise" | S026, S028–S030 | Tæt og produktnær. "Add day" og FAB overlapper/afklippes ved kant. |
| S028 | `program-builder-empty-light.png` | Ny program — tom | Navngive og tilføje første dag | "NEW PROGRAM", navnefelt med blå underline, ACC-chip, dashed Add day, footer "Saved as inactive", Save program | S027, S029 | Navnefeltet ligner en fokuseret/fejlmarkeret tilstand pga. blå underline. |
| S029 | `program-builder-new-light.png` | Ny program — dag uden øvelser | Tilføje øvelser til dag | Navn "Upper / Lower", dags-tabs, tomt dagkort med forklaring og Add exercise, Save | S028, S030 | God progressiv disclosure i tomt dagkort; svag intern CTA. |
| S030 | `program-builder-edit-sheet-light.png` | Rediger øvelse i program | Justere progression, sæt, reps, vægt | Bottom sheet, kontekstlinje, Progression HIT, Sets/Reps/kg/RPE, −2.5/100/+2.5, Notes, Remove from day | S027, S033, S035 | Titel "Bench Press" og kontekst "Lower 1 — Squat" kan modsige hinanden; kontekst afkortes. |
| S031 | `exercise-library-light.png` | Øvelsesbibliotek | Søge/filtrere/administrere øvelser | Søgning, All muscles/Favorites/Barbell/Dumbbell-chips, muskelgrupper med antal, rækker og 3-prik, FAB | S018, S030, S032 | Grupperet kort med skillelinjer fungerer godt. FAB overlapper nederste kort; filterrække afklippes. |
| S032 | `create-exercise-light.png` | Ny øvelse | Oprette øvelse | Navn, Equipment (optional), Target muscles med instruktion, Save exercise | S033 | Klar formular. Primær/sekundær-muskelreglen forklares kun i tekst. |
| S033 | `edit-exercise-light.png` | Rediger øvelse | Ændre øvelse og vægtstep | Navn, Equipment, Brand & increment, Weight step-chips, Chest + Primary-badge, Save, Delete exercise | S017, S032, S034 | "Hammer Strength" + 5 kg kan modsige brandets 2.5 kg-step i S017. |
| S034 | `sl-chips-light.png` | Komponent — chips | Vise valgt/ikke-valgt | "✓ Chest" (blå) og "Barbell" (outline) | S018, S032 | Ren og tydelig selektionsmodel; valgt = flade + check + fed. |
| S035 | `sl-sheet-light.png` | Erstat øvelse | Vælge erstatning i program | Header med swap-ikon, søgning, Chest/Barbell-chips, resultatliste, Cancel/Replace | S030, S031 | Listen kan vælge den øvelse, der allerede er valgt; Barbell-chip har anden behandling end Chest. |
| S036 | `sl-skeleton-light.png` | Skeleton/loading | Vise indlæsning | Fem lyse tekstbarer | S025, S026 | Skeleton matcher ikke de faktiske kort; risiko for layout-hop. |
| S037 | `progress-screen-light.png` | Progress — udfyldt | Se styrkeudvikling og nøgletal | Periodefilter 4W/12W/6M/1Y, Key lifts med sparklines, New records med PR-badges, Sessions/Hard sets/Bodyweight, coach-CTA | S038, S040, S041 | Stærk brug af grøn signal og datatæthed. Sparklines har ingen akser/baseline. |
| S038 | `progress-screen-empty-light.png` | Progress — tom | Håndtere manglende data | To tomme kort, to statkort med "—", aktiv coach-CTA | S037 | Fire tomme moduler og en irrelevant CTA; mangler en handlingsanvisning. |
| S039 | `progress-bodyweight-sheet-light.png` | Log bodyweight | Registrere kropsvægt | Dato-vælger, stor værdi 82.4 kg, ±1.0/±0.1, Cancel/Save | S037 | Værdien er skærmens anker — godt model for andre inputflows. |
| S040 | `progress-keylift-picker-light.png` | Vælg key lifts | Vælge nøgleløft | Stjerne-header, "2 selected", søgning, valgte rækker, Done | S037, S031 | Stjerne bruges også til Favorites i S031; samme symbol, forskellig betydning. |
| S041 | `post-session-report-light.png` | Workout complete | Opsummere træningen | Scallop-badge, fire metrikkort, info-linje, e1RM-sammenligning, Periodization, backup/CSV, Done | S037, S047 | Meget indholdsrig og produktnær. "RPE vs plan" blander to metrics; Export CSV ser deaktiveret ud. |
| S042 | `post-session-survey-empty-light.png` | Session metrics — tom | Indsamle recovery/exertion | Tre 1–5/6–10-skalaer, endpoint-labels, bodyweight-felt, Save | S043, S044 | Tydelige skalaer og store trykområder. Save er aktiv uden valg. |
| S043 | `post-session-survey-incomplete-light.png` | Session metrics — ufuldstændige sæt | Advisere før afslutning | Beige warning-chip "3 incomplete sets", samme skalaer | S042, S044 | Semantisk warning; ingen vej til at se/fixe de 3 sæt. |
| S044 | `post-session-survey-selected-light.png` | Session metrics — valgt | Vise valgte svar | Sleep 5 (blå + check), Effort 10 (beige, ingen check) | S042, S043 | Inkonsistent selected state i samme kontrol. |
| S045 | `copy-history-light.png` | Copy workout | Kopiere tidligere session | Sheet, destination "Sat, Oct 24", LAST WEEK/OLDER, session-rækker med chevrons | S046 | Tydelig destinationskontekst. |
| S046 | `copy-history-expanded-light.png` | Copy workout — udvidet | Vise udvidet session | Visuelt identisk med S045 | S045 | **Filerne er byte-identiske (SHA256); udvidet tilstand kan ikke vurderes.** |
| S047 | `backup-age-line-light.png` | Backup-statuslinje | Vise backup-urgens | RECENT/DUE/OVERDUE/CRITICAL/NEVER, "Last backup X days ago", BACK UP | S020, S041 | God eskalering via tekst + farve; ikke farve alene. |
| S048 | `configure-volume-footer-light.png` | Weekly set targets | Justere sætmål pr. muskel | Muskelrækker med eye-ikon, baseline → target, steppers, forklaring, Undo/Save all | S027, S037 | Eye-ikonets funktion og on/off-state er uklar. Meget teksttung footer. |
| S049 | `volume-cockpit-light.png` | Volume cockpit — udfyldt | Følge volumen pr. muskel og blok | Cycle & block, 10-dages bar chart, uge-vælger, Block Status, Total Targets, Volume ledger, Zero volume, Rest days | S027, S050–S054 | Stærkeste udtryk for produktets instrumentidentitet. Jorkestratoren og tal-logik kræver forklaring. |
| S050 | `volume-cockpit-empty-light.png` | Volume cockpit — tom | Håndtere ingen synlige muskler | 7-dages rotation, Block ×1.10, "No volume targets until muscles are added", "No muscles visible — Unhide muscles", Rest days Auto | S048, S049 | Modstridende forklaring (tilføj vs. unhide) og ingen direkte handling. |
| S051 | `volume-cockpit-fit-light.png` | Volume cockpit — over/under target | Vise fit-tilstand | Back 21/16 "+5 above target", Chest 12/16, Total Targets 49/126 | S049 | Over-target vises som fuld bar + grå tekst; ikke visuelt distinkt fra "fuldført". |
| S052 | `volume-cockpit-light-large-font.png` | Volume cockpit — stor tekst | Teste tekstskalering | Samme som S049 med større typografi; uge-pillen wrapper til to linjer | S049 | Holder generelt; kræver fuld skærmtest for chart, steppere og zero-volume-række. |
| S053 | `volume-cockpit-fit-light-large-font.png` | Volume cockpit — fit + stor tekst | Teste tekstskalering i fit | Back 21/16, Chest 12/16, store tal | S051, S052 | Positivt: tal og cards reflower uden overlap i det synlige område. |
| S054 | `volume-cockpit-loading-light.png` | Volume cockpit — loading | Vise indlæsning | Header + lille blå spinner på tom flade | S049, S062 | Loading er en ensom spinner; bryder med skeletontilgangen andre steder. |
| S055 | `ai-coach-studio-picker-light.png` | Exercise filter | Vælge øvelser til AI-prompt | Filter-ikon, "2 selected · 6 available", søgning, bulk-links, 6 rækker, Done · 2 | S056, S057 | Tydelig multi-select. "BB/DB" forkortelser og bulk-links kræver vane. |
| S056 | `ai-coach-studio-export-light.png` | AI Coach Studio — Prompt Export | Bygge prompt til ekstern AI | Tabs, Period-chips, Trend exercises, Response language, Data granularity (afskåret), sticky footer, Copy prompt, CSV/Gemini/ChatGPT | S055, S057 | Funktionel og specifik. "3 400 tokens" og "85 %" afviger fra andre talformater. |
| S057 | `ai-coach-studio-import-diff-light.png` | AI Coach Studio — Import AI Coaching | Gennemgå AI-forslag før apply | Paste/textarea, Analyze, Recommended Adjustments med 3 valgte forslag, diffs, Apply Selected (3) | S056 | Stærk review-før-apply-model. "Reps: 3 → 3" er en no-op; "@9.0" dobbeltmarkerer RPE. |
| S058 | `redesign-periodization-sheet-light.png` | Periodization | Skifte blok/uge | Tabs Accum./Intens./Peak/Deload, Now/Next-kort, forklaring, Advance to week 3, Change block | S027, S059 | Tydelig konsekvensforklaring. "Advance to week 3" er primær og uden bekræftelse. |
| S059 | `redesign-progression-sheet-light.png` | Progression | Vælge progressionsmodel | Block default (valgt), This week-summary, Fixed scheme med 5 modeller, "Changes save as you pick" | S030, S058 | God mental model: følger blok vs. fast scheme. Mange ens radio-rækker. |
| S060 | `workout-calendar-empty-future-light.png` | Kalender — fremtidig restdag | Forklare planlagt hvile | Datostribe med outline + fyldt dag, moon-ikon, "Nothing planned", Add a workout, Copy/Import/Jump | S011, S061 | To dagsmarkeringer (outline og fyld) uden legend; primær CTA er svag. |
| S061 | `workout-calendar-empty-past-light.png` | Kalender — fortid uden log | Forklare manglende log | Datostribe, calendar-x, "Nothing logged", "Legs A was planned…", Log it now, Copy/Import/Jump | S024, S060 | Samme dagsambiguity og svage primærhandling som S060. |
| S062 | `workout-calendar-loading-light.png` | Kalender — loading | Vise indlæsning | Datostribe, én stor tom card-skeleton + lille cirkel | S060, S054 | Skeleton matcher ikke muskelbar/øvelseskort og er meget større end indholdet. |
| S063 | `workout-calendar-expanded-light.png` | Dagens træning — udvidet øvelse | Registrere sæt i en enkelt øvelse | Bench Press-kort, sættabel, ét sæt, Add Set/Remove Sets, Add exercise | S001, S012 | Bekræfter sessionens grundkomposition: stort tomt område under indholdet, ingen synlig top-/bundbar. |

### Dark mode — session, navigation, tokens

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S064 | `workout-session-active-dark.png` | Aktiv træning — udvidet | Registrere sæt | Squat-kort, completed/active sæt, Add Set/Remove Sets, kollapsede kort | S001 | Completed-værdier er dæmpede; hierarkiet er bedre end i light. Add/Remove er stadig lige tunge. |
| S065 | `workout-session-collapsed-dark.png` | Aktiv træning — kollapset | Overblik | Squat 1/2 med amber-chip, Bench 0/3, Chest 0/3, Add exercise | S003 | 1/2-chip er mørk amber med gul prik; mere semantisk end i light. |
| S066 | `workout-session-editing-dark.png` | Aktiv træning — redigering | Fokus på kg-felt | Blå fokusramme på 140 og statuscirkel; mørke inputfelter | S002 | Fokus er tydelig. "Chest Pr…" afkortes fortsat. |
| S067 | `workout-session-empty-dark.png` | Tom træning | Starte en tom session | Dumbbell-ikon, "Workout is empty", dato, Add Exercise/Copy from History/Import Template/Jump to Today | S060 | Fire stablede knapper med ikoner; én klar primær. Titel Case afviger fra resten af appen. |
| S068 | `workout-session-per-side-dark.png` | Per-side-øvelse | Registrere ensidig øvelse | Target 100×5 @8, Per side 25 · 15, to sæt, RPE 8 | S004 | Samme mønster som light; felterne er mørke med lys tekst. |
| S069 | `set-status-dark.png` | Sætstatus-komponent | Planned/Active/Done | Grå cirkel, blå firkant, mørkegrøn scallop med grøn check | S005 | Fungerer godt; done-badgen er mere dæmpet end i light. |
| S070 | `stepper-rest-dark.png` | Muskelstepper — hvile | Justere værdi | CHEST, − 8 +, mørk container | S006 | Tydelig; ingen synlig forskel på − og + affordance ud over placering. |
| S071 | `stepper-press-dark.png` | Muskelstepper — trykket | Trykfeedback | + med lysere grå flade | S007 | Tydelig trykfeedback. |
| S072 | `numpad-dark.png` | Vægtinput | Indtaste vægt | WEIGHT 102.5, kontekst, ±2.5, grid, NEXT, DONE | S008 | DONE er bright blue med sort tekst; meget stærk primær. Samme NEXT/DONE-uklarhed. |
| S073 | `k1-resttimer-dark.png` | Hviletimer | Nedtælling | 1:42, waveform/linje, −30, +30, Skip | S009 | 1:42 og Skip er stærke focale punkter. −30 er stadig ren tekst; asymmetri. |
| S074 | `k1-musclebar-dark.png` | Muskelvolumen | Dagens muskelmål | Chest 2/8, Triceps 4/4 ✓, Back 6/12, Qua… | S010 | Bars har lav figur-grund-kontrast i dark; track og fill er næsten samme grå. |
| S075 | `k1-datestrip-dark.png` | Datostribe | Vælge dag | Valgt 23 med grå fill + prik, check/slash/streg | S011 | Samme valgt/i dag-ambiguity; grå fill er mindre tydelig end i light. |
| S076 | `nav-topbar-dark.png` | Topbar | Titel + settings | Today, gear | S013 | Hvid titel, grå gear; god kontrast. |
| S077 | `nav-bottom-dark.png` | Bundnavigation | Navigere | Today aktiv med mørkeblå pill; øvrige grå | S014 | Aktiv state er tydelig via blå ikon/label + mørkeblå baggrund. |
| S078 | `tokens-dark.png` | Design tokens — dark | Vise type, signaler, ramps, flader | Type scale, Success/Warning/Danger/Neutral, volume/heat-ramps, surfaces | S016 | Seriøst dark-token-sæt: signaler og ramps er re-mappet, ikke inverteret. TextBlue er lys blå. |

### Dark mode — kalender, programmer, øvelser

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S079 | `workout-calendar-dark.png` | Today/kalender | Dagens plan | Datostribe 24–30, muskelbar (Chest/Triceps), Bench Press 0/1, Add exercise | S012 | Kun to muskelkolonner ses; bars er lave i kontrast. Meget tomt område. |
| S080 | `workout-calendar-empty-future-dark.png` | Kalender — fremtidig hvile | Forklare hvile | Thu 27 outline, Sat 29 grå fill, moon, "Nothing planned", Add a workout, tre links | S060 | Primær CTA er mørkegrå og ligner en deaktiveret knap; links er grå. |
| S081 | `workout-calendar-empty-past-dark.png` | Kalender — fortid uden log | Forklare manglende log | Tue 25 grå fill + slash, Thu 27 outline, calendar-x, "Nothing logged", Log it now, links | S061 | Samme svage CTA og dagsambiguity. |
| S082 | `workout-calendar-expanded-dark.png` | Dagens træning — udvidet | Registrere sæt | Bench Press, Block default, sæt 1, Add Set/Remove Sets, Add exercise | S063 | Samme store tomme flade; metadata om udstyr mangler i kortet. |
| S083 | `workout-calendar-loading-dark.png` | Kalender — loading | Indlæsning | Datostribe, én stor mørk card-skeleton + lille cirkel | S062 | Skeleton matcher ikke indholdet og er næsten usynlig mod baggrunden. |
| S084 | `program-list-empty-dark.png` | Programliste — tom | Oprette program | Program-header, dumbbell, "No programs created", lys center-CTA, blå FAB | S025 | Dobbelt CTA består; FAB er den eneste stærke handling. |
| S085 | `program-list-populated-dark.png` | Programliste — udfyldt | Vælge/aktivere program | Aktivt kort med Continue/Edit, day-chips, Inactive-kort, FAB | S026 | Programmets titel er dæmpet grå og mindre fremtrædende end day-chips og knapper. FAB overlapper tredje kort. |
| S086 | `program-builder-dark.png` | Programbygger | Bygge program | Dag-tabs, volumenkort (11 rækker), øvelseskort, FAB | S027 | Volumenkortet er et stort gråt tekstfelt; bars og tal har lav kontrast. Add day afklippes. |
| S087 | `program-builder-new-dark.png` | Ny program | Navngive/tilføje dag | Navnefelt med blå underline, dags-tabs, tomt dagkort, Save | S028 | Navnefeltets blå underline er meget dominerende; samme som light. |
| S088 | `program-builder-edit-sheet-dark.png` | Rediger øvelse i program | Justere progression | Titel, kontekst, Progression HIT, metric-boxe, 100-felt, Notes, Remove from day | S030 | Kontekstlinjen "Lower 1 — Squat" vs. "Bench Press" består. Remove er salmon/rød. |
| S089 | `exercise-library-dark.png` | Øvelsesbibliotek | Søge/filtrere | Søgning, filterchips, muskelgrupper med count-badges, rækker, FAB | S031 | FAB overlapper Plank; filterrække afklippes. Count-badges er mørkeblå. |
| S090 | `create-exercise-dark.png` | Ny øvelse | Oprette øvelse | Navn (outline), Equipment-chips, Target muscles, Save | S032 | Navnefeltet er outlined i dark, men filled+underline i light. Samme formular, to inputstile. |
| S091 | `edit-exercise-dark.png` | Rediger øvelse | Ændre øvelse | Navn (floating label, outline), Machine-valgt, Brand, Weight step 5 kg, Chest + Primary, Save/Delete | S033 | Selected chips er grå, Primary-badge er blå, Save er blå med sort tekst. Weight step-konflikt består. |
| S092 | `brand-picker-dark.png` | Vælg brand | Sætte weight step | Sheet, søgning, Standard/custom, Hammer Strength valgt (mørkeblå), Done | S017 | Valgt række er tydelig. Stjerne + check + 3-prik består som tre symboler i samme række. |
| S093 | `picker-dark.png` | Tilføj øvelse | Filtrere/vælge | Chest + All valgt, udstyrschips, checkbox-rækker, Add 2 exercises | S018 | To filterrækker med samme selected-stil består; checkboxe er bright blue, chips grå. |

### Dark mode — settings, progress, rapporter og komponenter

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S094 | `settings-dark.png` | Indstillinger | Tema, hvile, data | Sektionslabels, tema-segmentcontrol, switches, Backup/AI Coach, footer | S019 | Sektionslabels er grå i dark, men blå i light. On-switch er bright blue med sort check. |
| S095 | `backup-dark.png` | Backup & Restore | Backup/gendan | To kort, Back up now (blå/sort), Restore outline, forklaring | S020 | Tydelig primær/sekundær. Samme gode konsekvenscopy. |
| S096 | `backup-age-line-dark.png` | Backup-statuslinje | Urgens | RECENT/DUE/OVERDUE/CRITICAL/NEVER; 14 dage grå, 30 dage amber, 90 dage/never salmon | S047 | Bedre semantisk eskalering end light; BACK UP er lys blå. |
| S097 | `restore-dialog-dark.png` | Gendan-bekræftelse | Forhindre tab | Rød cirkel, hvid warning, Cancel grå, Restore salmon | S021 | Meget tydelig destruktiv handling; Salmon giver høj kontrast. |
| S098 | `undo-snackbar-dark.png` | Snackbar — sletning | Fortryde | Lys/invers snackbar, "Set deleted", blå "Undo" | S022 | Snackbar inverteres til lys flade i dark; læsbar og konventionel. |
| S099 | `sl-confirm-dialog-dark.png` | Slet træning | Destruktiv bekræftelse | Rød papirkurv, Cancel/Delete salmon | S023 | Samme mønster som S097; god konsistens. |
| S100 | `sl-empty-dark.png` | Tom tilstand — intet logget | Forklare manglende data | Calendar-x, "Nothing logged", "Log it now" mørkegrå | S024 | Primær CTA er meget svag i dark. Ingen sekundære links her. |
| S101 | `sl-chips-dark.png` | Chip-komponent | Valgt/ikke-valgt | "✓ Chest" grå fill, "Barbell" outline | S034 | Ren komponent, men grå selected-state afviger fra blå selected rows. |
| S102 | `sl-sheet-dark.png` | Erstat øvelse | Vælge erstatning | Header, søgning, Chest valgt (mørkeblå), Barbell grå fill, resultatliste, Cancel/Replace | S035 | Barbell-chip har stadig anden behandling end Chest; no-op Replace består. |
| S103 | `sl-skeleton-dark.png` | Skeleton | Indlæsning | Fem mørkegrå tekstbarer | S036 | Næsten usynlig mod baggrunden; matcher ikke indhold. |
| S104 | `progress-screen-dark.png` | Progress | Se udvikling | Periodechips, Key lifts med sparklines, PR-badges (grøn/sort), statkort, coach-CTA | S037 | Stærk. PR-badges skifter til grøn med sort tekst. CTA er dæmpet grå. |
| S105 | `progress-screen-empty-dark.png` | Progress — tom | Tom data | Tomme kort, to statkort med "—", aktiv coach-CTA | S038 | Samme strukturproblem som light; CTA er irrelevant uden data. |
| S106 | `progress-bodyweight-sheet-dark.png` | Log bodyweight | Registrere vægt | Dato-vælger, 82.4 kg, ±1.0/±0.1, Cancel/Save | S039 | Værdien er stadig skærmens anker; Save er blå/sort. |
| S107 | `progress-keylift-picker-dark.png` | Vælg key lifts | Vælge nøgleløft | Stjerne-header, 2 selected, valgte rækker mørkeblå, Done | S040 | Tydelig multi-select; stjerne-konflikt med Favorites består. |
| S108 | `post-session-report-dark.png` | Workout complete | Opsummere | Scallop, metrikkort, e1RM, Periodization, backup/CSV, Done | S041 | "No backup taken" er hvid i dark, men rød i light; semantikken svækkes. Export CSV er grå. |

### Dark mode — sidste skærme

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S109 | `post-session-survey-empty-dark.png` | Session metrics — tom | Recovery/exertion | Tre skalaer, bodyweight-felt med blå fokusramme, Save | S042 | Bodyweight-feltet ser fokuseret ud som standard; samme mønster som light. |
| S110 | `post-session-survey-incomplete-dark.png` | Session metrics — warning | Advisere | Amber warning-chip "3 incomplete sets" | S043 | Warning er tydelig og semantisk; ingen vej til at se sættene. |
| S111 | `post-session-survey-selected-dark.png` | Session metrics — valgt | Vise svar | Sleep 5 mørkeblå + check; Effort 10 mørk amber uden check | S044 | Samme inkonsistente selected state som light, nu med stærkere farveforskel. |
| S112 | `copy-history-dark.png` | Copy workout | Kopiere session | Sheet, LAST WEEK/OLDER, session-rækker | S045 | Samme indhold som light. |
| S113 | `copy-history-expanded-dark.png` | Copy workout — udvidet | Vise udvidet | Visuelt identisk med S112 | S112 | **Byte-identisk med S112 (SHA256); udvidet tilstand kan ikke vurderes.** |
| S114 | `configure-volume-footer-dark.png` | Weekly set targets | Justere sætmål | Eye-ikoner, baseline → target, steppers, footer, Undo/Save all | S048 | Eye-ikoner er meget blå og handlingslignende; on/off stadig uklart. |
| S115 | `volume-cockpit-dark.png` | Volume cockpit | Volumen pr. muskel | Cycle & block, Total Targets 28/126, ledger, zero volume, rest days | S049 | Cockpit-ledgerens bars er klare i dark; zero-volume-forkortelserne består. |
| S116 | `volume-cockpit-fit-dark.png` | Volume cockpit — fit | Over/under target | Back 21/16, Chest 12/16, Total 49/126 | S051 | Over-target vises stadig kun som tekst; bar er fuld. |
| S117 | `volume-cockpit-fit-dark-large-font.png` | Cockpit — fit + stor tekst | Tekstskalering | Back 21/16, store tal, uge-pillen wrapper | S053 | Holder i det synlige område; positivt. |
| S118 | `ai-coach-studio-picker-dark.png` | Exercise filter | Vælge øvelser | 2 selected, søgning, valgte rækker mørkeblå, Done · 2 | S055 | Tydelig multi-select; BB/DB-forkortelser består. |
| S119 | `ai-coach-studio-export-dark.png` | AI Studio — eksport | Bygge prompt | Tabs, Period, Trend exercises, Response language, Data granularity, sticky footer | S056 | Footer skærer "Insight" igen; "3 400 tokens" består. Copy prompt er blå/sort. |
| S120 | `ai-coach-studio-import-diff-dark.png` | AI Studio — import/diff | Review før apply | Paste/Analyze, tre forslag med blå outlines, Apply Selected (3) | S057 | Stærk review-model. "Reps: 3 → 3" og "@9.0" består. |
| S121 | `ai-coach-studio-import-empty-dark.png` | AI Studio — tom import | Før tekst indsættes | Tom textarea, Paste-knap; Analyze skjult | S057 | God progressiv disclosure: Analyze vises først, når der er tekst. Findes kun i dark. |
| S122 | `redesign-periodization-sheet-dark.png` | Periodization | Skifte blok/uge | Tabs, Now/Next, forklaring, Advance/Change block | S058 | Tydelig; "Advance to week 3" er stadig uden bekræftelse. |
| S123 | `redesign-progression-sheet-dark.png` | Progression | Vælge model | Block default valgt (mørkeblå + blå radio), This week, Fixed scheme | S059 | Særdeles klar selektionsmodel; bedste eksempel på selected state i dark. |

### `andet/` — post-session-varianter

| ID | Fil | Identificeret skærm | Formål | Vigtigste komponenter | Relation | Bemærkninger |
|---|---|---|---|---|---|---|
| S124 | `post-session-report-backed-up.png` | Rapport — backup taget | Vise rapport uden backup-påmindelse | Samme metrikkort, e1RM, Periodization, Export CSV, Done | S041 | Backup-rækken er væk, når backup er taget. "Block best, not all-time." er også væk i denne variant. |
| S125 | `post-session-report-block-is-alltime.png` | Rapport — block = all-time | Undgå selv-sammenligning | "New block PR +27.1 KG", "Block best is also the all-time best.", JM Press +1.7 | S041 | God håndtering: all-time-linjen erstattes af en forklarende sætning. |
| S126 | `post-session-report-first-session.png` | Rapport — første session | Forklare manglende baseline | RPE "—" / "no RPE logged", info "this session sets the baseline", Periodization, backup/CSV/Done | S041 | e1RM-kortet er helt væk; god tomhedshåndtering. |
| S127 | `post-session-report-no-sets.png` | Rapport — ingen sæt | Håndtere 0 sæt | Duration 11 min, Volume 0 kg, RPE —, Sets 0, info "No sets completed", Periodization | S041 | Grøn "Workout complete"-badge står stadig ved 0 sæt; kan virke ufortjent. |

## 3. Foreløbige fund

Markering: **O** = dokumenteret observation, **V** = faglig vurdering, **H** = hypotese der kræver test/dokumentation.

### ID-01 — Identitetssystemet findes i tokens, men er svagt udtrykt i kerne-UI
- **O:** S016 definerer signalroller (Success/Warning/Danger/Neutral), volumen/heat-ramps og en specialiseret `IronLogCellValue`-typografi. S001–S004, S012 og S019 bruger overvejende marineblå tekst, royal blå accent og lyse blågrå flader; ramps og signalfarver optræder næsten kun som grøn "done" og rød destruktiv.
- **V:** Appen har et potentielt særpræg — et "instrumentpanel"/logbogssystem — men det ses primært i dokumentationen, ikke i den daglige træningsflade. Derfor kan appen på førstesyn virke som en generisk blå Material-app, selv om der findes et mere bevidst system.
- **H:** De rige ramps kan være reserveret til volumen-cockpit og statistik. Det skal bekræftes i de resterende screenshots, før omfanget fastlægges.
- **Opdatering (batch 4):** Progress (S037) og post-session-rapporten (S041) bruger signal- og ramp-sproget mere bevidst: grøn PR, beige warning, rød backup, datatætte metrikkort og backup-urgens (S047). Det er altså primært træningssessionen og de generiske liste-/formularskærme, der er monokrome — ikke hele appen.
- **Sikkerhed:** Høj på observationen; middel på vurderingen.
- **Relaterede screenshots:** S001–S004, S010, S012, S016, S019, S037, S041, S043, S047.

### ID-02 — Tre reelle signaturgreb bør bevares og systematiseres
- **O:** (1) Den grønne scallop-badge til "Done" (S001, S005) er en genkendelig "stempel"-form. (2) Rest-timeren (S009) har en karakteristisk waveform og meget store tal. (3) Muskelbaren (S010) og datostriben (S011) er små, tætte instrumentkomponenter med egne statusmarkører.
- **V:** Dette er de stærkeste ikke-generiske elementer. De bør ikke erstattes af standardikoner; de bør derimod have klare regler og genbruges bevidst (fx PR-marker, gennemført træning, hvilestatus).
- **Sikkerhed:** Høj.
- **Relaterede screenshots:** S001, S005, S009, S010, S011.

### GEN-01 — Næsten alt indrammes med store radier og bløde flader
- **O:** Øvelseskort, indstillingskort, backup-kort, bottom sheets, søgefelter, chips, knapper, dialoger og switchflader er alle store afrundede former. Flere steder er containere indlejret: sektionskort → segmentcontrol-pills; picker-sheet → grupperet kort → valgt række-pill; brand-sheet → kort → valgt række.
- **V:** Når formen er den samme overalt, mister den funktionel betydning. Det giver et blødt SaaS/dashboard-udtryk og svækker forskellen mellem "dette er en gruppe", "dette er en handling" og "dette er et input". Radierne er ikke i sig selv et problem; problemet er, at de ikke varierer med funktion.
- **H:** En mere differentieret radius-/fladeskala (fx tættere cards, tydeligere skel mellem gruppe og handling) vil øge præcisionen uden at ændre funktionalitet. Skal valideres visuelt mod dark mode og de resterende skærme.
- **Sikkerhed:** Høj på observationen; middel på løsningsretningen.
- **Relaterede screenshots:** S001–S004, S006–S008, S017–S021, S023.

### GEN-02 — Blå bærer for mange betydninger
- **O:** Royal blå bruges til primærknap (S017, S018), aktiv navigation (S014), links (S010, S012), valgt chip/felt (S017, S018), fokusramme (S002), timer (S009), ikonaccent og "Block default" (S001). Samme hue, forskellige roller.
- **V:** Det er konventionelt og læsbart, men gør det svært at skelne "handling", "selection", "navigation" og "information" uden at læse teksten. Det er en medvirkende årsag til det generiske indtryk.
- **H:** Rollerne kan adskilles med vægt, flade og placering frem for flere farver. Kræver test af, om brugerne opfatter selektion vs. handling korrekt.
- **Sikkerhed:** Middel.
- **Relaterede screenshots:** S001, S002, S009, S010, S012, S014, S017, S018.

### UI-01 — "Add Set" og "Remove Sets" har samme visuelle vægt
- **O:** S001, S002 og S004 viser de to handlinger som to lige store, lige bløde knapper side om side; kun ikon og tekst adskiller. Dark (S064/S066/S068) gentager mønstret.
- **V:** "Add Set" er den hyppige, konstruktive handling; "Remove Sets" er sekundær og potentielt destruktiv. Lige vægt øger risikoen for fejltryk og svækker den primære handling i en situation, hvor brugeren er fysisk aktiv.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Behold Add Set som tydelig sekundær handling; gør Remove Sets til en mere diskret tekst-/overflow-handling. Undersøg, om sletning af sæt har undo (S022 antyder ja).
- **Prioritet:** P2.

### UI-02 — Gennemførte og aktive sæt er for ens
- **O:** I S001 er sæt 1 gennemført, men værdierne 140/5/8 har næsten samme størrelse og vægt som sæt 2's aktive felter. Forskellen bæres primært af den grønne badge og den blå fokusramme. I S004 vises begge uafsluttede sæt som felter. I dark (S064/S065) er gennemførte værdier derimod dæmpede grå, mens den aktive række er hvid.
- **V:** Under træning skal brugeren hurtigt kunne se "hvor er jeg", "hvad er klaret", og "hvad mangler". Når talvægten er ens, kræver det mere scanning. En dæmpning af gennemførte rækker og en tydeligere aktivering af den aktuelle række vil styrke hierarkiet. Dark demonstrerer netop den ønskede dæmpning; light bør følge samme princip.
- **Sikkerhed:** Middel–høj.
- **Anbefaling (foreløbig):** Differentier completed/active/planned med mere end badge: fx dæmpet tekst og flade på completed, stærkere markering af aktiv række. Bevar de tre ikoner.
- **Prioritet:** P2.

### UI-03 — Øvelsesnavne afkortes for tidligt
- **O:** S001/S003 viser "Chest Pr…" som primær identifikator, mens metadata som "Machine · Hammer Strength" får plads. Dark gentager det i S064/S066.
- **V:** Øvelsesnavnet er det vigtigste, brugeren skal genkende. Afkortning tvinger brugeren til at gætte eller åbne kortet. Metadata bør vige først.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Lad navnet fylde mere, flyt metadata til en anden linje, eller tillad to linjer. Løses lokalt i øvelseskortet.
- **Prioritet:** P3.

### UI-04 — Numpad: værdien og handlingerne konkurrerer med tasterne
- **O:** S008 viser "WEIGHT 102.5" og kontekstlinjen i top, men den store visuelle flade er de 12 taster. NEXT er lys/blå sekundær; DONE er fyldt blå primær. "NEXT" og "DONE" har samme størrelse.
- **V:** Når brugeren indtaster en vægt, er den indtastede værdi den vigtigste information og bør være skærmens visuelle anker. Samtidig er forskellen mellem NEXT og DONE ikke selvforklarende uden kendskab til flowet.
- **H:** NEXT betyder sandsynligvis "næste sæt/felt", mens DONE lukker input. Det skal bekræftes i den faktiske app.
- **Sikkerhed:** Middel (hypotese om flow).
- **Anbefaling (foreløbig):** Gør værdien større og mere central; gør NEXT/DONE semantisk entydige (fx "Næste sæt" / "Gem"). Bevar de store taster.
- **Prioritet:** P2.

### UI-05 — Asymmetrisk affordance i rest-timeren
- **O:** S009: −30 er ren blå tekst, +30 ligger i en lys pill, Skip i en blå pill.
- **V:** Ens funktioner bør se ens ud. −30 kan opfattes som label eller deaktiveret, fordi den mangler container. Waveformens funktion er ikke umiddelbart læsbar.
- **H:** Waveform kan vise lyd/beep eller rest-progression; skal bekræftes.
- **Sikkerhed:** Høj på observationen; middel på effekten.
- **Anbefaling (foreløbig):** Behandl −30 og +30 ens; brug waveformen bevidst og forklar den, eller fjern den hvis den er ren dekoration.
- **Prioritet:** P3.

### UI-06 — Svag CTA i tom tilstand
- **O:** S024: "Log it now" er en lys, lavkontrast pill; titlen "Nothing logged" er stærkere. S060/S061 gentager mønstret: "Add a workout"/"Log it now" er lys, mens tre tekstlinks (Copy from history, Import template, Jump to today) konkurrerer om opmærksomheden. S100/S080/S081/S084 viser samme svaghed i dark, hvor knapperne er mørkegrå på sort.
- **V:** Tomme tilstande skal både forklare og give en tydelig vej videre. Her er forklaringen god, men den primære handling er visuelt underordnet, og de mange sekundære links gør startpunktet uklart. I dark (S080/S081/S084) bliver problemet større: den primære CTA er mørkegrå på sort og kan let læses som deaktiveret.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Giv CTA'en primær vægt (fyldt blå eller tydelig outline), eller gør hele det relevante område handlingsanvisende. Bevar den rolige tomhed og den konkrete copy.
- **Prioritet:** P2.

### UX-01 — Muskelbar og datostribe kræver fortolkning
- **O:** S010: "Today's muscles · this rotation", "Open cockpit", bars med prik og 2/8, 4/4 ✓, 6/12. S011: check, slash, streg og prik uden legend; valgt dag i cirkel.
- **V:** Komponenterne er informationsrige og app-specifikke, men flere symboler og begreber forklares ikke på skærmen. "Cockpit" og "rotation" er karakterfulde, men kan kræve indlæring. Det er især kritisk under træning.
- **H:** Der findes måske forklaringer i onboarding eller via tooltip; ikke set i materialet.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Overvej en kort legend eller en mere selvforklarende label i selve komponenten; bevar "cockpit" som produktets sprog, hvis test viser forståelse.
- **Prioritet:** P2.

### UX-02 — To filterrækker med samme selektionssprog
- **O:** S018: "Chest" er valgt med check i første række; "All" er valgt med check i anden række sammen med udstyrschips. Begge rækker bruger samme pill-stil. S093 gentager mønstret i dark med grå selected-chips og blå checkboxe.
- **V:** Det er logisk (muskel + udstyr), men visuelt fremstår det som to konkurrerende "valgt"-tilstande uden domænelabels. Brugeren kan være i tvivl om, hvorfor både Chest og All er markeret.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Tilføj små, diskrete labels ("Muskel", "Udstyr") eller brug en anden kontrolform til udstyr. Bevar de store trykområder og den dynamiske CTA.
- **Prioritet:** P2.

### UX-03 — "AI Coach Studio" hører ikke under DATA
- **O:** S019 placerer "Backup & Restore" og "AI Coach Studio" i samme DATA-kort.
- **V:** Backup er dataadministration; AI Coach Studio er analyse/eksport af træningsdata. At blande dem svækker informationsarkitekturen og gør funktionen sværere at finde.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Overvej en selvstændig sektion (fx "Coach" eller "Analyse") eller en anden placering. Kræver kendskab til funktionens omfang.
- **Prioritet:** P3.

### A11Y-01 — Mulig kontrastudfordring i snackbar
- **O:** S022: "Undo" er lys blå på mørk marineblå baggrund; teksten er relativt lille.
- **V:** Lys blå på mørk baggrund kan ligge under 4.5:1 for normal tekst. Det kan ikke afgøres sikkert ud fra et screenshot.
- **Sikkerhed:** Lav–middel (hypotese).
- **Validering:** Kontrastmåling og test ved stor tekst.
- **Prioritet:** P2 hvis måling bekræfter.

### A11Y-02 — Små ikonknapper og manglende labels skal verificeres
- **O:** S013 (gear), S017 (3-prik), S018 (checkboxer), S019 (chevrons), S020 (back) er ikonbaserede. Flere ser visuelt små ud.
- **V:** Ikon-only handlinger kræver både tilstrækkeligt trykområde (mindst 48×48 dp) og TalkBack-labels. Screenshots kan ikke dokumentere noget af det.
- **Sikkerhed:** Lav (kræver test).
- **Validering:** TalkBack-gennemgang og måling af touch targets.

### DS-01 — Typografisk system er stærkt, men brugen er mere ensartet end tokens
- **O:** S016 viser mange niveauer og en dedikeret `IronLogCellValue`. S001–S004 bruger store fede tal, men både label, knaptekst og sekundær metadata ligger tæt på hinanden i vægt. Toppen af skalaen (display/headline) virker visuelt tæt.
- **V:** Der er et reelt system, men kerne-skærmene udnytter det ikke fuldt ud. Særligt i træningssessionen bør tal og status have en tydeligere rollefordeling.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Fastlæg eksplicit, hvilke tokens der må bruges til hhv. sætværdi, target, label og sekundær metadata; undgå at alt får samme fede vægt.
- **Prioritet:** P2.

### UI-07 — FAB overlapper sidste element i lister
- **O:** S026: FAB "Create program" dækker nederste højre del af tredje programkort, hvor 3-prik-menuen skulle være. S031: FAB "Create exercise" overlapper Plank-kortet. S027: FAB "Add exercise" overlapper nederste øvelseskort. Samme overlap i dark: S085 (tredje programkort), S086 (sidste øvelseskort) og S089 (Plank).
- **V:** En fast FAB må ikke dække interaktive elementer. Hvis 3-prik-menuen er eneste adgang til redigering/sletning, er problemet alvorligt for de nederste elementer. Selv hvor der kan scrolles, er det en synlig finish-fejl.
- **Sikkerhed:** Høj på overlap; middel på konsekvens (afhænger af scroll og menuindhold).
- **Anbefaling (foreløbig):** Tilføj bundpadding til listen svarende til FAB-højde + margin, så sidste række og menu kan scrolles fri. Lokal layoutrettelse.
- **Prioritet:** P1/P2.

### UI-08 — Skeleton matcher ikke det indlæste layout
- **O:** S036 viser fem løse, runde tekstbarer. De faktiske lister (S025/S026/S031) består af store kort, grupperede rækker og FAB.
- **V:** En skeleton skal efterligne den endelige struktur for at undgå layout-hop og for at give en realistisk forventning. Her ligner den en anden skærm.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Byg skeleton af de samme kort- og rækkestørrelser som den faktiske liste; vis evt. 2–3 kort. Lokal/komponentniveau.
- **Prioritet:** P3.

### UI-09 — Afklippede horisontale kontroller
- **O:** S027: "+ Add day" er skåret midt i teksten ved højre kant. S031: "Du…" (Dumbbell) er skåret. S010: "Qua…" er skåret.
- **V:** Afklipning midt i ord skjuler valgmuligheder og kan læses som en renderingsfejl. Horisontal scroll er ikke tydelig uden peek/fade.
- **Sikkerhed:** Høj på observation; middel på effekt.
- **Anbefaling (foreløbig):** Sikr slutpadding og en tydelig "flere findes"-affordance (delvist synligt næste element eller fade). Undgå at afklippe labels midt i ord.
- **Prioritet:** P3.

### UX-04 — Dobbelt "Create program" på tom skærm
- **O:** S025 har både en lys "Create program"-knap i tomhedstilstanden og en blå FAB med samme label.
- **V:** To indgange til samme handling med forskellig vægt gør tomhedstilstanden ufokuseret og tvinger et unødigt valg. Det svækker den ellers rolige og klare tomhedstilstand.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg én primær indgang. Behold den centrale CTA i tomhedstilstanden og skjul FAB'en der, eller fjern den centrale CTA og behold FAB'en. Niveau A.
- **Prioritet:** P2.

### UX-05 — "Replace exercise" kan erstatte en øvelse med sig selv
- **O:** S035: overskriften siger "Replace exercise — Bench Press", og den valgte række i "Replace with" er også "Bench Press". "Replace" er aktiv.
- **V:** En bekræftet handling uden effekt undergraver tilliden og kan få brugeren til at tro, at noget blev ændret. Den nuværende øvelse bør ikke være en gyldig erstatning.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Filtrer den aktuelle øvelse fra listen, eller markér den "Current" og deaktiver valg/bekræftelse.
- **Prioritet:** P3.

### UX-06 — Tvetydig kontekst i "rediger øvelse"-sheet
- **O:** S030: titlen er "Bench Press", men underteksten lyder "Lower 1 — Squat · Machine · Hammer Strength · …".
- **V:** Dagskontekst og øvelsesmetadata blandes i én linje og afkortes. Det kan få brugeren til at tro, at der redigeres en anden øvelse/dag end intended.
- **H:** "Lower 1 — Squat" er dagnavnet, ikke øvelsen. Skal bekræftes.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Adskil dag og udstyr i to korte linjer, eller vis kun det, der er nødvendigt for at identificere konteksten. Undgå "…" i en kritisk kontekstlinje.
- **Prioritet:** P2.

### UX-07 — Brand-step og manuelt weight step kan modsige hinanden
- **O:** S017 siger, at brandet "sets the weight step", og viser Hammer Strength = 2.5 kg. S033 viser samme Hammer Strength med 5 kg valgt under "Weight step".
- **V:** Der er to sandheder for vægtsteppet. Brugeren kan ikke se, om 5 kg er en tilsigtet override, eller om brandets 2.5 kg burde gælde.
- **H:** Manuel override kan være tilsigtet.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Vis brandets standard og eventuel override eksplicit (fx "Brand default 2.5 kg · Override 5 kg"), eller lås steppet til brandet. Niveau A/B.
- **Prioritet:** P2.

### DS-02 — To forskellige bar-sprog for samme datatype
- **O:** S010 bruger segmenterede bars med en prik som målmarkør. S027 bruger enkelte, glatte bars uden målmarkør og viser i stedet "+1"/"−5" som tekst. S051 viser Back 21/16 som en helt fyldt bar med target-tick, hvor over-target kun fremgår af "+5 above target"; S049 viser Quads 12/16 med "−4 sets" i grå.
- **V:** Volumendata præsenteres i to visuelle sprog. Brugeren skal lære to komponenter til samme slags indsigt, og over-target-tilstanden bæres kun af tekst. En fuld bar kan let læses som "fuldført" snarere end "over mål".
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Definér én bar-komponent med valgfri målmarkør og en tydelig over/under-tilstand; brug signalrollerne (S016) semantisk. Fælles komponentændring.
- **Prioritet:** P2.

### DS-03 — RPE-formatering varierer
- **O:** S001: "@8". S027: "@ 8.0". S030: "7.5".
- **V:** I et datatungt produkt er inkonsistent præcision unødig støj og kan få 8 og 8.0 til at se ud som forskellige niveauer.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg én konvention (fx @8 / @8.5 uden efterfølgende nul, eller altid én decimal) og brug den i target, program og sheet.
- **Prioritet:** P3.

### DS-04 — Blå underline i tekstfelter kan ligne fokus/fejl
- **O:** S028, S029, S032 og S033 viser navnefelter med en markant blå underline, også hvor feltet ikke tydeligt er i fokus. Søgefelter andre steder er store pills uden underline.
- **V:** Blå signalerer normalt fokus/aktivitet. Hvis underlinen er standard, svækkes fokusfeedbacken, og feltet kan ligne en fejl eller en aktiv tilstand.
- **H:** Feltet kan være fokuseret i skærmbilledet; markøren er ikke synlig.
- **Sikkerhed:** Lav–middel.
- **Anbefaling (foreløbig):** Verificér fokustilstanden; brug neutral underline som standard og blå kun ved fokus. Overvej samme inputfamilie til navn og søgning.
- **Prioritet:** P3.

### UI-10 — Selected state i "Session metrics" er inkonsistent
- **O:** S044: "Sleep quality 5" er valgt med lys blå flade **og** check. "Session effort 10" er valgt med beige flade **uden** check. S111 gentager det i dark: Sleep 5 er mørkeblå med check; Effort 10 er mørk amber uden check. Begge er enkeltvalg i samme type kontrol.
- **V:** Samme interaktion bør se ens ud. Når check mangler, kan 10 se ud som en hover/fremhævet værdi frem for et valgt svar. Den beige farve kan være semantisk (max effort), men så blandes selektion og betydning i samme signal.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Giv alle valgte svar samme strukturelle markering (check + kant/flade). Brug eventuelt en sekundær semantisk markør (lille label eller kant) til "max effort". Niveau A/B.
- **Prioritet:** P2.

### UI-11 — "RPE vs plan"-kortet blander to forskellige metrics
- **O:** S041: kortet viser "+0.1 on plan" og under det "83% of sets on plan".
- **V:** Kortet besvarer både "hvor hårdt var det ift. plan?" og "hvor mange sæt fulgte planen?". De to tal kan let læses som én sammenhæng, og "on plan" gentages. Det svækker præcisionen i en ellers meget præcis rapport.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Flyt "83% of sets on plan" til Sets-kortet eller en selvstændig compliance-linje. Behold RPE-kortet til RPE-deltaet.
- **Prioritet:** P2.

### UI-12 — "Export CSV" fremstår deaktiveret
- **O:** S041: "Export CSV" er centreret grå tekst, mens "BACK UP" er blå og "Done" er fyldt blå. S108 gentager det i dark, hvor grå på sort er endnu mere deaktiveret-lignende.
- **V:** Grå tekst er den gængse deaktiverede tilstand. En fungerende eksport kan derfor blive overset, og de tre bundhandlinger får tre forskellige, delvist tilfældige vægtninger.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Giv eksport en tydelig, aktiv tertiær stil (eller læg den i en overflow-menu), og behold én primær handling (Done). Niveau A.
- **Prioritet:** P2.

### UI-13 — "+3 min" mangler sammenligningsgrundlag
- **O:** S041: Duration viser "57 min" og "+3 min"; RPE-kortet skriver eksplicit "on plan", men duration gør ikke.
- **V:** Det er uklart, om +3 min er mod plan, forrige session eller gennemsnit. Lille, men mærkbart i en rapport, der ellers er omhyggelig med kontekst.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Skriv "vs plan +3 min" eller fjern deltaet. Niveau A.
- **Prioritet:** P3.

### UX-08 — Tom progress-skærm overbelastes af tomme moduler
- **O:** S038: "No key lifts yet", "No PRs recorded in period", to statkort med "—" og en aktiv "Ask the coach about these 12 weeks". S105 gentager det i dark.
- **V:** Fire store tomme flader gentager samme budskab, og den eneste CTA er irrelevant uden data. Skærmen mangler en vej videre (log/start træning, vælg key lifts). Det er en strukturel tomhedstilstand, ikke bare en manglende label.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Erstat de fire moduler med én rolig tomhedstilstand, der forklarer, hvad der skal til, og giver én relevant handling. Deaktiver eller skjul coach-CTA'en, indtil der er data. Niveau C.
- **Prioritet:** P2.

### UX-09 — Warning om ufuldstændige sæt fører ikke til handling
- **O:** S043: beige chip "⚠ 3 incomplete sets"; ingen knap/link; Save er aktiv.
- **V:** En advarsel uden en vej til at se eller rette de tre sæt øger den kognitive belastning og kan få brugeren til at trykke Save i tvivl. Hvis ufuldstændige sæt er acceptable (fx failed sets), bør det siges.
- **H:** Chippen kan være klikbar, men det fremgår ikke.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Gør chippen trykbar til en gennemgang af de tre sæt, eller forklar konsekvensen kort. Niveau B.
- **Prioritet:** P3.

### UX-10 — Eye-ikonet i "Weekly set targets" er tvetydigt
- **O:** S048: hver muskelrække har et blåt eye-ikon; alle er ens, og der findes ikke en synlig off-tilstand. S114 gentager det i dark, hvor de blå ikoner er endnu mere handlingslignende.
- **V:** Eye signalerer normalt vis/skjul, men skærmen sætter ugentlige sætmål. Brugeren kan ikke vide, om ikonet inkluderer musklen i volumen-cockpit, skjuler den, eller bare er dekoration. Det er en central indstilling uden forklaring.
- **Sikkerhed:** Høj på observationen; middel på effekten.
- **Anbefaling (foreløbig):** Brug en labeled switch/checkbox ("Include in volume") eller fjern ikonet. Vis tydeligt on/off. Niveau A/B.
- **Prioritet:** P2.

### DS-05 — Stjerne bruges til både Favorites, Key lifts og brand
- **O:** S031: stjerne markerer favoritøvelser. S040: stjerne er header-ikon for "Key lifts". S017: stjerne vises på den valgte Hammer Strength-brand.
- **V:** Samme symbol bærer tre forskellige betydninger. Det svækker genkendeligheden og gør det sværere at forstå, hvad en stjerne egentlig betyder i en given kontekst.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Reserver stjernen til favorites. Brug fx en pin, et diagram-ikon eller en tydelig label til key lifts; afklar brand-stjernen.
- **Prioritet:** P3.

### UI-14 — Datostribe: "valgt dag" og "i dag" bruger to konkurrerende markeringer
- **O:** S060/S061: torsdag 27 har en mørk outline; lørdag 29 (S060) og tirsdag 25 (S061) har en lys, fyldt cirkel. S011 viser fredag 23 som fyldt cirkel med prik; S012 viser torsdag 27 med outline. Dark gentager præcis samme mønster: S080/S081 (outline 27, grå fill 29/25) og S075 (valgt 23 med grå fill + prik).
- **V:** En fyldt cirkel læses normalt som "valgt", men her er det sandsynligvis "i dag", mens outline er den valgte dag. Uden legend kan brugeren planlægge eller logge på den forkerte dag. Det er en central fejlrisiko i kalenderen.
- **H:** Fyld = i dag, outline = valgt. Skal bekræftes i den faktiske app.
- **Sikkerhed:** Høj på observationen; middel på betydningen.
- **Anbefaling (foreløbig):** Brug én entydig valgt-tilstand (fx fyldt + check) og én separat "i dag"-markør (fx lille prik + label). Tilføj kort legend eller label ved behov.
- **Prioritet:** P2.

### UI-15 — "Zero volume"-rækken er ulæselig
- **O:** S049: "Zero volume (9) · BCK BIC CAL COR FOR GLU H…".
- **V:** Tre-bogstavsforkortelser og afklipning gør det umuligt at se, hvilke muskler der mangler volumen. Det ligner debug-tekst i en ellers poleret skærm.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vis en opsummering ("9 muscles with no volume") og en udvidelig liste med fulde muskelnavne eller chips. Bevar den samlede række som overblik.
- **Prioritet:** P2.

### UX-11 — Cockpittets "in band" og target-matematik er uigennemsigtig
- **O:** S049: "2 muscles in band", "Block × 1.40", "Baseline W1: 100 sets", "Total Targets 28 / 126 sets" og "−98 sets". 100 × 1.40 = 140, ikke 126.
- **V:** "In band" er skærmens vigtigste succesmål, men forklares ikke. Samtidig ser regnestykket bag de 126 sæt inkonsistent ud. Når brugeren ikke kan gennemskue, hvordan målet er beregnet, er det svært at handle på afvigelsen.
- **H:** 126 kan være et ugentligt, afrundet eller periodiseret delmål; det kræver dokumentation.
- **Sikkerhed:** Høj på observationen; middel på årsagen.
- **Anbefaling (foreløbig):** Definér "in band" og vis formlen/enheden, fx "Week 3 target: 126 sets (baseline 100 × 1.26)". Undgå at vise både "×1.40" og et mål, der ikke kan udledes af det.
- **Prioritet:** P2.

### UX-12 — Tom cockpit: "tilføj muskler" vs. "unhide muskler"
- **O:** S050: Total Targets siger "No volume targets until muscles are added"; tomhedstilstanden siger "No muscles visible — Unhide muscles to see your volume ledger". Der er ingen knap til at gøre nogen af delene.
- **V:** To forskellige diagnoser og ingen direkte handling. Brugeren efterlades i en blindgyde og kan ikke vide, om problemet er manglende data eller skjulte muskler.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg én diagnose og giv én CTA, fx "Manage muscles" eller "Unhide all", der fører til S048. Niveau B/C.
- **Prioritet:** P2.

### UX-13 — "Advance to week 3" er en primær, uigenkaldelig handling uden bekræftelse
- **O:** S058: "Advance to week 3" er fyldt blå og ændrer ugens volumenmål/RPE/back-offs for berørte øvelser. Der er ingen bekræftelse eller fortryd.
- **V:** Handlinger, der ændrer hele programmets næste uge, bør have en tydelig konsekvensbekræftelse eller en nem vej tilbage. Det er især vigtigt, fordi knappen er let at ramme.
- **H:** "Change block or week…" kan fungere som fortrydelse; det skal bekræftes.
- **Sikkerhed:** Middel.
- **Anbefaling (foreløbig):** Vis en kort bekræftelse med "Week 3: ×1.40, RPE 7.5, 3 × 85 %" og en Undo efter handling. Niveau B.
- **Prioritet:** P3.

### UI-16 — Diff viser uændrede felter
- **O:** S057: "Reps: 3 → 3" blandt de anbefalede ændringer.
- **V:** En diff skal vise, hvad der ændres. Uændrede felter skaber støj og kan få brugeren til at tro, at der sker noget med reps.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vis kun ændrede felter, eller vis uændrede felter dæmpet/udeladt. Niveau A.
- **Prioritet:** P3.

### DS-06 — Tre forskellige loading-mønstre
- **O:** S036: løse tekstbarer. S054: en lille spinner på en tom skærm. S062: én meget stor tom card-flade + en lille cirkel. S083: samme store, tomme card-skeleton i dark, hvor den næsten falder i baggrunden.
- **V:** Skærmene taler tre forskellige loading-sprog, og ingen af dem efterligner det indlæste layout. Det giver layout-hop og en ujævn oplevelse af hastighed.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Definér ét skeleton-system, der spejler de faktiske kort/rækker, og brug spinneren til korte, lokale ventetider. Niveau B.
- **Prioritet:** P2.

### DS-07 — Tal- og enhedsformatering varierer
- **O:** "3 400 tokens" (S056), "7,243 kg" (S041), "82.4" (S039), "85 %" (S058/S059), "83%" (S041), "125.0 kg" (S057), "140×5 @8" (S001) og "3 × 5 @ 8.0" (S027).
- **V:** Tusindseparator, decimaler, mellemrum før % og RPE-præcision skifter uden en tilsyneladende regel. I et datatungt produkt gør det tal sværere at sammenligne og får UI'et til at virke mindre gennemarbejdet.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Indfør én locale-bevidst talformatter og én konvention for %, vægt og RPE (se også DS-03). Brug kompakt notation konsekvent, fx "3,400 tokens" eller "3 400 tokens" — ikke begge.
- **Prioritet:** P3.

### DS-08 — Primærknappens tekstfarve skifter mellem temaer
- **O:** Light: hvid tekst på royal blå (S017, S050). Dark: sort tekst på bright blue (S067, S072, S084, S090). Samme primærkomponent, samme rolle.
- **V:** Skiftet giver dark-temaet en mere "elektrisk" karakter, men det er også et skift i produktets stemme. Hvis det er bevidst, skal det være en dokumenteret token-regel; hvis ikke, fremstår temaerne som to forskellige designsystemer.
- **H:** Sort på lyseblå kan være valgt for at sikre høj kontrast i dark. Det skal måles, ikke antages.
- **Sikkerhed:** Høj på observationen; middel på vurderingen.
- **Anbefaling (foreløbig):** Beslut og dokumentér `onPrimary` pr. tema. Behold gerne den høje kontrast, men gør den til en bevidst regel og test mod WCAG.
- **Prioritet:** P2.

### DS-09 — Selected state har flere farvesprog i dark
- **O:** S085: valgt dag-tab er grå med check. S092: valgt brand-række er mørkeblå med check. S093: valgte checkboxe er bright blue. S091: valgte chips er grå med check. S077: aktiv navigation er mørkeblå baggrund + blå ikon. S111: Sleep 5 er mørkeblå med check, mens Effort 10 er amber uden check. S123 viser den stærkeste variant: mørkeblå card + blå radio + hvid tekst.
- **V:** "Valgt" betyder det samme, men ser forskelligt ud. I light var selektion næsten konsekvent pale blue; i dark splittes sproget i grå, mørkeblå og bright blue. Det svækker genkendeligheden og gør det sværere at se, hvad der er valgt kontra aktivt.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Definér et lille sæt selektionsroller (valgt filter, valgt række, aktiv navigation, checkbox) og genbrug dem. Brug check + form som fælles bærer, ikke kun farve.
- **Prioritet:** P2.

### DS-10 — Tekstfelter skifter mellem filled+underline og outlined
- **O:** Light: create/edit exercise har filled felt med blå underline (S032/S033). Dark: samme felter er outlined (S090/S091). Dark program builder har stadig filled felt med blå underline (S087). Light program builder gør det samme (S028).
- **V:** Samme inputtype har forskellig affordance på tværs af temaer og skærme. Blå underline kan desuden læses som fokus, selv når feltet ikke er i fokus. Det gør det sværere at forudsige, hvordan et felt opfører sig.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg én feltfamilie pr. tema, og brug blå markering udelukkende ved fokus. Hvis outlined er det bedre valg i dark, bør light overveje samme familie.
- **Prioritet:** P2.

### UI-17 — Programmets titel er dæmpet i dark
- **O:** S085: "Upper/Lower Bench Specialization" og "Push Pull Legs Hypertrophy" står i mellemgrå, mens day-chips, metadata og knapper er lysere/hvidere.
- **V:** Programmets navn er den vigtigste identifikator og bør have den stærkeste tekstvægt. Når titlen er dæmpet, læses den som sekundær information, og kortet får et svagt fokus.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Brug primær tekstfarve til programtitlen; behold grå til metadata. Kontrollér, at titlen ikke bruger samme token som disabled/secondary text.
- **Prioritet:** P2.

### UI-18 — Data bars mister figur-grund-kontrast i dark
- **O:** S074: muskelbarernes track og fill er næsten samme grå. S086: volumenkortets 11 bars er svage mod den mørke card-flade. S083/S103: skeleton er næsten usynlig. S115 viser derimod en klar variant: cockpit-ledgerens lyse fill på mørk track er let at aflæse.
- **V:** Bars er skærmens vigtigste datavisualisering; når track og fill smelter sammen, kan brugeren ikke aflæse progression på afstand. Cockpittet beviser, at komponenten godt kan fungere i dark; byggeren og muskelbaren bør overtage samme kontrastniveau.
- **Sikkerhed:** Høj på observationen; middel på præcis kontrast.
- **Anbefaling (foreløbig):** Øg forskellen mellem track og fill (lysere fill, mørkere track eller outline), og test på telefon i dårligt lys. Hæv skeleton-kontrasten, så den er synlig uden at dominere.
- **Prioritet:** P2.

### UI-19 — Primære tomhedshandlinger ser deaktiverede ud i dark
- **O:** S080/S081: "Add a workout"/"Log it now" er mørkegrå pills på sort baggrund. S084: den centrale "Create program" er også mørkegrå, mens FAB'en er bright blue.
- **V:** Den primære handling er det mindst fremtrædende element. Brugeren kan overse vejen videre eller tro, at knappen er deaktiveret. I S084 forstærkes problemet af, at den stærke FAB konkurrerer med den svage center-CTA.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Brug bright blue eller en tydelig outline til den primære tomhedshandling. Behold kun én primær indgang pr. skærm.
- **Prioritet:** P2.

### DS-11 — Title Case og sentence case blandes
- **O:** S067: "Add Exercise", "Copy from History", "Import Template", "Jump to Today". Andre steder: "Add exercise", "Add day", "Copy from history", "Import template" (S060/S061).
- **V:** Blandet kapitalisering får UI'et til at virke mindre redigeret og ændrer tonen mellem skærme. Det er en lille, men meget synlig finish-detalje.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg sentence case som standard (det bruges allerede de fleste steder), og ret S067 og eventuelle andre Title Case-labels.
- **Prioritet:** P3.

### A11Y-03 — Sekundær grå tekst i dark kan være under kontrastkravet
- **O:** S085 metadata, S086 volumenlabels, S074 bar-labels og S080/S081 links er mellemgrå på mørkegrå/sort baggrund.
- **V:** De ser læsbare ud på skærmen, men kan ligge under 4.5:1 for normal tekst. Det kan ikke afgøres uden måling. Især de mange små labels i volumenkortet er kritiske.
- **Sikkerhed:** Lav (kræver måling).
- **Validering:** Kontrastmåling på de faktiske farvetokens samt test ved stor tekst.
- **Prioritet:** P2 hvis måling bekræfter.

### UI-20 — Backup-advarslen mister sin semantiske farve i dark-rapporten
- **O:** I light er "No backup taken" mørkerød (S041). I dark er samme tekst hvid (S108), mens backup-statuslinjen bruger salmon til NEVER/CRITICAL (S096).
- **V:** En kritisk systemstatus bør have samme semantiske behandling i begge temaer. Hvid tekst læses som neutral og kan få brugeren til at overse, at der ikke findes en backup.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Brug danger-tokenet (salmon/rød) til "No backup taken" også i dark-rapporten, og hold BACK UP som den handlede link.
- **Prioritet:** P2.

### UI-21 — Grøn "Workout complete" ved 0 sæt
- **O:** S127: 0 sæt, 0 kg volumen, "No sets completed — nothing was recorded", men den grønne scallop-badge og "Workout complete" står uændret.
- **V:** Badgen er det stærkeste succes signal. Når der ikke er registreret noget, kan den virke ufortjent og modsige informationen nedenunder. Det er en edge case, men den er let at ramme (afbrudt træning).
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Brug en neutral/info-tilstand og evt. "Session ended" eller "No sets recorded", når sætantal = 0. Bevar den grønne badge til sessioner med faktisk arbejde.
- **Prioritet:** P3.

### DS-12 — Sektionslabels skifter farve mellem temaer
- **O:** S019: "APPEARANCE", "REST TIMER" og "DATA" er blå. S094: de samme labels er grå i dark.
- **V:** Samme labels har forskellig semantisk rolle i de to temaer. I light kan de læses som links; i dark som dæmpet metadata. Det er en lille, men mærkbar inkonsistens i designsystemet.
- **Sikkerhed:** Høj.
- **Anbefaling (foreløbig):** Vælg én rolle for sektionslabels og brug samme token i begge temaer; sandsynligvis dæmpet uppercase-label, ikke linkblå.
- **Prioritet:** P3.

## 4. Foreløbige styrker, der skal bevares

1. **Præcis træningsterminologi:** "Target 140×5 @8", "Per side 25 · 15", "Straight sets", "HIT", "RPE" — produktet taler som en træningsapp, ikke som en generisk dashboard-app. (S001, S004)
2. **Tilstandsmodel for sæt:** Planned/Active/Done kombinerer form, farve og ikon; ikke farve alene. (S005)
3. **Scallop-badgen:** Et lille, genkendeligt "stempel" for gennemført. (S001, S005)
4. **Rest-timeren:** Stor tid, Skip og en karakteristisk waveform; fungerer som en signature component. (S009)
5. **Datadrevne komponenter:** Muskelbar og datostribe er kompakte og produktnære. (S010, S011)
6. **Destruktive dialoger:** Klar konsekvens, rød semantik, ingen tvivl om Cancel/Delete. (S021, S023)
7. **Feedback og recovery:** "Set deleted"/Undo og "Backup last 23 Oct" giver systemstatus. (S019, S022)
8. **Specifik tom tilstand:** "Nothing logged — Legs A was planned for this day. No sets were recorded." (S024)
9. **Konsistent bundnavigation:** Fire tydelige tabs med labels og genkendelige ikoner. (S014)
10. **Dokumenteret tokenfundament:** Signalroller og ramps findes allerede; det er et bedre udgangspunkt end et rent ad-hoc-design. (S016)
11. **Progress og rapport taler produktets sprog:** e1RM, top set, hard sets, RPE ≥ 7, volume vs same workout, block PR vs all-time. Det er konkret træningsindsigt, ikke generisk dashboard-dekoration. (S037, S041)
12. **Semantisk farvebrug i rapporter:** grøn PR, beige warning ved ufuldstændige sæt, rød ved kritisk backup. Farverne har roller og understøttes af tekst. (S041, S043, S047)
13. **Backup-urgens som systemstatus:** RECENT → DUE → OVERDUE → CRITICAL → NEVER eskalerer med både tekst og farve, og handlingen er konstant. (S047)
14. **Bodyweight-sheetets værdihierarki:** Den store 82.4 kg er skærmens anker, og quick-adjust er sekundære. Det er et godt forbillede for vægtinput (S039 vs. S008).
15. **Forklarende mikrotekst i rapporten:** "Block best, not all-time", "Lower volume expected in Intensification", "Baseline × 1.20 ... Only primary muscles count". Det gør et komplekst domæne lettere at forstå. (S041, S048)
16. **Volume cockpit er appens stærkeste identitet:** rotation, blokmultiplikator, uge-vælger, volumenledger, target-ticks, "On target" og zero-volume-overblik. Det føles som et træningsinstrument, ikke et generisk dashboard. (S049)
17. **Large-font-arbejdet i cockpittet er reelt:** Både S052 og S053 reflower uden overlap i det synlige område; uge-pillen wrapper, og kortene tilpasser sig. Det er et godt tegn på, at tekstskalering er tænkt ind. (S052, S053)
18. **AI-forslag reviewes før apply:** S057 viser tre valgte forslag med før/efter-værdier, begrundelser og en samlet "Apply Selected (3)". Det er en sikker og professionel model for AI-assistance. (S057)
19. **Progressionsarket forklarer to mentalmodeller:** "Follows the block" vs. "Fixed scheme · ignores the block", med en konkret "This week"-opsummering og "Changes save as you pick". (S059)
20. **Kalenderens tomhedstilstande er konkrete:** "This is a rest day in your 8-day rotation" og "Legs A was planned for this day. No sets were recorded." De hjælper brugeren med at forstå, hvorfor der ikke er data. (S060, S061)
21. **Review-før-apply og tydelige diffs:** AI-importen viser mål, reps, RPE og begrundelse pr. forslag, og intet anvendes uden brugerens valg. (S057)
22. **Dark-temaet er en reel re-mapping, ikke en inversion:** Signalroller, volume/heat-ramps, flader og TextBlue er bevidst tilpasset mørke værdier. (S078)
23. **Tom træning i dark er et stærkt mønster:** Fire stablede handlinger med ikoner og én klar primær; langt tydeligere end de svage tomheds-CTAs i kalenderen. (S067)
24. **Valgte rækker i dark-pickere er tydelige:** Mørkeblå flade + hvid check + stjerne giver en klar "valgt"-fornemmelse på trods af de øvrige selektionsforskelle. (S092/S093)
25. **Destruktive handlinger i dark er tydeligt semantiske:** "Remove from day" og "Delete exercise" bruger salmon/rød tekst og er adskilt fra primærhandlingen. (S088/S091)
26. **Dark-cockpittet holder:** Volume cockpit, fit-varianterne og large-font-varianten bevarer hierarki og læsbarhed; ledger-bars er klare og target-ticks fungerer. (S115–S117)
27. **Progressionsarket er bedste eksempel på selected state i dark:** Mørkeblå card, blå radio og hvid tekst giver en entydig valgt-tilstand. (S123)
28. **AI-importens tomme tilstand er veldisponeret:** "Analyze" vises først, når der er tekst at analysere; Paste er eneste handling. (S121)
29. **Rapportens edge cases er gennemtænkte:** Backed-up, block=all-time og first-session har egne, forklarende tilstande i stedet for tomme huller. (S124–S126)
30. **Invers snackbar i dark fungerer:** Den lyse snackbar skiller sig klart ud fra den mørke baggrund og giver "Undo" god læsbarhed. (S098)

## 5. Åbne spørgsmål / manglende materiale

**Produkt og flows**
- Hvad betyder "Block default", og hvad angiver "1/2" med prik i S003?
- Findes der en fast top-/bundbar med start/finish i den aktive træning, som er skåret væk i S001–S004?
- Hvad betyder prikken på muskelbaren, og hvordan er mål/forbrug defineret?
- Hvad gør NEXT kontra DONE i S008?
- Er waveformen i S009 funktionel (lyd/beats) eller dekoration?
- Må man gemme Session metrics helt tomt? Save er aktiv i S042.
- Kan warning-chippen "3 incomplete sets" åbnes? (S043)
- Er "Advance to week 3" reversibel via "Change block or week…"? (S058)

**Data og semantik**
- Hvordan beregnes "Total Targets 126" ud fra Baseline 100 og Block ×1.40? (S049)
- Hvad betyder "in band", og hvilken tolerance definerer det? (S049)
- Gælder periodefilteret (4W/12W/6M/1Y) også statkortene Sessions/Hard sets/Bodyweight? (S037)
- Er sparklines i Key lifts reelle datagrafer med fælles skala, eller dekorative gnister? (S037)
- Er den beige farve på "Session effort 10" bevidst semantisk, eller en utilsigtet variant? (S044)
- Er "Export CSV" en aktiv handling? Den står grå i S041.
- Hvilken locale gælder for tal: "3 400", "7,243" og "82.4"? (S056, S041, S039)

**Muskelvisning**
- Hvad gør eye-ikonet i S048 — inkluderer/skjuler det musklen, og hvordan ser off-state ud?
- Hvordan "unhider" man muskler, når cockpittet siger "Unhide muscles"? (S050)

**Dark mode**
- Er sort tekst på bright blue en bevidst `onPrimary`-regel i dark, eller en tilfældig inversion? (S067, S072, S084)
- Skal programtitler i dark bruge primær tekstfarve i stedet for dæmpet grå? (S085)
- Hvilke selektionsfarver er kanoniske i dark: grå chips, mørkeblå rækker eller bright blue checkboxe? (S085, S091, S092, S093)
- Er sekundær grå tekst og bar-fill i dark over 4.5:1? (S074, S085, S086)
- Skal light overtage dark-temaets dæmpning af gennemførte sæt? (S064 vs. S001)
- Hvorfor mangler "Block best, not all-time." i S124, når den findes i S041? Er det en bevidst state-regel?
- Er den grønne "Workout complete"-badge passende ved 0 sæt? (S127)

**Materiale**
- **Materialefejl:** `copy-history-expanded-light.png` er byte-identisk med `copy-history-light.png`, og `copy-history-expanded-dark.png` er byte-identisk med `copy-history-dark.png` (begge verificeret med SHA256). Den udvidede tilstand kan derfor ikke vurderes i nogen af temaerne.
- **Materialemangel:** Ingen egentlige fejl-, offline-, konflikt- eller gemme-tilstande er set endnu. S036/S103 er skeleton, S038/S105 er tom data, S043/S110 er warning — ikke fejl.
- **Dark-mangler:** Der findes ingen dark-varianter af `nav-bottom-none`, `volume-cockpit-large-font`, `volume-cockpit-loading` og `program-builder-empty`. `workout-session-empty` og `ai-coach-studio-import-empty` findes kun i dark. Det begrænser parvis sammenligning.
- **Dækning:** Alle 127 filer er nu registreret. Der er 63 light, 60 dark og 4 `andet`-varianter.

## 6. Status

Fase 1–4 er gennemført for hele materialet. Den samlede rapport er **ikke** påbegyndt, fordi den kun må udarbejdes, når brugeren udtrykkeligt skriver: **"ALT MATERIALE ER NU LEVERET. GENNEMFØR DEN SAMLEDE ANALYSE."**

Indtil da fungerer dette register som den konsoliderede syntese. De vigtigste tværgående temaer til den endelige rapport er:

1. **Identitet:** Appen har en troværdig "træningsinstrument"-identitet i volume cockpit, progress og rapporten, men kerne-sessionen og de generiske lister er monokrome og skabelonprægede.
2. **Hierarki:** FAB-overlap, svage tomheds-CTAs, dæmpede programtitler i dark og blandede selected states svækker fokus.
3. **Sprog:** Stærk domæneterminologi (e1RM, hard sets, block, RPE) men også jorkestratoren og uforklarede tal ("in band", 126 vs. 140, BCK BIC…).
4. **System:** Dark er en reel re-mapping, men primærknapper, selektionsfarver, tekstfelter og talformatering er ikke standardiseret.
5. **Bevar:** Scallop-badge, rest-timer, sætstatus, cockpit, large-font, AI review-før-apply, destruktive dialoger og backup-urgens.
