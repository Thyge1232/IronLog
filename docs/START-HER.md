# Start her — læs før du rører noget

Skrevet 2026-08-13. Denne fil findes fordi projektet flyttede samme dag, og fordi
enhver agent starter uden samtalens kontekst. Alt der kun blev sagt, findes ikke.

---

## 1. Hvor du er

Projektet ligger nu på `C:\IronLog\`. Det lå indtil 2026-08-13 under
`C:\Users\thyge\OneDrive\Skrivebord\123\IronLog`. **Den gamle sti findes ikke mere.**
Har du en instruks, et script eller en note der peger derhen, er den forældet — ret den
frem for at genskabe mappen.

```
C:\IronLog\
    repo\                         <- hovedtræet. Gren: ux/fase-1. Integration + ejeren.
    analytics\                    <- gren: agents/analytics
    program-builder\              <- gren: agents/program-builder
    ai-studio\                    <- gren: agents/ai-studio
    modelsheet-loggings\          <- gren: agents/modelsheet-loggings
    modelsheet-program-builder\   <- gren: agents/modelsheet-program-builder
    settings\                     <- gren: agents/settings
```

Alle syv er rigtige git-worktrees af samme repo. **`git worktree list` er facit, ikke denne
liste** — den er blevet forældet én gang allerede, og en agent der stoler på den frem for på
kommandoen, leder efter en mappe der ikke findes.

`projekt-visibility-check\` stod her indtil 2026-08-13 og findes ikke mere. Dens brugbare
halvdel — fire skærme der lukker åbne paneler ved scroll — blev skrevet af på toppen som
`8d51f5c` frem for merget, fordi grenen var 193 commits bagud og kaldte en viewmodel-metode
der siden var slettet. Grenen er væk fra origin; commit'en er bevaret som tagget
`arkiv/projekt-visibility-check`.

## 2. Arbejd i DIN worktree, ikke i `repo\`

Det er hele pointen med opsætningen, og den er ikke kosmetisk.

Indtil 2026-08-13 kørte alle agenter i ét arbejdstræ. Det gik galt to gange på én time,
i hver sin retning: en agents `git commit` tog en andens filer med, fordi et arbejdstræ
har **ét index** — og et `git push` publicerede en andens commits, fordi det har **én
gren**. Begge agenter fulgte reglerne i CLAUDE.md korrekt. Reglerne var ikke nok, fordi
problemet ikke var disciplin men delt tilstand.

Din worktree har sit eget index og sin egen gren. Så længe du bliver i den, kan du ikke
komme til at committe eller publicere en andens arbejde.

**Find din:** `git worktree list`, og gå til den der matcher din opgave. Er der ingen,
så spørg ejeren frem for at arbejde i `repo\`.

## 3. Regler du ikke kan gætte dig til

`CLAUDE.md` i roden af din worktree er autoritativ og skal læses. Den følger med
checkouten, så den er der allerede. Fire ting derfra er værd at fremhæve, fordi de hver
især har kostet noget rigtigt:

- **Kør ALDRIG `connectedAndroidTest`.** Den afinstallerer appen bagefter og slettede
  ejerens fulde træningshistorik 2026-08-12 — 7.799 sæt tilbage til 2024. Regel 3b.
- **Rør ikke telefonen uden at spørge.** Den er ejerens fysiske enhed med rigtige data.
  Capture er læsning og er ok; tryk, scroll og navigation er ikke.
- **Kør både `testDebugUnitTest` og `assembleDebug`** efter enhver ændring i
  produktionskode. Unit-tests kompilerer kun `test`-kildesættet og beviser intet om
  ressourcer, manifest eller pakning.
- **Kør ikke to `./gradlew` samtidig på maskinen.** Separate worktrees fjerner
  cache-kollisionen, men ikke at tolv kerner skal deles. Tre samtidige builds er loftet
  her.

## 4. Efter et træk fra en anden agent

Grenene divergerer med vilje. Det er en fordel lige indtil de skal samles igen.

Merges tilbage til `ux/fase-1` sker i `repo\`, og **inspicér diffen før du stoler på
den** — CLAUDE.md regel 2 findes fordi en skødesløs merge her engang slettede en hel
værktøjsmappe uden at nogen opdagede det før længe efter.

## 5. Hvad der er i gang lige nu

| Skærm | Status |
| --- | --- |
| `ai-studio` | Runde 1 implementeret, alle 11 ID'er lukket. Mangler måling på efter-screenshots af A3 og A6, og kontrastmåling af den nye deaktiverede chip. Se `docs/ai-studio/`. |
| `analytics` | Se `docs/analytics/`. |
| `program-builder` | Se `docs/program-builder/` — flyttet fra `docs/screens/` 2026-08-13. |
| `create-exercise`, `exercise-library`, `logging` | Handoffs findes, se de respektive mapper. |

**Alle skærmmapper hedder nu det samme:** `docs/<skærmnavn>/` i lowercase kebab-case.
`docs/screens/` findes ikke mere. Peger noget på den, er det forældet.

## 6. Én ting der ikke er løst

Captures i `docs/*/screenshots/` er PNG, men flere af dem er **konverteret fra JPG**, og
en konvertering gendanner ikke det JPEG smed væk. Det er efterprøvet: fire punkter probet
i både den gamle JPG og den nye PNG gav identiske værdier.

Skal du måle pixels, så hent nye med `adb exec-out screencap -p` direkte fra enheden — og
spørg ejeren først, jf. punkt 3. En konverteret fil ser ud som om kravet er opfyldt uden
at være det.
