# QA-rapport — Modal sheets, Program Builder

## [2026-08-13] — Runde 1, QA ALL mod handoff v4 (base `c0d13b7` → `4cd61b3`)

**Samlet: PARTIAL.** Fire af seks ID'er er helt lukket på egne målinger. AC3 er delvist
opfyldt, AC2 og AC6 har hver en halvdel uden evidens, og evidensporten kan ikke køres som
foreskrevet fordi `review-evidence.md` ikke findes for denne skærm.

**Build: PASS, reelt kørt.** `./gradlew testDebugUnitTest --rerun-tasks` og `assembleDebug`
begge `BUILD SUCCESSFUL`, exit 0. Talt i `app/build/test-results/testDebugUnitTest/*.xml`:
42 filer, **668 tests, 0 failures, 0 skipped**. `docs/baseline.md` står på 668 — konsistent,
og runden ændrer ingen tests.

---

### Evidensporten

`docs/modelsheet-program-builder/review-evidence.md` **findes ikke.** Alle seks øvrige
skærmmapper har filen. Handoffens `## Evidens`-afsnit er brugt som substitut, men det er ikke
det samme: revieweren har ikke skrevet de eksakte krævede filnavne ned, så der findes ingen
liste at holde runden op imod. Efter skillens egen regel er en runde uden gennemført
evidensport ikke lukket.

Der findes heller **ingen `dump-<tilstand>.xml`** for denne skærm, mens `analytics`, `logging`
og `ai-studio` alle har dem. AC1 er et bounds-kriterium, og handoffens tal (y=2137-2183,
y=2133-2188) stammer fra et `uiautomator dump` der ikke er gemt. De kan derfor ikke
efterprøves fra disk. Jeg har erstattet dem med pixelmålinger på optagelserne — se AC1.

De tolv før- og ti efter-optagelser findes alle. **Temaet er kontrolleret i pixels på hver
enkelt**, ikke på filnavnet: alle `-lys-` har `#FFFFFF` som hyppigste farve i den nederste 60 %
(41-82 %), alle `-moerk-` har `#1A1A1A` (41-82 %). Lys/mørk-parrene har identiske pixeltællinger
pr. farverolle, så de viser samme tilstand. Førstepassets navnefejl er ikke gentaget.

Handoffens Evidens-afsnit siger "fem ark i lyst, ét i mørkt". På disk ligger fem i hvert tema.
Afsnittet underrapporterer sin egen evidens.

---

### Pr. ID

#### MS-01 / AC1 — PASS, begge temaer

`skipPartiallyExpanded = true` sat på alle tre ark med fodrække:
`MuscleTargetEditorSheet.kt:105`, `CustomProgressionBottomSheet.kt:154`,
`ProgramBuilderScreen.kt:2073`. Læst fra disk.

Målt selvstændigt på optagelserne, primærknappens fyldfarve (`#2563EB` lys / `#3B82F6` mørk):

| Ark | Lys | Mørk | Skærmhøjde |
| --- | --- | --- | --- |
| Edit Training Block | y=2094-2225, x=556-1024 | identisk | 2400 |
| Configure Volume | forekommer til og med y=2225 | identisk | 2400 |
| Custom Progression | forekommer til og med y=2225 | identisk | 2400 |

Fodrækken er inde på skærmen i alle seks optagelser. Visuelt bekræftet: Configure Volume viser
`CANCEL` og `SAVE ALL`, Custom Progression viser `CANCEL` og `APPLY STRATEGY`.

#### MS-02 / AC2 — PASS på første led i begge temaer, CANNOT VERIFY på andet led

Målt på `configurevolume-{lys,moerk}-efter-runde1.png`, muskelnavnets yderste glyf mod arkfladen:

| Række | Lys | Mørk |
| --- | --- | --- |
| CHEST (hel) | 17,74:1 | 15,81:1 |
| TRICEPS (sidste hele) | 17,74:1 | 15,81:1 |
| QUADS (afklippet) | 2,75:1 | 3,88:1 |

Mine tal for QUADS afviger fra handoffens 2,41:1 / 3,37:1. Forskellen er hvor i den afklippede
række der måles — retningen og konklusionen er den samme.

**Builderens egen åbne bekymring er hermed lukket.** Loggen skriver at `fadeHeight = 32.dp` var
et gæt der skulle måles mod en rækkehøjde på 54px. Målt: fadet når op i `WEEKLY`-labelen over
QUADS (10,31 → 7,42:1 lyst, 6,86 → 5,76:1 mørkt) og stopper der. Den sidste HELE række er
urørt, og intet dæmpet element falder under 4,5:1 undtagen den afklippede række selv. 32dp
holder på måling.

