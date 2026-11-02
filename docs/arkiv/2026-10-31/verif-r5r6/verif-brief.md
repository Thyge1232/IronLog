# Fælles brief — verifikation af review-påstande (IronLog)

Du verificerer påstande fra `review5.md` og/eller `review6.md` i repo-roden `C:/IronLog/IronLog_REDESIGN` (gren `redesign`, HEAD `508740a7`; produktionskoden er identisk med `0cc267d9`, som begge reviews bygger på, og `b7797549`). Kode: `app/src/main/java/com/example/mymenuapp/`. Goldens: `app/src/test/screenshots/`.

**FORBUDT:** redigere, committe, køre Gradle/app. Kun læsning + din egen resultatfil.

## Dom pr. påstand (én af)
- **sandt nu** — koden gør det, påstanden siger (citér `fil:linje`; for "kan nås"-påstande: hvem SÆTTER betingelsen).
- **delvist** — dele holder; skriv præcis hvilke.
- **falsk præmis** — koden gør ikke det påståede (citér linjen, der modbeviser).
- **golden-artefakt / testdata** — fejlen ligger i testens fixture (citér testfilen).
- **ejerkonflikt #N** — strider mod en ejerbeslutning i `docs/redesign/owner_decisions.md` (læs den; især #2a, #3, #20 "Glem design.md" = DESIGN.md binder ikke, #25, #41, #70, #72, #74, #76, #77, #78, #83, #85–#92). #92 (nyeste) afgør bl.a.: sidste sæt må ikke auto-afslutte; Peak/INT3/Deload-back-offs der bliver topsæt er bevidst; #2a/#76/#77 står; pladsbudget løses ved at skære i barerne (ingen Haze); Progress-rækker skal åbne nyt ark.
- **`[UMÅLT]`** — kræver telefon/runtime; skriv grunden.

Mål kontrast/pixel selv med `/c/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe .agents/skills/ui-measure/uimeasure.py` (python er ikke på PATH) — gentag aldrig reviewets tal som målte. Påstande om DESIGN.md-afvigelser er kun et fund, hvis afvigelsen også er dårlig for brugeren (#20).

## Handling og fase
- **handling:** `byg` (med konkret ændring i én linje), `kun tekst`, `kun test`, `afvis` (grund), `dublet af <ID>` (hvis samme fejl som et andet ID i din liste).
- **fase:** 1 = P0/P1 data/logik/kerneflow · 2 = designsystem/komponent/semantik/definitioner · 3 = finish/test.
- **filgruppe:** de produktionsfiler en rettelse rører (bruges til at fordele byggeagenter uden overlap).

## Aflevering
Skriv til din resultatfil en markdown-tabel:
`| ID | dom | fil:linje / måling | handling | fase | filgruppe |`
Én række pr. påstand (del sammensatte påstande op som ID-a, ID-b). Under tabellen: højst 5 linjer om nye kandidater, du fandt undervejs (samme format, ID `NY-<dit hold>-NN`), og højst 3 linjer om det, der ikke kunne afgøres. Ingen prosa ellers. Svar til orkestratoren: stien + antal pr. dom.
