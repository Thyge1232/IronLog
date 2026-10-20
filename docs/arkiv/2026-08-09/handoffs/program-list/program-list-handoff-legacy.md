<!-- version: 1 -->

# HANDOFF — My Programs (programliste)

- **Screen name:** My Programs
- **Slug:** program-list
- **Evidens:** `docs/program-list/screenshots/program-list-default-foer.png`,
  `docs/program-list/dumps/window_dump.xml`
- **Dato:** 2026-08-12, 21:37–21:38
- **Enhed:** 22101316G (ruby_eea), Android 14, 1080x2400, density 440 → 2,75 px/dp,
  font_scale 1,0, night mode: nej (light)

---

## 0. Input-status

| Felt | Værdi |
| --- | --- |
| Enheds-konfidens | Høj |
| ADB | OK (`adb devices` → device) |
| Screenshot | OK, hentet via `exec-out screencap` |
| UI-dump | OK, 42.551 bytes |
| Offline-test | Nej — skærmen læser kun den lokale Room-database, ingen netværkssti |
| Dark mode på enhed | Ikke fanget. Kontrast for dark er beregnet mod tokens i `Theme.kt`, ikke mod pixels |
| Usikkerheder | TalkBack er ikke kørt; a11y-påstande hviler på AccessibilityNodeInfo-træet (samme kilde som TalkBack læser), ikke på en oplæsning |

---

## 1. Executive summary

**Score: 4 / 5.**

Skærmen er allerede gennemarbejdet (P-01 … P-14 i `TrainingProgramListScreen.kt`), og det
kan måles: rækkerne er 64dp, alle trailing-kontroller er 48dp, menuen navngiver sit program,
Delete-dialogen bærer programnavnet, og den neutrale FAB rammer sine egne AC'er præcist
(4,08:1 light / 3,96:1 dark mod baggrund, label 4,83:1). Ingen af de tidligere beslutninger
gentages her.

Tilbage står tre ting, hvoraf én er en decideret fejl: **FAB'en "Create Program" har intet
navn i accessibility-træet** — uiautomator sætter selv `NAF="true"` på den, og den er det
eneste element på skærmen der får det flag. De to øvrige er en ergonomisk skævhed
(skærmens vigtigste handling ligger i den øverste femtedel, den sjældneste i tommelzonen)
og en manglende affordance for rækkens egen handling.

**Værste blocker:** LST-01 — den primære oprettelseshandling er navnløs for en skærmlæser.

---

## 2. Measured findings

### Ergonomi (Fitts, Hoober)

| Element | Bounds (px) | Størrelse | Vurdering |
| --- | --- | --- | --- |
| Programrække (hele) | [0,361][1080,537] | 393 × 64dp | ≥48dp |
| CONTINUE | [520,372][893,526] | 136 × 56dp | = `PrimaryActionHeight` |
| Activate (×6) | [585,738][882,870] | 108 × 48dp | = `SecondaryActionHeight` |
| ⋮ (×7) | [915,383][1047,515] | 48 × 48dp | OK |
| FAB "Create Program" | [561,1874][1036,2006] | 173 × 48dp | M3 ExtendedFAB er 56dp; her tvunget til 48dp af `IronLogNeutralExtendedFab` |
| Bundnavigation | [0,2050][1080,2270] | 72 × 80dp pr. item | OK |

Tommelzone, målt fra et naturligt højrehånds-drejepunkt ved (900, 2200) px:

- CONTINUE-center (706, 449) → **641dp** afstand
- FAB-center (798, 1940) → **101dp** afstand

Skærmens hyppigste handling ligger altså 6,3 gange længere væk end dens sjældneste.

### Kontrast (målt med `ui-measure`, tokens fra `Theme.kt`, `dynamicColor = false`)

| Par | Light | Dark | Krav |
| --- | --- | --- | --- |
| FAB-label PureWhite / SlateGray | 4,83:1 | 4,83:1 | 4,5:1 tekst |
| FAB-flade SlateGray / background | 4,08:1 | 3,96:1 | 3:1 non-text |
| Rækkedivider DividerHairline / surface | 2,53:1 | 2,26:1 | 3:1 non-text — under grænsen, men dividere er dekorative her, ikke betydningsbærende |

Ingen af tallene er nye: de står allerede i FIX-P08-B's kommentar i `Theme.kt` og er
verificeret uændrede. **Der er ingen kontrast-action på denne skærm.**

### Accessibility-træ

- Præcis ét `NAF="true"`-flag i hele dumpet: FAB'en `[561,1874][1036,2006]`.
- FAB'ens undertræ: `View [660,1875][981,2007]` → `View [660,1918][981,1964]` (tekstens
  fodaftryk, 117 × 17dp) — **uden `text` og uden `content-desc`**. Søgning på strengen
  "Create Program" i hele dumpet giver 0 træffere.
