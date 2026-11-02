# Fælles brief — review9 (områdeagent)

Læs først `C:/IronLog/IronLog_REDESIGN/reviewprompt.md` hele (startcommit `b6c8c9c8`). Den er din opgave; dette dokument retter kun de dele, der har ændret sig, og deler arbejdet op.

## Rettelser til prompten
- **Repo-rod:** `C:/IronLog/IronLog_REDESIGN/` (gren `redesign`), ikke `E:/ironlog-redesign/`. Læs ikke `C:/IronLog/worktrees/`.
- **Goldens er aktuelle:** alle 327 PNG'er blev verificeret uændrede mod koden på `b6c8c9c8` (målt 2026-11-02, `verifyRoborazziDebug`: 327/327 `unchanged`). Golden-indekset i prompten gælder stadig.
- **Python:** `C:/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe .agents/skills/ui-measure/uimeasure.py …` (`python` er ikke på PATH).
- **Forbudt at læse ud over promptens liste:** `docs/redesign/verif-k4/`, `docs/START-HER.md`, `docs/redesign/golden-manifest-*.json`, `docs/baseline.md`, `reviewprompt-kode.md`, og `git log`-beskeder (de citerer tidligere fund).
- **Kun læsning:** du skriver kun din egen delrapport (sti nedenfor). Ingen Gradle, ingen commits, ingen andre filer.

## Opdeling
Du er én af fem områdeagenter. En sjette agent samler bagefter de fem delrapporter til `review9.md`. Du skriver derfor **ikke** `review9.md` og ikke promptens §6 punkt 1, 7 og 8.

Omfang: dine tilstande nedenfor i begge temaer (de af dem, der står i promptens liste over "De 133", skal alle åbnes; resten mindst én pr. skærm), plus kildekoden bag dem. Fund uden for dit område noteres kun som én linje under "Til samleren".

## Delrapportens format (skriv til din sti)
1. `# Delrapport <område>` + startcommit.
2. **Områdeafsnit** (promptens §4-punkt for dit område): løbende tekst, der henviser til fund-ID'er i stedet for at gentage dem.
3. **Fundregister:** hvert fund fuldt efter promptens §5 (ID & prioritet, goldens, `fil:linje` + kaldsvej, sikkerhed, observation/problem/konsekvens, konkret løsning, omfang S/M/L). ID'er bruger dit område-præfiks: `UX-<P>01`, `UI-<P>01`, `DS-<P>01`, `A11Y-<P>01`, `LOGIC-<P>01` (samleren omnummererer).
4. **Målinger:** tabel over hver kontrast-/pixelmåling: golden, region, kommando, resultat.
5. **Input til samleren:** dit områdes 3 største styrker, 3 mest kritiske svagheder, Bevar/Fjern-forslag, og en score 1–5 med én sætnings begrundelse for hver af promptens 10 dimensioner, set fra dit område.
6. **Til samleren:** tværgående iagttagelser uden for dit område (én linje hver).

Stop, når delrapporten er skrevet. Dit svar til mig er højst 5 linjer: sti, antal fund pr. prioritet, antal åbnede goldens, og hvad du ikke nåede.
