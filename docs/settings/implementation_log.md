# Settings — implementeringslog

Én post pr. behandlet ID, også for dem der fravælges. Builderens fil.

---

## Runde 1 — 2026-08-13

Spec: `handoffs/settings-handoff.md` v2. Én produktionsfil ændret:
`app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`.

**Gemt i:** `app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt`

### S3 + S1 (Theme, Default rest) — klikket flyttet fra pickeren til rækken

`expanded` er hejst op til kaldstedet; `ValuePicker` og `ThemePicker` tager nu `expanded` og
`onDismiss` som parametre og ejer ikke længere et klik. Rækken får `onClick`.

Det lukker begge ID'er med samme ændring, og S1 uden en eneste semantik-modifier: når
klikket sidder på rækken, ligger labelen inde i den klikbare nodes undertræ. Det er præcis
den struktur `Backup & Restore` allerede havde, og som er grunden til at den række virker.

Målt i `dump-efter-runde1.xml`:

| | Før | Efter |
| --- | --- | --- |
| Theme, klikbar bredde | 214 px (77,8 dp) | 904 px (328,7 dp) |
| Default rest, klikbar bredde | 213 px (77,5 dp) | 904 px (328,7 dp) |
| "Theme" i kontrollens undertræ | nej, søskende | ja |
| "Default rest" i kontrollens undertræ | nej, søskende | ja |

Caretens `contentDescription = "Change"` er fjernet. Den var et navn fordi caret'en var
kontrollen; nu er rækken kontrollen, og caret'en er dekoration.

### S1 (kontakten) — navn sat direkte på Switch

`Modifier.semantics { contentDescription = "Duck music when rest ends" }`. Kunne ikke løses
som de to andre: rækken skal ikke være klikbar (ejerens afgørelse), så labelen kan ikke
bringes ind i kontrollens undertræ ved at flytte klikket.

**Hvad målingen viser, og hvad den ikke viser.** Før havde kontaktens undertræ ingen tekst
overhovedet. Efter bærer en node inde i kontakten navnet:

```
CLICK CHECK t='' d='' [849,821][992,953]
    t='' d='Duck music when rest ends' [849,843][992,931]
```

Bemærk at teksten sidder på et BARN af den afkrydselige node, ikke på noden selv — `Switch`
lægger sin `toggleable` uden om den modifier kaldstedet sender ind, så min semantik havner
indeni. AC1 v2 er formuleret som "bærer selv et content-desc", og det gør den strengt taget
ikke. Den er opfyldt efter kriteriets egen målestok — navnet er inde i kontrollen og ikke
en søskende — men bogstaven halter, og det står her frem for at blive glattet ud.

**Dette er verificeret i tilgængelighedstræet, ikke med TalkBacks stemme.** Samme
begrænsning som ai-studios A17. Vil man vide hvad der faktisk bliver læst op, kræver det
TalkBack slået til på ejerens telefon, og det er ikke gjort.

`checkable=true` og `checked` overlevede (AC2).

### S2 — ikonet følger tilstanden

`when (state.themeMode)` → `BrightnessAuto` / `LightMode` / `DarkMode`. Efterprøvet at alle
tre findes i `material-icons-extended` 1.7.8's kildejar før de blev brugt.

Tre screenshots, ét per tilstand: `settings-tema-{system,light,dark}-efter-runde1.png`.

### S4 — About-rækken bruger nu IronLogSettingRow

Med `Icons.Default.Info`. Målt: "IronLog" begynder ved x=166 px (var 88), altså samme kant
som de fire andre labels. Rækkehøjden er 48 dp (var ca. 33).

### Ikke i specen — højrekanten rettede sig selv, og det blev målt bagefter

Pickerens `padding(horizontal = 12.dp)` sad der for at give det klikbare pill-område luft.
Da klikket flyttede, forsvandt polstringen med det, og caret'en rykkede 12 dp mod højre.

Det viste sig at lukke en skævhed ingen havde skrevet op: caret'en og chevronen sluttede
ikke samme sted. Målt på pixels i før- og efter-billedet, krydstjekket mod dumpet, hvor
"Dark"-tekstens højre kant flyttede 898 → 931 px:

| | Caret højre kant | Chevron højre kant | Forskel |
| --- | --- | --- | --- |
| Før | x=942 | x=973 | 31 px = 11,3 dp |
| Efter | x=975 | x=973 | 2 px = 0,7 dp |

De 2 px er antialiasing på to forskellige glyffer, ikke en rest af fejlen.

Det er en bivirkning, ikke en beslutning — den er logget her fordi den ikke stod i specen,
og fordi den ellers ville dukke op som en uforklaret forskel i næste rundes review.

### Test

Ingen nye tests. Ingen af de fire ændringer rører `SettingsViewModel`, og der findes
fortsat ingen `SettingsViewModelTest` — hullet står i handoffens §4.

`./gradlew testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL**, 668 tests, 0 fejl.
`docs/baseline.md` er uændret, hvilket er korrekt: tallet er ikke flyttet.

### Ét værktøjsproblem, ikke et kodeproblem

Den nye worktree kunne ikke bygge: `SDK location not found`. `ANDROID_HOME` findes på
User-scope, men var ikke arvet ind i sessionens skaller, og `local.properties` er
gitignoreret og følger derfor ikke med en `git worktree add`. Løst ved at kopiere
`repo/local.properties` ind.

Det er anden worktree i træk hvor det sker. Det hører hjemme i CLAUDE.md's regel 19c, som
lister to omkostninger ved en ny worktree og ikke denne — men den fil er ejerens at ændre,
og den ændring er ikke lavet her.