- Til sammenligning eksponerer CONTINUE sin tekst korrekt (`TextView "CONTINUE"`), og
  Activate-knapperne bærer hver deres `content-desc` ("Activate 5x5 Strength" osv.).

---

## 3. Prioriteret action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success metric |
| --- | --- | --- | --- | --- | --- |
| LST-01 | HIGH | `IronLogNeutralExtendedFab` (delt med builder + exercise library) | FAB'en har hverken tekst eller content-desc i a11y-træet; uiautomator flagger den NAF | Giv FAB-noden et eksplicit tilgængeligt navn ("Create Program"), så det ikke afhænger af at label-slottet merges | Dump viser `content-desc` eller `text` = "Create Program" på den klikbare node; ingen NAF på skærmen |
| LST-02 | MEDIUM | Skærmlayout / CONTINUE | Skærmens primære handling ligger 641dp fra tommelens hvilepunkt; FAB'en 101dp. Kræver ejerbeslutning, ikke en fri implementering | Tre veje: (a) accepteres som konsekvens af listeformen, (b) en bundforankret "Continue"-linje for det aktive program, (c) det aktive program flyttes til et kort nederst. Vælg én | CONTINUE-center ≤ 300dp fra (900,2200), ELLER beslutning skrevet i `docs/owner_decisions.md` |
| LST-03 | MEDIUM | `ProgramRow` | Rækkens egen handling (åbn builder) har ingen synlig affordance og intet navn; menuen tilbyder Rename og Delete, men ikke Edit. Eneste vej til builderen er et umærket tryk på rækken | Enten et trailing `›`-chevron på rækken, eller "Edit" som menuens øverste punkt. Ikke begge | Der findes mindst én kontrol der ved navn fører til builderen; verificeres i dump |
| LST-04 | LOW | Top bar | Tilbagepil på en bundnavigations-rod. Gælder hele appen (Analytics har den også), ikke kun denne skærm | Ingen handling isoleret her — noteres så den ikke findes igen som "kun på programlisten" | — |

---

## 4. Detailed specifications

### LST-01 — FAB uden tilgængeligt navn

**Hvad/hvor:** `IronLogNeutralExtendedFab` i `ui/components/IronLogButtons.kt`, kaldt fra
`TrainingProgramListScreen.kt` (label "Create Program"), `ProgramBuilderScreen.kt`
(label "SAVE PROGRAM") og `ExerciseLibraryScreen.kt`.

**Nuværende:** ikonet sendes med `contentDescription = null` (korrekt — det er dekorativt),
og labelen ligger i `text`-slottet. Slottets tekst når ikke frem til den klikbare node:
dumpet viser en tom `View` hvor teksten står, og en tom `android.widget.Button` med FAB'ens
bounds. Resultatet er en knap uden navn på tre skærme, hvoraf den ene er appens
gem-handling.

**Ønsket tilstand:** knappen annonceres med sin egen label. Navnet må komme fra ét sted, så
label og annoncering ikke kan drifte fra hinanden.

**Skyggerisici:** sættes et navn på FAB-noden OG teksten begynder at merge korrekt efter en
M3-opgradering, risikerer man dobbelt oplæsning. Vælg en løsning der er idempotent
(ét navn, ét sted), ikke to lag der begge kan tale.

**Verifikation:** nyt `uiautomator dump` på hver af de tre skærme; ingen `NAF="true"`, og
den klikbare FAB-node bærer navnet.

### LST-02 — Primærhandlingens placering

**Målt evidens:** se afsnit 2. Dette er den eneste af skærmens fund der ændrer dens form,
og valget mellem de tre veje ændrer hvordan appen bruges — det er ejerens, ikke
implementeringens (CLAUDE.md regel 16). Byg ikke (b) eller (c) uden svar.

**Modargument der skal med i beslutningen:** LOG-fanen er den normale indgang til dagens
træning. Er programlisten reelt en administrationsskærm, er (a) det rigtige svar, og så
skal fundet lukkes frem for at bygges.

### LST-03 — Rækkens egen handling

**Nuværende:** `onClick = onEdit` på hele rækken. Rækken ser ud som en beholder for
CONTINUE/Activate og ⋮; intet siger at den selv gør noget. Menuen har efter P-12/P-13
Rename og Delete, og Activate blev bevidst fjernet derfra — men Edit har aldrig været der.

**Ønsket tilstand:** handlingen navngiver sig selv ét sted. Et chevron er billigst visuelt;
et menupunkt er billigst for TalkBack. Vælg det ene og lad rækkeklikket blive.

---

## 5. Acceptance criteria