**Andet led er ikke verificeret.** AC2 kræver at markeringen forsvinder når listen er rullet til
bunds. Koden binder `canScrollDown = listState.canScrollForward`, hvilket er rigtigt ved
konstruktion, men tilstanden er hverken fotograferet eller dumpet. Det er en tilstand ejeren
trivielt kan fremkalde, så den er ikke undtaget som umålelig — der mangler ét screenshot.

#### MS-03 / AC3 — PARTIAL

Første led er opfyldt der hvor det er målt: `IronLogTertiaryButton(text = …)` findes
(`IronLogButtons.kt:209-244`) med samme opskrift som den primære — `uppercase(Locale.ENGLISH)`,
labelLarge, Bold, 0,5sp, autoSize med gulv på 11sp. To kaldsteder bruger den:
`MuscleTargetEditorSheet.kt:347` og `ProgramBuilderScreen.kt:2260`. Configure Volume rendrer
`CANCEL` ved siden af `SAVE ALL`, bekræftet visuelt i begge temaer.

**Andet led er ikke opfyldt.** `CustomProgressionBottomSheet.kt:390-397` staver stadig selv:
slot-varianten med `Text("CANCEL", fontWeight = FontWeight.Bold)`. Det er en ren label, altså
præcis den brug handoffen henviser til overloaden — og det er ét af rundens egne seks ark.
Følgen er målbar, ikke kun principiel: temaets `labelLarge` sætter ingen `letterSpacing`, så
knappen rendrer på 0sp sporing ved siden af `APPLY STRATEGY` på 0,5sp, og den har hverken
`maxLines = 1`, `softWrap = false` eller autoSize — det forsvar `IronLogButtons.kt:135-144`
beskriver som nødvendigt netop for `APPLY STRATEGY`.

Loggens MS-03-post nævner ikke dette kaldsted. Den er ærlig om at kun to blev flyttet; det er
handoffens statustabel der markerer MS-03 `LUKKET`.

Uden for rundens seks ark findes samme defekt i sætningsform i loggens noteark
(`WorkoutSessionComponents.kt:1244` `Text("Cancel")` og `:1287` `Text("Close")`, begge over for
en versaliseret primær) og i `AiExportScreen.kt:534`. AC3 er formuleret om "enhver fodrække",
så det er værd at vide — men det er andre skærmes runder, ikke denne.

#### MS-04 / AC4 — PASS, begge temaer, intet fund

Målt selvstændigt på `customprog-{lys,moerk}-efter-runde1.png`, tre chips i Backoff Intensity
inkl. den yderste under fadens kant:

| Chip | Lys | Mørk |
| --- | --- | --- |
| `-25%` | 10,31:1 | 6,86:1 |
| `-20%` | 10,31:1 | 6,86:1 |
| `-10%` (yderst) | 10,31:1 | 6,86:1 |

Identisk på tværs af alle tre. Handoffens tal reproduceret nøjagtigt. Ingen dæmpning af den
yderste chips glyffer.

#### MS-05 / AC5 — PASS, begge temaer, intet fund

`#92400E` findes på det lyse Planned Volume-billede og `#FBBF24` på det mørke, begge 9688 pixels
i nøjagtigt samme boks (y=1831-2003, x=57-972) — altså samme element, to temaer. Kontrast mod
arkfladen: **7,09:1** lyst, **10,43:1** mørkt. Kontrolreferencen holder også: `#FBBF24` på hvid
ville måle 1,67:1, så det tema-bevidste token er det der redder kriteriet.

Domænets skærpede krav er relevant her, fordi `Under -29%` er et tal der læses under genskin:
7,09:1 klarer også **≥ 7:1**, men kun lige. Statussen bæres desuden af advarselsikon plus ord,
ikke af farve alene.

#### MS-06 / AC6 — PASS på enhedsleddet, CANNOT VERIFY på skærmlæserleddet

Før/efter-parret viser `OFF` → `ON` på rækken, intet ark åbnet, og topbaren skifter fra
`Editing` til `Editing · Saved 13:36` — altså kørte `triggerAutoSave()` som forventet. Afprøvet
på det inaktive `5x5 Strength`, ikke på ejerens aktive program. Det er den rigtige rækkefølge
efter regel 20, og det skal stå som en tilvalgt beslutning, ikke som en mangel.

