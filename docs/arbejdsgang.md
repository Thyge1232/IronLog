# Arbejdsgangen — hvem gør hvad, og hvilken skill

Reglerne står andre steder. Denne fil ejer **rollerne og rækkefølgen**.

## 0. Hvem ejer hvad, når to filer er uenige

Fire filer bærer regler, og de gentager hinanden. Det er ikke gratis: `verifyDesign` stod
2026-08-19 betinget i både husreglerne og preamblen og fraværende i `CLAUDE.md`, mens `CLAUDE.md`
og denne fil begge beskrev husreglerne som den strengeste. En agent der kun læste `CLAUDE.md`,
kørte den aldrig. Rettet samme dag: husreglerne peger nu opad frem for at svare selv.

**Rangorden ved konflikt:**

1. `CLAUDE.md` — hårde regler. Vinder altid.
2. `docs/handoff-husregler.md` — hvad en byggerunde skal opfylde.
3. `docs/agent-preamble.md` — hvad enhver agent skal vide fra koldstart.
4. Denne fil — roller og rækkefølge.

**Finder du to filer uenige, så ret den lavere til at pege på den højere frem for at skrive
svaret af.** En kopi mere er en kilde mere der kan drive.

**Læserækkefølge:** `docs/START-HER.md` → `CLAUDE.md` → `docs/handoff-husregler.md` →
`docs/arkitektur/PROJEKTKORT.md` (opslag, ikke regler) → din skill.

---

## 1. To spor

```
SKÆRMSPORET (én skærm, ændrer kode)      — agenter, ét worktree hver
   ux-review ─→ ui-builder ─→ ux-qa
        └── ui-measure ──┘        (måler påstande, når som helst)
            run-ironlog           (telefonen, når som helst)

PRODUKTSPORET (hele appen, ændrer ALDRIG kode)  — ORKESTRATOREN, i repo/
   training-product-review ─→ docs/product-review/
```

Bland dem ikke. Produktsporet er ikke en UX-runde og må ikke blive til én.

**Hovedsessionen er ALTID orkestrator, og orkestratoren ejer `repo/` og produktsporet.**
Ejerens afgørelse 2026-08-19. To ting følger af den, og de er ikke til forhandling:

- **`repo/` er orkestratorens træ.** Agenter arbejder i deres eget worktree og skriver
  aldrig i `repo/`. Integration, merge og commits sker her.
- **Produktreviewet uddelegeres ikke.** Orkestratoren kører det selv, i `repo/`. Det
  blev forsøgt uddelegeret 2026-08-19 og var forkert af to grunde: to agenter døde
  begge ved Fase 0 på en session-grænse uden at levere noget, og sporet har i forvejen
  brug for hele træet, alle ni `owner_decisions.md` og ejerens backup-eksporter — altså
  præcis den kontekst orkestratoren allerede sidder med, og som en koldstartet agent
  skal bygge op forfra.

Skærmsporet uddelegeres derimod altid. Én opgave = ét worktree = én agent.

---

## 2. Rollerne

| Skill | Hvem kører den | Skriver kode? | Telefonen? | Leverer |
| --- | --- | --- | --- | --- |
| `ux-review` | agent, eget træ | Aldrig | Ja | `docs/<skærm>/handoffs/<skærm>-handoff.md` |
| `ui-builder` | agent, eget træ | **Ja — den eneste** | Nej | Kode + `implementation_log.md` + `owner_decisions.md` |
| `ux-qa` | agent, **samme træ som builderen** | Aldrig | Læser billeder | Evidensport + dom pr. acceptkriterie-ID |
| `ui-measure` | hvem der har brug for et tal | Nej | Nej | Et målt tal |
| `run-ironlog` | orkestratoren eller `ux-review` | Nej | Ja | Screenshots, kørende app |
| `training-product-review` | **ORKESTRATOREN, i `repo/`** | Aldrig | Aldrig | `docs/product-review/<dato>-product-review.md` |