- **AC1 (LST-01) — RETTET 2026-08-13 efter at den oprindelige formulering bestod på en knap
  uden navn.** Kriteriet var "nul `NAF="true"` og FAB-noden har et ikke-tomt `content-desc`".
  Det er ikke godt nok, og det blev målt to gange:
  - Forsøg 1 gav en node med navnet og `focusable="false"` ved siden af den klikbare node, som
    stadig havde tomt `content-desc`. NAF-flaget forsvandt. TalkBack stopper på den klikbare.
  - Forsøg 2 fjernede beskrivelsen helt fra træet. NAF-flaget var STADIG væk.

  uiautomators NAF-heuristik er altså tilfreds med en hvilken som helst efterkommer, og "nul NAF"
  kan derfor ikke bruges som bevis. Det gyldige kriterium er:

  **Den node der bærer `clickable="true"` skal SELV have et ikke-tomt `content-desc`, og der må
  kun være én sådan node i FAB'ens bounds.** Verificeres ved at læse netop den nodes egne
  attributter, ikke ved at tælle flag.
- **AC2 (LST-01):** samme gælder builderens FAB ("SAVE PROGRAM") og exercise-library'ens.
  Ét fix, tre dumps.
- **AC3 (LST-03):** dumpet indeholder en klikbar node på ≥48dp, hvis navn indeholder
  "Edit", som fører til builderen — eller et chevron-ikon med et tilsvarende navn.
- **AC4:** FAB'ens flade og label måler uændret 4,08:1 / 3,96:1 / 4,83:1 efter ændringen.
  Et tilgængeligt navn må ikke koste FIX-P08-B's målte balance.

---

## 6. State-gaps

| State | Status |
| --- | --- |
| Loading | Kun læst i kode (`LoadingArea`, "Loading programs"). Ikke set på enhed |
| Empty (0 programmer) | **Ikke verificeret.** Både `activePrograms` og `inactivePrograms` kan være tomme; koden emitterer da hverken header eller række, og skærmen står tilbage med FAB'en alene. Førstegangsbrugerens skærm er dermed uverificeret |
| Error | Snackbar-sti findes (`ShowError`); ikke udløst |
| Offline | Ikke relevant — lokal database |
| Ekstreme værdier | Ikke verificeret: langt programnavn (rækken er `maxLines = 2` + `IntrinsicSize.Min`), 0 dage, 99 øvelser |
| Dark mode | Ikke fanget på enhed. Tokens målt |
| Large text | Ikke verificeret. font_scale var 1,0 |
| TalkBack | Ikke kørt |
| First-run | Se Empty |

---

## 7. Verification plan

1. Efter fix: `adb shell uiautomator dump` på alle tre FAB-skærme → AC1/AC2.
2. Screenshot efter navnekonventionen (se `review-evidence.md` i denne mappe).
3. Kontrast genmåles med `ui-measure` mod tokens, ikke mod pixels — AC4.
4. Empty state fremkaldes ikke på brugerens enhed. Den skal ses i emulator eller i preview;
   brugerens database indeholder syv programmer og skal ikke tømmes for et screenshot.

---

## 8. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
Opdateret 2026-08-13 efter implementering og review paa enheden. **Ingen aabne ID'er paa denne
skaerm.** Detaljerne staar i `implementation_log.md`; denne tabel er kun status.

| LST-01 | LUKKET | HIGH | FAB uden tilgængeligt navn, 3 skærme | Verificeret. Krævede tre forsøg — se loggen. AC1 var selv forkert formuleret og er rettet ovenfor |
| LST-02 | LUKKET | MEDIUM | Primærhandling uden for tommelzonen | Ejeren accepterede placeringen. Ikke parkeret — lukket med begrundelse i `owner_decisions.md` |
| LST-03 | LUKKET | MEDIUM | Rækkens handling har ingen affordance | "Edit" øverst i ⋮-menuen. Verificeret: navigerer til builderen |
| LST-04 | NOTERET | LOW | Tilbagepil på nav-rod, app-bredt | Ingen — noteret mod gentagelse |
| LST-05 | LUKKET | LOW | INACTIVE sorteredes alfabetisk | Sorterer nu efter senest trænet. Verificeret: PPL/UL Hybrid står først |

---

## Review history

### Runde 1 — 2026-08-13, paa enhed

| ID | Resultat |
| --- | --- |
| LST-01 | FAIL foerste gang, PASS efter tredje forsoeg. Se `implementation_log.md`. Acceptkriteriet var selv forkert og er rettet i AC1 ovenfor |
| LST-03 | PASS — menuen viser Upper/Lower Bench, Edit, Rename, skel, Delete. Edit navigerer til builderen |
| LST-05 | PASS — PPL/UL Hybrid (1mo) staar nu foerst i INACTIVE, de fem uden historik alfabetisk derefter |
| LST-02 | CLOSED af ejeren |
| LST-04 | SKIPPED |

Evidens: `program-list-default-efter-fase1.png`, `program-list-menu-efter-fase1.png`,
`window_dump-efter-fase1.xml`.
