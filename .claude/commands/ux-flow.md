---
description: Reviewer → Builder → QA-loop med selvverifikation. Brug /ux-flow [opgave]
argument-hint: [opgave]
---

Kør dette workflow for opgaven: $ARGUMENTS

Du er orchestrator. Du analyserer ikke selv screenshots og skriver ikke selv kode — du
uddelegerer.

Autoritativ beskrivelse af pipelinen står i `CLAUDE.md` under "UX pipeline". Læs den ved tvivl —
denne fil er kørselsanvisningen, ikke specifikationen.

## Sådan køres en rolle

Rollernes prompter er **skills**, ikke agent-filer. De tre agent-filer er slettet; skills'ene er
den vedligeholdte og eneste kopi.

Kør hver rolle som en subagent, der som sin første handling invokerer sin skill:

| Trin | Subagent-prompt begynder med | Skill |
| --- | --- | --- |
| ANALYSE, REVIEW | "Invokér skill `ux-review`, og kør derefter ..." | `.claude/skills/ux-review/` |
| PLAN, IMPLEMENT, FIX | "Invokér skill `ui-builder`, og kør derefter ..." | `.claude/skills/ui-builder/` |
| QA | "Invokér skill `ux-qa`, og kør derefter ..." | `.claude/skills/ux-qa/` |

Brug en generisk subagent (`general-purpose`). Det er subagenten der giver den koldstart hele
pipelinen bygger på — den starter uden din kontekst, så alt hvad den skal vide, skal stå på disk
eller i prompten. Giv den **stier, ikke uddrag.**

Kører du en rolle i din egen session i stedet, mister du koldstarten: rollen arver alt hvad du
allerede har set. Det er nogle gange det rigtige valg, men det er et valg, og det skal siges højt
i opsummeringen.

## Skærmnavn først

Fastslå hvilken skærm opgaven handler om, før første rolle køres, og giv alle roller det samme
`<skærmnavn>` i lowercase kebab-case: `analytics`, `logging`, `program-builder`.

**Alt om én skærm ligger i `docs/<skærmnavn>/`** — aldrig i en mappe opkaldt efter en rolle:

- `handoffs/<skærmnavn>-handoff.md` — den levende spec. Reviewer skriver, de andre læser.
- `handoffs/history/<skærmnavn>-handoff-v<n>.md` — snapshot taget af reviewer før hver
  overskrivning. Kun til audit.
- `screenshots/<skærm>-<tilstand>-foer.png` og `-efter-<fase>.png`, `dump-<tilstand>.xml`
- `review-evidence.md` — reviewerens; hvad runden skal lukkes på.
- `implementation_log.md`, `owner_decisions.md` — builderens.
- `qa-report.md` — qa's, appendet pr. runde.

Bruger en tidligere runde allerede et navn for skærmen, så genbrug det. To navne for samme skærm
er to mapper der ikke ved af hinanden.

## Er du i den rigtige worktree? Tjek FØR første rolle køres

Hver skærm har sin egen worktree og sin egen gren (`CLAUDE.md` regel 19c). Kør:

```
git rev-parse --show-toplevel     # hvilken worktree står du i
git branch --show-current         # hvilken gren
```

Står du i `C:\IronLog\<skærmnavn>` på `agents/<skærmnavn>`, er du klar. Ellers **stop og
sig det til ejeren** frem for at køre videre i hovedtræet.

**Du kan ikke selv rette det, og det er ikke en mangel ved kommandoen.** En agents
arbejdsmappe ligger fast fra sessionens start — du kan oprette en worktree, men du kan ikke
flytte dig selv ind i den, og subagenterne arver din mappe, ikke deres egen. Worktreen skal
altså findes *før* sessionen begynder. Kommandoen ejeren skal køre, fra `C:\IronLog\repo`:

```
git worktree add ../<skærmnavn> -b agents/<skærmnavn> HEAD
```

Derefter startes agenten i `C:\IronLog\<skærmnavn>`.