Finder et review noget, det vil rette: skriv det som et fund, ikke som en rettelse.
`ux-qa` retter ikke selv — `ui-builder` retter via `FIX [id]`.

---

## 3. Tre fælder

**Mappenavnet er ikke skillens navn.** `.claude/skills/ux-review/SKILL.md` erklærer
`name: ux-auditor`. Mappen er facit for stien, frontmatteren for navnet.

**Skills er scoped til `repo/`.** En agent i `C:\IronLog\<opgave>\` kan få `Unknown skill`. Samme
sker, hvis skillen er ændret efter sessionsstart. **Læs `SKILL.md` fra disk i dit eget træ, og
skriv i rapporten at du gjorde det** — ellers forveksles et stille fallback med at skillen kørte.
Filerne er der: `.claude/` er tracked, så alle seks findes i ethvert træ fra oprettelsen.

**`ui-builder` søger bredt.** Dens punkt 1 beder den finde *alle* handoffs i `docs/` og
implementere dem. **Navngiv den ene handoff den skal bygge, og skriv at de øvrige ikke må røres.**

---

## 4. Når ingen skill passer

Datalag, migration, Gradle, seeding — ingen af de seks dækker det.

1. **Skriv hvilken skill du valgte, og hvilke du gik forbi.**
2. **Skriv handoffen alligevel** — acceptkriterier, fravalg, og de spørgsmål der ikke er byggerens
   at gætte. `ui-builder`s forbud mod at ændre handoffs beskytter *eksisterende* filer; det
   forbyder ikke at oprette en ny til et område, der ingen har.
3. **Husreglerne gælder uændret.**

---

## 5. Orkestrator og agenter

**Én skærmopgave = ét worktree = én agent.** Hovedsessionen er altid orkestrator og bygger
ikke skærmrunder selv.

**Det orkestratoren derimod gør selv, i `repo/`:** produktsporet (afsnit 1), integration,
merge og alle commits, samt de rettelser der ikke hører til nogen skærmrunde — en regelfil,
et script, en forældet statuslinje. `repo/` er dens træ; agenter skriver aldrig i det.

- Træet efter `CLAUDE.md` regel 19c: søskende til `repo\`, gren `agents/<opgave>`, cuttet fra
  `ux/fase-1`, `local.properties` kopieret ind fra `repo\` med det samme. Brug
  `bash tools/new-worktree.sh <slug>` frem for at gøre det i hånden.
- `git worktree list` er facit for hvilke træer der findes.
- **Kun én agent ad gangen må køre `./gradlew`.** Par en byggende agent med en dokumentationsagent.
- **Slet aldrig et træ, du ikke selv har oprettet.**

### Prompten: link til det stående, skriv kun det variable

**Det stående står i `docs/agent-preamble.md`.** Link dertil frem for at skrive det af —
`connectedAndroidTest`, telefonpolitikken, "commit ikke", rækkeviddereglen, `+N` frem for absolutte
testtal, og at `SKILL.md` læses fra disk. Fem prompts skrevet i hånden 2026-08-17 gentog de samme
~35 linjer hver gang, og den ene gang et punkt blev glemt, gik en agent i gang med fremmede
handoffs, indtil den blev standset midtvejs.

**Prompten skal så kun bære fire ting, og ingen af dem kan skrives på forhånd:**

1. **Hvilket træ**, og at agenten bliver i det.
2. **Opgaven** — og for `ui-builder`: hvilken ÉN handoff.
3. **De målinger, der allerede er taget.** Det er den vigtigste og den, der oftest glemmes. Uden
   dem udleder agenten dem forfra, med nye fejl — og bruger en time på det.
4. **Hvad der IKKE må røres**, når opgaven grænser op til en truffet beslutning.

Et fast, forudskrevet flow per opgavetype er derimod ikke svaret: opgaverne ligner ikke hinanden
nok, og en skabelon, der skal udfyldes med fire variable felter, er den samme prompt med flere
trin.

**Efterprøv præmissen før du uddelegerer.** En opgaveseddel er ikke evidens. 2026-08-17 listede en
seddel seks åbne poster og to ubesvarede spørgsmål; fire var afgjort på disk i forvejen.

---

## 6. Hovedbogen — den fejl der kostede mest

**Retter du noget der står som åbent, så flip statuslinjen i SAMME commit.** Se
`docs/agent-preamble.md` regel 9b for målingerne bag.

Kort: fem gange på én dag (2026-08-19) påstod et dokument noget åbent som koden havde lukket.
Statuslinjen skrives af den runde der *finder* problemet og aldrig af den der *løser* det, så
opgørelsen beholder sin dom mens koden går videre. Den næste læser tager opgørelsen, fordi den er
billigere at læse end koden — og en agent sendes efter et spøgelse.

### Orkestratorens egen del

Regel 9 binder agenten der *modtager* en opgaveseddel. Den binder ikke den der *skriver* den, og
begge fejl 2026-08-19 var skriverens:

- Et testtal blev givet videre fra en QA-rapport i stedet for fra `docs/baseline.md`, som ejer
  det. Tallet var tre runder gammelt.
- En agent fik at vide at en rettelse var "i gang" hos en anden agent. Ingen sådan agent fandtes.

**Et tal hentes fra den fil der ejer det. En påstand om en anden agent belægges med
`git worktree list`.**

---

## 7. Værktøj frem for hukommelse

To ting blev gjort i hånden én gang for mange og har nu hvert sit script. Samme princip som
`printTestCount`: kommandoen ejer metoden, så den ikke udledes forfra med nye fejl.

| Kommando | Svarer på | Findes fordi |
| --- | --- | --- |
| `bash tools/open-items.sh` | Hvad er åbent, på tværs af ALLE skærme | "Hvad er der tilbage?" blev besvaret ud fra én mappe, mens `docs/settings/` havde to åbne poster |
| `bash tools/new-worktree.sh <slug>` | Opret et agenttræ korrekt | `git worktree add /c/IronLog/x` lægger mappen i `C:\c\IronLog\x` — git oversætter ikke MSYS-stier i sine egne argumenter. Og `local.properties` skal kopieres ind |
| `docs/arkitektur/PROJEKTKORT.md` | Hvor ligger feature X, og hvad hænger den sammen med | "Find LOG-skærmens ViewModel" kostede et sweep over 161 kildefiler. Kortet svarer med sti, afhængigheder og testklasser. Det er **ikke** en regelfil — det er et opslagsværk, og koden vinder ved uenighed |

`open-items.sh` printer **kandidater, ikke fakta.** Den kan ikke skelne en gyldig statuslinje fra
en forældet — det er præcis dét regel 6 findes for at forhindre i at opstå.

---

## 8. Skills ligger i projektet

Alle seks ligger i `.claude/skills/` og er **sporet i git**, så de følger med til ethvert
worktree fra oprettelsen. De skal ikke flyttes eller kopieres.

Får du `Unknown skill`, er det ikke fordi filen mangler: skills registreres ved sessionsstart og
er scoped til `repo/`. Læs `SKILL.md` fra disk i dit eget træ og skriv i rapporten at du gjorde
det. Begge agenter 2026-08-19 ramte det, brugte fallbacken og rapporterede den — det virker.

De globale skills under `C:\Users\thyge\.claude\skills\` (`critique`, `impeccable`,
`ui-ux-critique`) hører **ikke** til her. De er skrevet til websider, ikke til Compose, og de to
sidste konkurrerer direkte med `ux-review` — hvis målte fortrin er at et frihånds-review gav
~13 fund hvoraf 3 overlevede kontakten med koden. Brug `ux-review`.