Koden: `Role.Switch` og `toggleableState` sættes på kaldstedets `modifier`
(`ProgramBuilderScreen.kt:684-691`). Kontrolleret at `IronLogSettingRow` lægger den videregivne
modifier FØR sin egen `.clickable`, så rollen ikke overskrives, og at `clickable` selv fletter
efterkommerne. Ingen af de fire navigerende rækker har fået semantik de ikke skal have.

**Skærmlæseren er ikke hørt.** Handoffen skriver det selv. Kriteriets andet led er dermed uden
evidens.

**RISK, ikke FAIL:** `onToggleAutoSync` (`ProgramBuilderViewModel.kt:477-480`) kalder ikke
`pushUndo()`, i modsætning til `onCellTapped` lige over. Et fejltryk på rækken skifter altså
indstillingen, skriver med det samme og kan ikke fortrydes. Det er ejerens egen afgørelse
("Nej fjern arket") og prisen står både i handoffen og i loggen — men det er en destruktiv
handling uden sikkerhedsnet, og det bør stå i rapporten og ikke kun i en begrundelse.

---

### Regressioner og efterladenskaber

Ingen regressioner fundet.

- `showAutoSyncSheet`, `onAutoSyncEditClick`, `onAutoSyncDismiss` og `AutoSyncSettingsSheet` er
  grepped i hele træet: nul referencer tilbage, heller ikke i tests. `import Switch` fjernet.
  Ingen død kode efterladt.
- Ingen nye hex-værdier, ingen nye hues. `scrollAwareFadeEdgesVertical` tager sin farve som
  parameter og får `MaterialTheme.colorScheme.surface`, hvilket er præcis arkets
  `containerColor` (`MuscleTargetEditorSheet.kt:153`).
- Ingen nye formaterede tal eller datoer, så regel 28 er ikke i spil. Ingen nye
  `Dispatchers.*`. Ingen ny netværksafhængighed.
- Monospace-datasproget, ADD SET, hviletimer og overflow er urørt af diff'en.

**Én stale kommentar:** `ProgramBuilderScreen.kt:2071-2073` begrunder den delvise åbning med
"Sheets that only close (Planned Volume, Auto-Update) keep the partial state". Auto-Update-arket
blev slettet i samme runde, så kommentaren henviser til noget der ikke findes.

**MS-01's "afgør det bevidst" har intet spor på gerningsstedet.** `PlannedVolumeSheet`
(`ProgramBuilderScreen.kt:2597-2607`) sender ingen `sheetState` og bærer ingen kommentar. Loggen
og commit-beskeden siger at defaulten nu står der bevidst; koden ser ud præcis som før. Den
næste der læser filen kan ikke se forskel på et valg og en forglemmelse, hvilket er hele det
kriteriet bad om.

---

### Nyt fund uden for ID-scope — ikke en regression

**Planned Volume klipper sin nederste række under systemets navigationslinje, og i lyst tema er
den reelt usynlig.** Målt på samme pixelbånd (y=2335-2372) i den afklippede `Biceps`-række mod
de hele rækker over:

| Række | Lys | Mørk |
| --- | --- | --- |
| Calves / Core (hele) | 17,74:1 | 15,81:1 |
| Biceps (afklippet, under navigationslinjen) | **1,22:1** | 15,81:1 |

`PlannedVolumeSheet` har ingen `navigationBarsPadding()`, mens to andre ark i samme fil har
(`:1887`, `:2255`). **Dette er ikke indført af runden** — før-optagelserne måler nøjagtigt det
samme, 1,22:1 og 15,81:1. Men MS-01 traf udtrykkeligt beslutningen om at beholde den delvise
åbning netop her, og bunden af arket i den tilstand blev aldrig målt. Det er også præcis den
skade MS-02 er skrevet om — et umarkeret snit — bare i det ark der ikke fik rettelsen, og med to
temaer der opfører sig helt forskelligt i samme pixelbånd.

Det er reviewerens at åbne som ID, ikke builderens at rette på eget initiativ.

---

### Commit-hygiejne

Fire commits, `4c320c5`, `e8e82b7`, `43ea657`, `4cd61b3`, alle på `agents/modelsheet-program-builder`
i eget arbejdstræ. Ingen af dem indeholder fremmede filer — kun rundens egen kildekode, handoff,
log og optagelser. Regel 18's hazard er ikke ramt.

