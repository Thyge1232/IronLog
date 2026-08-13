# Implementeringslog — logskærmens modal sheets

Én post pr. behandlet ID, også for dem der fravælges.

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S1)

- **Handoff-fil:** `docs/modelsheet-loggings/handoffs/modelsheet-loggings-handoff.md` (v1)
- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN (mørkt tema)`
- **Severity:** Major
- **Problem:** Titel, destinationsdato og programnavn lå alle inde i én `verticalScroll`, så de
  scrollede væk sammen med indholdet. Dagnavnene er ikke unikke — "Push" og "Legs" optræder hver
  under tre programmer — så en række uden sin programoverskrift er ikke til at skelne.
- **Ændring:** Headeren flyttet ud af scrollen; listen er nu en `LazyColumn` med `stickyHeader` pr.
  program. Divideren er blevet et `item`, så rækkefølgen er uændret.
- **Fravalgt:** at gøre programnavnet til en del af hver række ("PUSH PULL LEGS · Push"). Det ville
  gentage det samme på hver linje for at løse et problem der kun findes ved scroll, og gøre rækken
  to linjer høj.
- **Genbrug frem for opfindelse:** `CopyHistoryBottomSheet` løste allerede samme problem med
  `stickyHeader` på samme skærm. Mønstret er kopieret derfra, ikke fundet på.
- **Verifikation på enheden:** `sheets-templates-scrollet-moerk-efter-fase1.png` — scrollet til
  femte program viser samtidig "Import from Templates", "Adds the selected day to Fri, Aug 14" og
  den pinnede "FULL BODY" med en række glidende ind under den. AC1, AC2 og AC3 opfyldt.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S3)

- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN`
- **Severity:** Minor
- **Problem:** `Text("Copy from")` stod under titlen "Copy from History" og gentog den kortere.
- **Ændring:** Linjen slettet, afstanden bevaret som `Spacer(20.dp)` — 4 dp top + 16 dp bottom fra
  den gamle padding, så intet andet flytter sig.
- **Verifikation:** `sheets-history-kollapset-moerk-efter-fase1.png` — titlen går direkte til
  "This Week"-headeren.
- **Bemærkning til QA:** UI-dumpet viser IKKE "This Week", selv om den står på skærmen. Pinnede
  sticky headers dukker ikke pålideligt op som tekstnoder i `uiautomator dump`. Læs den på
  billedet; dumpet er ikke bevis for fravær her.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S4)

- **Status:** `IMPLEMENTED — VERIFICERET PÅ ENHEDEN (mørkt tema)`
- **Severity:** Minor i handoffen — **to fejl da den blev målt**, ikke én
- **Problem 1, som specificeret:** `horizontalFadeEdges` er bogstaveligt
  `scrollAwareFadeEdges(canScrollLeft = true, canScrollRight = true)`, så venstre kant fadede ved
  scrollposition 0, hvor der intet er at scrolle til.
- **Problem 2, fundet under målingen:** faden blandede mod `surface`, mens rækkens egen flade er
  `surfaceVariant`. Kanten tonede altså mod en farve der ikke er der.
- **Målt før (ejerens JPG, mørkt):** x=2 `#1A1A1A`, x=25 `#1D1D1D`, x=50 `#1E2D40` (den valgte chip
  vasket ud), x=540 `#262626`. Lyst: x=2 `#FDFDFD` mod x=540 `#F3F4F6`.
- **Målt efter (PNG fra enheden, mørkt):** `#262626` ved x=2, 10, 25, 50, 90 og 540 — ensfarvet.
  Den valgte "Back"-chip måler `#1E3A5F` ved både x=50 og x=90, altså uvasket.
- **Kontrolleret at affordancen ikke forsvandt:** højre kant fader stadig — chip-konturerne dæmpes
  progressivt `#959CA7` → `#8A909A` → `#757A81` → `#64676E` ind mod x=1079.
- **Udstyrsrækken er IKKE ændret.** Den blev probet først: `#FFFFFF` / `#1A1A1A` i begge ender,
  altså ligger den virkelig på `surface`, og dens `surface`-fade er korrekt. Kun muskelrækken var
  forkert.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S5)

- **Status:** `IMPLEMENTED` — dækket af tests, ikke af et billede
- **Severity:** Minor
- **Problem:** Uge-inddelingen læste `LocalDate.now()` inde i `remember(sessions)` og frøs derfor
  for arkets levetid.
