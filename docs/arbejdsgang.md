# Arbejdsgangen — hvem gør hvad, og hvilken skill

Reglerne står andre steder. Denne fil ejer **rollerne og rækkefølgen**.

**Læserækkefølge:** `docs/START-HER.md` → `CLAUDE.md` → `docs/handoff-husregler.md` → din skill.

---

## 1. To spor

```
SKÆRMSPORET (én skærm, ændrer kode)
   ux-review ─→ ui-builder ─→ ux-qa
        └── ui-measure ──┘        (måler påstande, når som helst)
            run-ironlog           (telefonen, når som helst)

PRODUKTSPORET (hele appen, ændrer ALDRIG kode)
   training-product-review ─→ docs/product-review/
```

Bland dem ikke. Produktsporet er ikke en UX-runde og må ikke blive til én.

---

## 2. Rollerne

| Skill | Skriver kode? | Telefonen? | Leverer |
| --- | --- | --- | --- |
| `ux-review` | Aldrig | Ja | `docs/<skærm>/handoffs/<skærm>-handoff.md` |
| `ui-builder` | **Ja — den eneste** | Nej | Kode + `implementation_log.md` + `owner_decisions.md` |
| `ux-qa` | Aldrig | Læser billeder | Dom pr. acceptkriterie-ID |
| `ui-measure` | Nej | Nej | Et målt tal |
| `run-ironlog` | Nej | Ja | Screenshots, kørende app |
| `training-product-review` | Aldrig | Aldrig | `docs/product-review/<dato>-product-review.md` |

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

**Én opgave = ét worktree = én agent.** Hovedsessionen orkestrerer og bygger ikke selv.

- Træet efter `CLAUDE.md` regel 19c: søskende til `repo\`, gren `agents/<opgave>`, cuttet fra
  `ux/fase-1`, `local.properties` kopieret ind fra `repo\` med det samme.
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
