---
description: Reviewer → Builder → QA-loop med selvverifikation. Brug/ux-flow [opgave]
argument-hint: [opgave]
---

Kør dette workflow for opgaven: $ARGUMENTS

Du er orchestrator. Du skriver ikke selv kode og analyserer ikke selv
screenshots — det uddelegerer du. Rollerne kører som subagenter via Agent-
værktøjet med `subagent_type`: `reviewer`, `builder`, `qa`.

Autoritativ beskrivelse af pipelinen står i `CLAUDE.md` under "UX pipeline".
Læs den ved tvivl — denne fil er kørselsanvisningen, ikke specifikationen.

## Roller

- **reviewer** — eneste rolle der må åbne `docs/screenshots/`. Skriver HANDOFF
  til `docs/handoff.md`. Skriver aldrig kode.
- **builder** — arbejder "blindt" ud fra `docs/handoff.md` + verbal feedback.
  Må ikke læse `docs/screenshots/`. Bekræfter altid med `Gemt i: <filsti>`.
- **qa** — læser diff + kode + før/efter-screenshots, og **kører et reelt
  build** mod koden hvor det er muligt (ikke kun statisk læsning). Skriver
  aldrig kode. Rapporterer kun; builder retter via `FIX [id]`.

## Fil-konventioner

- `docs/screenshots/<skærm>-<state>-foer.png` og `-efter-<fase>.png`
- `docs/handoff.md` — autoritativ UX-spec, ALTID den levende version.
  Reviewer skriver, builder og qa læser.
- `docs/handoff-history/handoff-v<n>.md` — snapshot af den forrige
  `handoff.md`, taget af **reviewer** lige før hver overskrivning
  (n = løbenummer). Kun til audit. Ingen agent læser herfra som aktiv spec.
- `docs/review-evidence.md` — hvilke screenshots der kræves efter
  implementering.

## Selvverifikations-regler (gælder HELE workflowet)

1. Efter hvert IMPLEMENT skal builder bekræfte med `Gemt i: <filsti>`.
   Mangler bekræftelsen, kræver du den, FØR næste trin køres.
2. Reviewer og qa læser altid koden FRA DISK — aldrig fra chat-historik.
   Subagenter starter uden din kontekst, så det følger af sig selv; giv dem
   stier, ikke uddrag.
3. Reviewer afslutter hver runde med en NUMMERERET liste af resterende
   forskelle (genbrug ID-loggen). Tom liste = færdig.
4. Rapportér mellem runder: `Runde X/3 – N forskelle tilbage`.
5. **Ingen kode før brugerens eksplicitte godkendelse af PLAN.**

## Trin

1. **ANALYSE** — Bed brugeren angive sti(er) på før-screenshot(s) i
   `docs/screenshots/`, hvis ikke allerede angivet. Kør `reviewer`: ANALYSÉR
   de angivne screenshots, skriv HANDOFF til `docs/handoff.md`.
2. **PLAN** — Kør `builder`: læs handoff + kodebase, returnér PLAN.
   **STOP og vent på "Godkendt".**
3. **IMPLEMENT** — Kør `builder`: implementér med `Gemt i:`-bekræftelse.
4. **QA** — Kør `qa`: QA på diff + før/efter-screenshots, inkl. et reelt build.
5. **LOOP (maks. 3 runder)** — Bed brugeren tage og gemme efter-screenshot(s)
   i `docs/screenshots/` iht. navnekonventionen
   `<skærm>-<state>-efter-<fase>.png`, FØR reviewer kører REVIEW.
   Kør `reviewer`: REVIEW på nyt efter-screenshot → nummereret forskelsliste.
   Ikke-tom liste: kør `builder`: `FIX [id]` → tilbage til trin 4.

Afslut med opsummering: ændrede filer, åbne ID'er, næste handling.

## Parallelisering

Kæden `reviewer → builder → qa` er sekventiel: hvert led forbruger det
foregåendes output, så de tre kan ikke køre samtidig.

Uafhængige **skærme** kan derimod fanne ud. Dækker opgaven flere skærme, kør
én `reviewer` per skærm samtidig i trin 1 og saml resultaterne til ét HANDOFF,
før builder starter. Samme gælder REVIEW i trin 5.

## Hvad harnesset ikke håndhæver

Projektets tidligere OpenCode-opsaetning brugte sti-baserede `permission`-regler
pr. agent. Claude Code har ikke det — `tools:` styrer hvilke værktøjer en agent har, ikke
hvilke stier den må røre. Konkret: intet forhindrer teknisk builder i at åbne
`docs/screenshots/`. Reglen står i agentens egen prompt og er dit ansvar at
håndhæve. Får du en builder-rapport der refererer til visuelle detaljer, som
ikke står i HANDOFF, så er reglen brudt — kassér resultatet og kør trinnet om.