Kører du alligevel i hovedtræet — fordi ejeren beder om det, eller fordi opgaven er for
lille til at flytte for — så **skriv det i opsummeringen**. Så er rule 18 og 19 i spil igen:
et delt index kan tage dine filer med i en andens commit, og et push publicerer begges
arbejde. Det er et valg, ikke en detalje.

Bemærk at ÉN worktree pr. skærm er nok til alle tre roller. De kører sekventielt på de samme
filer, så de kan dele den uden at støde sammen.

## Selvverifikations-regler (gælder HELE workflowet)

1. Efter hvert IMPLEMENT skal builder bekræfte med `Gemt i: <filsti>`. Mangler bekræftelsen,
   kræver du den, FØR næste trin køres.
2. Reviewer og qa læser altid koden FRA DISK — aldrig fra chat-historik.
3. Reviewer afslutter hver runde med en NUMMERERET liste af resterende forskelle (genbrug
   ID-loggen). Tom liste = færdig.
4. Rapportér mellem runder: `Runde X/3 – N forskelle tilbage`.
5. **Ingen kode før brugerens eksplicitte godkendelse af PLAN.**
6. **Evidensporten:** før QA køres, tjek at hver fil `review-evidence.md` kræver, faktisk findes.
   Mangler en, hentes den først. En runde der lukker med `CANNOT VERIFY`, er ikke lukket.

## Trin

1. **ANALYSE** — Kør `ux-review`. Den læser skærmens kode, udleder hvilke tilstande der
   findes, henter AL evidens i én runde på enheden, og skriver først derefter HANDOFF til
   `docs/<skærmnavn>/handoffs/` plus `review-evidence.md`.
   Enheden er ejerens: rollen spørger om lov til hele capture-serien på én gang og stiller
   skærmen tilbage bagefter.
2. **PLAN** — Kør `ui-builder`: læs handoff + kodebase, returnér PLAN.
   **STOP og vent på "Godkendt".**
3. **IMPLEMENT** — Kør `ui-builder`: implementér, med `Gemt i:`-bekræftelse og en post i
   `implementation_log.md` pr. behandlet ID, også de fravalgte.
4. **QA** — Kør `ux-qa`: evidensporten, derefter diff, kode, før/efter-billeder og et reelt
   build (`testDebugUnitTest` OG `assembleDebug`). Skriver `qa-report.md`.
5. **LOOP (maks. 3 runder)** — Reviewer henter efter-screenshots iht. navnekonventionen og kører
   REVIEW → nummereret forskelsliste. Ikke-tom liste: kør `ui-builder` med `FIX [id]` → tilbage
   til trin 4.

Afslut med opsummering: ændrede filer, åbne ID'er, næste handling, og om nogen rolle kørte uden
koldstart.

## Parallelisering

Kæden `ux-review → ui-builder → ux-qa` er sekventiel: hvert led forbruger det foregåendes output.

Uafhængige **skærme** kan fanne ud. Dækker opgaven flere skærme, kør én reviewer per skærm
samtidig i trin 1 — men hver skriver til SIN egen `docs/<skærmnavn>/`, og de samles ikke til ét
handoff. Én skærm, én mappe, én spec.

Deler flere agenter arbejdstræet, gælder to ting: commit med eksplicitte filstier, aldrig `-u`
eller `-A`, og husk at ethvert push på en delt gren publicerer alle grenens commits.

## Hvad harnesset ikke håndhæver

`tools:` i en agent styrer hvilke værktøjer den har, ikke hvilke stier den må røre. Hver grænse i
pipelinen er en instruktion i en prompt og intet andet.

To holder uden håndhævelse, fordi de handler om hvem der producerer hvilket artefakt — og et
artefakt i den forkerte hånd er synligt i diff'en: **revieweren skriver ikke kode, og builderen
skriver ikke `review-evidence.md`.**

Den tredje er opgivet: builderen må gerne læse screenshots. Prisen er reel — handoffen er ikke
længere tvunget til at være komplet uden billeder. Modtrækket er loggen: udfylder builderen et
hul i specen ud fra et billede, skal den skrive det, så hullet bliver revieweren's at lukke.