- **Ændring:** Udtrukket til `groupSessionsByRecency(sessions, today)` — en ren funktion med
  `today` som parameter, efter samme mønster som `OneRmTrendCalculator` bruger for sin `today`.
  Kaldet er nu `remember(sessions, today)`.
- **Hvad det løser og hvad det ikke gør:** enhver rekomposition efter midnat giver nu rigtig
  inddeling. Det tvinger ikke en rekomposition ved midnat — et ark der ligger helt urørt åbent hen
  over døgnskiftet viser stadig det gamle. Sagt højt frem for at lade "fixed" dække over det.
- **Tests:** fem i `CopyHistoryGroupingTest` — mandagsgrænsen fra begge sider, grænsen mellem
  Last Week og Older, samme session der flytter sektion når `today` gør, rækkefølgen, og tom liste.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
Gemt i: `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryGroupingTest.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S6)

- **Status:** `IMPLEMENTED — VERIFICERET VED AT INTET FLYTTEDE SIG`
- **Severity:** Info
- **Problem:** `tonalElevation` sat tre steder på `Surface`-elementer med eksplicit ikke-`surface`
  farve. M3 lægger kun sit tonale overlay på når farven ER `surface`, så parameteren gjorde intet.
- **Fjernet:** `CopyHistoryBottomSheet` sektionsheader (1 dp) og dagtype-chip (1 dp),
  `QuickExercisePickerSheet` muskelrækkens `Surface` (2 dp).
- **Verifikation, og den er omvendt af de andre:** kriteriet er at tallet IKKE ændrer sig.
  Sektionsbåndet målte `#F3F4F6` før fjernelsen og skal måle det samme efter. Havde det ændret sig,
  var overlayet aktivt og fjernelsen forkert.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`

---

## [2026-08-13] - Implementeret: `modelsheet-loggings` (#S2)

- **Status:** `IMPLEMENTED` — bygget, ikke set på en skærm endnu
- **Severity:** Medium
- **Problem:** Copy from History havde `heightIn(max = 400.dp)` på sin liste og scrollede indeni;
  Templates scrollede hele arket. To modeller på samme skærm, samme gestus.
- **Ejerbeslutning:** **fuldhøjt ark, som Templates.** Fravalgt: den faste rude (som holdt
  datostrimlen synlig bag arket), og at lade de to være bevidst forskellige.
- **Ændring:** `heightIn(max = 400.dp)` fjernet fra `LazyColumn`.
- **Fravalgt i selve implementeringen: `Modifier.weight(1f)`.** Det ville tvinge listen til at tage
  al resterende plads og dermed åbne et halvtomt ark for en løfter med to sessioner i historikken.
  Uden både cap og weight vokser listen med sit indhold op til arkets egen grænse — kort indhold
  giver et kort ark, langt indhold et højt. Det er den adfærd Templates allerede har, hvilket er
  hele pointen med at ensrette dem.
- **Verifikation:** 673 tests grønne, `assembleDebug` SUCCESS. Installeret og set på enheden
  2026-08-13 13:15: arkets titel flyttede fra y=1005 til **y=249**, og alle seks sessioner er
  synlige uden scroll.
- **Bivirkning værd at kende:** ruden skjulte ikke bare rækker, den skjulte **hele "Older"-
  sektionen**, som stod som "aldrig set" i handoffens state-gaps. Den har ligget i koden på
  `:130` hele tiden. En højdegrænse på en liste kan skjule en sektion, ikke bare halen af en.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`

---

## Verifikation for hele runden

- **Build:** `testDebugUnitTest installDebug` SUCCESS. **673 tests, 0 failures, 0 errors**, talt i
  `app/build/test-results/`. `docs/baseline.md` opdateret i samme ombæring.
- **Enheden:** bygget og installeret fra `C:\IronLog\modelsheet-loggings` på
  `agents/modelsheet-loggings`. Ingen skrivninger til ejerens data: arkene blev åbnet og scrollet,
  aldrig bekræftet. En dato-vælger blev åbnet ved et fejltryk og lukket med Cancel.
- **Kun mørkt tema.** Appens `theme_mode` står på `DARK` i dens egen datastore, så `cmd uimode`
  kan ikke længere fremkalde lyst tema — det kunne den i morges. Lyse efter-billeder kræver at
  ejerens temaindstilling ændres, og det er ikke gjort. Se handoffens åbne punkt.
