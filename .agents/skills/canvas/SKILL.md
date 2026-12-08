---
name: canvas
description: "[VALGFRI / ARKIV] Ret eller review det historiske v56 målbillede-canvas (docs/redesign/handoffs/maalbillede-v3/ med C1-tavlerne og Fundament.dc.html). Brug KUN når brugeren eksplicit beder om at redigere eller rendere selve canvas-artefaktet — til almindeligt UI-arbejde er DESIGN.md, Theme.kt og owner_decisions.md SSOT."
---

# Canvas (målbillede v3 — arkiv/reference)

> **Status (`#134`):** `DESIGN.md`, `ui/theme/Theme.kt` og `docs/redesign/owner_decisions.md` (#101–#141) er den gældende SSOT på `main`. Canvasset i `docs/redesign/handoffs/maalbillede-v3/` (fastlåst v56, #26) er historisk reference og redigeres kun på eksplicit brugeranmodning.

## Kilder

| Hvad | Hvor |
|---|---|
| Repo-kopi (69 `.dc.html` + `canvas.json`) | `docs/redesign/handoffs/maalbillede-v3/` på `main` |
| Eksternt artefakt (historisk) | `https://claude.ai/artifact/MEPY3onBaJd174TcqnNWqP` (`project/canvas.json`, `project/Fundament.dc.html`, `project/C1-*.dc.html`) |
| Fælles datasæt & sæt-editor-noter | note `ds` ("FÆLLES DATASÆT") og `e1` i `canvas.json` |
| Gældende beslutninger | `docs/redesign/owner_decisions.md` |

## Arbejdsgang (ved eksplicit canvas-redigering)

1. **Ret med Python-script:** skriv scriptet til en fil (undgå heredocs med mange citater); `sub()` skal fejle/printe `MISS` hvis et match mangler.
2. **Mørk og lys samtidig:** hver tavle findes i to filer (`X.dc.html` og `X-Light.dc.html`) med `var P = { blue, blueLight }`; lys-filen bruger `default: blueLight`.
3. **Domænetal:** hold ændrede tal konsistente med `ds`; bemærk at produktionskoden bruger **Brzycki med RPE + high-rep dæmpning** (`OneRMCalculator.kt`, #120), volumen = sæt × kg, og kun primær muskel tæller (#25/#77).
4. **Visuel kontrol (på anmodning):** `python tools/canvas_render.py <project-dir> <shots-dir>` renderer alle 69 `.dc.html`-tavler med Edge/Playwright og lister `CUT`/`OUTSIDE`/`TEXTCLIP`; tjek kontaktark frem for 69 fulde billeder.
5. **Fælder:** brug `flex-shrink: 0` i flex-kolonner med `overflow: hidden`; `boards[...].h` i `canvas.json` skal matche rodens `height` og `$preview`.