To commit-beskeder bærer forbehold ("MS-01 is NOT yet verified on the device", "fadeHeight is
32dp by guess"). På en delt gren ville det være regel 19's problem; her er grenen agentens egen,
og begge forbehold er lukket af `4cd61b3` inden runden blev afsluttet. Noteret, ikke et fund.

**`owner_decisions.md` mangler for denne skærm.** De fem øvrige skærmmapper har filen. MS-06 er
en eksplicit ejerbeslutning med en reel adfærdsændring, og den ligger kun i
`implementation_log.md`.

---

### Logærlighed

Loggen holder mod diff'en. Den påstår intet der ikke er implementeret, markerer intet `VERIFIED`
uden evidensfil, og den er ærlig om to fund der ikke overlevede måling (MS-04, MS-05) og om egne
fejl i førstepasset. Linjenumrene i MS-01-posten (`:100`, `:153`, `:2068`) er tre til fem linjer
forældede efter senere redigeringer; det er kosmetisk.

Det den ikke nævner, er Custom Progressions fodrække under MS-03. Se punkt 2 nedenfor.

---

### Forskelsliste — Runde 1/3, 4 forskelle tilbage

1. **`review-evidence.md` mangler for skærmen.** Revieweren skriver den, med de eksakte filnavne
   runden skal lukkes på. Uden den kan evidensporten ikke køres. Reviewerens.
2. **AC3: flyt `CustomProgressionBottomSheet.kt:390-397` til `IronLogTertiaryButton(text = "Cancel", …)`.**
   Det er en label, ikke slot-indhold, og den rendrer i dag på 0sp sporing uden autoSize ved
   siden af en primær på 0,5sp. Builderens.
3. **AC2: én optagelse af Configure Volumes muskelliste rullet til bunds**, så det kan vises at
   markeringen forsvinder. Ét tema er nok til dette led. Reviewerens (enheden er reviewerens).
4. **MS-01: skriv beslutningen om `PlannedVolumeSheet` ind på gerningsstedet**, og ret
   `ProgramBuilderScreen.kt:2071-2073` som stadig nævner det slettede Auto-Update-ark.
   Builderens.

Uden for listen, til reviewerens næste handoff frem for til denne runde: Planned Volumes snit
under navigationslinjen (1,22:1 i lyst), samt de manglende `dump-*.xml` og `owner_decisions.md`
for skærmen.

### Tabel

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| MS-01 / AC1 | PASS | — | Fodrækken inde på skærmen i alle tre ark, begge temaer | Ingen |
| MS-01 (dokumentation) | FAIL | Minor | Beslutningen om Planned Volumes delvise åbning findes ikke i koden; kommentaren nævner et slettet ark | Forskel 4 |
| MS-02 / AC2 | PASS / CANNOT VERIFY | Minor | Markeringen er målt i begge temaer; "forsvinder ved bund" er ikke fotograferet | Forskel 3 |
| MS-03 / AC3 | FAIL | Major | Custom Progressions fodrække staver stadig selv gennem slot-varianten | Forskel 2 |
| MS-04 / AC4 | PASS | — | Intet fund. 10,31:1 lyst, 6,86:1 mørkt på alle tre chips | Ingen |
| MS-05 / AC5 | PASS | — | Intet fund. 7,09:1 lyst, 10,43:1 mørkt | Ingen |
| MS-06 / AC6 | PASS / CANNOT VERIFY | Minor | Skiftet virker og gemmer; TalkBack er ikke hørt | Ejeren afgør om TalkBack skal afprøves |
| MS-06 (risiko) | RISK | Major | Rækken skriver på ét tryk uden undo (`pushUndo` kaldes ikke) | Ejerbeslutning — noteret, ingen handling |
| Evidensport | FAIL | Major | `review-evidence.md` findes ikke for skærmen | Forskel 1 |
| Build | PASS | — | 668 tests, 0 failures, `assembleDebug` OK | Ingen |
| Nyt (uden for scope) | — | Major | Planned Volume klipper under navigationslinjen, 1,22:1 i lyst. Ikke en regression | Nyt ID i næste handoff |

---

## [2026-08-19] — Efterprøvning af Runde 1's forskelsliste

Ikke en ny QA-runde. Tre af fire forskelle var lukket i koden uden at statuslinjen fulgte med.
**Dommene ovenfor står uændret** — de forklarer hvorfor hvert ID blev åbnet.

| Forskel | Status | Søgningen, ikke konklusionen |
| --- | --- | --- |
| 1 — `review-evidence.md` mangler | `[LUKKET 2026-08-19 — skrevet i e322840]` | `git show --stat e322840` → `docs/modelsheet-program-builder/review-evidence.md`, 310 linjer nye. Evidensporten kan køres |
| 2 — AC3: fodrækken staver selv | `[LUKKET 2026-08-19 — gennem text-overloadet]` | `IronLogButtons.kt:203` erklærer `IronLogTertiaryButton(text: String, …)`; `CustomProgressionBottomSheet.kt:392` sender `text = "Cancel"` frem for slot-indhold. Primæren ved siden af er `text = "Apply Strategy"` |
| 3 — AC2: Configure Volumes liste rullet til bunds | `[ÅBEN]` | Uændret. Kræver enheden, og enheden er reviewerens |
| 4 — MS-01: beslutningen på gerningsstedet + slettet ark citeret | `[LUKKET 2026-08-19 — begge halvdele]` | `ProgramBuilderScreen.kt:2676-2678` bærer nu beslutningen i `PlannedVolumeSheet` selv (`skipPartiallyExpanded = false`, begrundet). `git show e322840 -- ProgramBuilderScreen.kt` viser Auto-Update-referencen rettet på `:2140` |

**Én forskel tilbage, plus ét evidenskrav fra den nye `review-evidence.md`:**
`dump-autosyncrow-efter-tryk-runde3.xml` til AC6 led 2. Skærmen har fortsat nul `dump-*.xml`
— efterprøvet med `ls docs/modelsheet-program-builder/`. Begge kræver enheden.

---

## [2026-08-21] — Efterprøvning af de to punkter afsnittet ovenfor kaldte åbne

Ikke en ny QA-runde. Afsnittet fra 2026-08-19 lod ét punkt stå som `[ÅBEN]` og navngav ét
manglende evidenskrav, begge med *"kræver enheden"*. **Begge er lukket, og de var det allerede
da afsnittet blev skrevet.** Samme fejlform som afsnittet ovenfor selv dokumenterer, én omgang
mere — og denne gang i den efterprøvning der skulle have fanget den.

| Punkt | Status | Søgningen, ikke konklusionen |
| --- | --- | --- |
| 3 — AC2: Configure Volumes rullet til bunds | `[LUKKET 2026-08-21 — begge temaer optaget]` | `ls docs/modelsheet-program-builder/screenshots/` viser `…-configurevolume-lys-bund-efter-runde2.png` og `…-moerk-bund-efter-runde2.png`. `review-evidence.md:27` fører dem til `5757a56` |
| Evidenskrav — `dump-autosyncrow-efter-tryk-runde3.xml` | `[LUKKET 2026-08-21 — filen findes og er tracked]` | `git ls-files docs/modelsheet-program-builder/ \| grep -i dump` → ét hit. 44.216 bytes ægte hierarki-XML. `review-evidence.md:124`s *"der findes ingen dump-*.xml for denne skærm overhovedet"* er dermed forældet |

### Det egentlige fund: AC6 led 2 kan ikke opfyldes som skrevet

Kriteriet kræver `class="android.widget.Switch"` i dumpet. **Den klasse findes ikke i filen og
vil aldrig komme til det** — Compose eksporterer ikke View-systemets widget-klasser i
accessibility-træet. Målt: `grep -o 'class="android.widget.Switch"'` på dumpet giver nul hits.

**Hensigten er derimod opfyldt.** Præcis én knude bærer
`checkable="true" checked="true" clickable="true"` på `bounds="[88,726][992,858]"`, og
tekstknuden `"Auto-update weights"` (`[166,769][547,815]`) ligger inden i den — altså er
kontakten både tilstandsbærende og klikbar, og labelen hører til den.

**Det er reviewerens AC at omskrive, ikke en manglende optagelse.** Et acceptkriterium skrevet
mod View-systemet kan ikke lukkes af en Compose-skærm uanset hvor mange dumps der hentes, og en
runde der jagter optagelsen, jagter noget der ikke findes. Skærmen har ikke brug for enheden
igen; den har brug for et kriterium der beskriver Compose.

**Skærmen har dermed nul punkter der kræver enheden.**

---

## [2026-08-24] — Ejerens afslutning

Ikke en ny QA-runde. Ejeren lukkede skærmens sidste punkt på beslutning: **AC6 led 2's
hensigt anses for opfyldt.** Kriteriet var skrevet mod View-systemet (`class="android.widget.
Switch"` eksisterer ikke i Compose's accessibility-træ) — det er et kriterium der skal
omskrives af reviewer, ikke en manglende optagelse — og hensigten er dokumenteret i
efterprøvningen ovenfor: præcis én knude bærer `checkable="true" checked="true"
clickable="true"` på `[88,726][992,858]`, og tekstknuden "Auto-update weights" ligger inden i
den. **Skærmen har nul åbne punkter. `[LUKKET 2026-08-24 — ejerens beslutning]`**
