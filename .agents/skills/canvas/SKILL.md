---
name: canvas
description: Ret, udvid eller review målbillede-canvasset (Design-artefaktet med C1-tavlerne og Fundament) i IronLog — læs filerne, ret mørk og lys med et script, hold tallene mod FÆLLES DATASÆT, publicér med root og håndtér konflikt når ejeren har gemt fra siden. Brug HVER gang en opgave nævner canvas, målbillede, tavler, Fundament, artefaktet https://claude.ai/artifact/MEPY3onBaJd174TcqnNWqP eller et review baseret på screenshots af tavlerne.
---

# Canvas (målbillede v3)

Artefaktets type-instruktioner (vises ved `read`) gælder; her står kun det, IronLog lægger oveni.

## Kilder

| Hvad | Hvor |
|---|---|
| Canvas | https://claude.ai/artifact/MEPY3onBaJd174TcqnNWqP (`project/canvas.json` + `project/C1-*.dc.html`) |
| Tokens, semantik og designregler | `project/Fundament.dc.html` — facit for farver og regler; et reviews hex-tabel er en påstand |
| Data (program, datoer, vægte, muskeltal) | note `ds` "FÆLLES DATASÆT" i `canvas.json` |
| Sæt-editorens adfærd | note `e1` i `canvas.json` |
| Repo-kopi | `docs/redesign/handoffs/maalbillede-v3/` på gren `redesign` — fastlåst v56 (`owner_decisions.md` #26); ændring af canvasset kræver ejerbeslutning og kopieres hertil i samme commit |
| Beslutninger | `docs/redesign/owner_decisions.md` |

## Arbejdsgang

1. **Læs:** `Artifact read` med `paths` (canvas.json + de berørte tavler, både `X.dc.html` og `X-Light.dc.html`). Arbejdskopi i `<scratchpad>/out/project/`.
2. **Ret med et Python-script skrevet med Write** (heredoc med mange citater fejler). `sub()` skal printe `MISS` når en streng ikke findes; kør aldrig videre på et MISS.
3. **Mørk og lys samtidig:** hver tavle findes i to filer med egen palette `var P = { blue, blueLight }`; lys-filen har `default: blueLight` og fallback `|| P.blueLight`.
4. **Data:** et ændret tal holdes mod `ds`; ændres datasættet, rettes noten i samme publish. e1RM = Epley (kg × (1 + reps/30)); volumen = sæt × kg; kun primær muskel tæller (ejer 2026-10-24).
5. **Publicér:** `url`, `root` = `<scratchpad>/out`, `file_path` + `files` med kun de ændrede filer. `canvas.json` sendes kun ved nye/flyttede tavler, noter eller højde.
6. **Konflikt** ("Changed since you last saw them"): læs den nævnte fil til `<scratchpad>/live/`, læg ændringen oven på ejerens version (bevar placeringer), publicér igen. Aldrig `force`.
7. **Visuel kontrol (kun når ejeren beder om den):** `python tools/canvas_render.py <scratchpad>/out/project <scratchpad>/shots` renderer alle tavler med Edge/Playwright og lister `CUT`/`OUTSIDE`/`TEXTCLIP`; chip-rækker der scroller og lister med fade er bevidste. Se et nedskaleret kontaktark, ikke 67 fulde billeder.
8. **Svar:** tabel pr. tavle med ændringen; skriv om tavlerne er set gengivet. Kontrast er `[UMÅLT]` uden `ui-measure`.

## Fælder

- Flex-kolonne med `overflow: hidden`: børn krymper og klipper → `flex-shrink: 0` på kort og lister. Et ekstra `flex-grow: 1`-element ved siden af en `flex: 1`-beholder deler den ledige højde og efterlader tomrum (Today-clipping, v43).
- `boards[...].h` i `canvas.json` skal matche rodens `height` og `$preview` i filen, ellers skæres tavlen af.
- Skærme der lægger sig over Today (sæt-editor) har Today-headeren, ingen tilbage-pil (note `e1`).
- Et review baseret på screenshots: notér hvilken version det så; afvis fund der allerede er rettet, og hold resten mod Fundament før de accepteres.
- Nye tavler: kopiér en eksisterende tavle af samme slags (sheet, fuldskærm, Today) frem for at skrive markup fra bunden; placér dem i en ny række med en `title1`-note.
