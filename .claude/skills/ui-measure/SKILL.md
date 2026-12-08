---
name: ui-measure
description: Measure a UI claim instead of estimating it — WCAG contrast on real token values with alpha compositing, and pixel measurement of alignment, text size, spacing and fill extent on a device screenshot (light and dark theme). Use whenever a review, handoff or audit asserts something about contrast, padding, size or alignment.
---

# Measuring a UI claim (`ui-measure`)

`AGENTS.md` and `ux-review` require contrast, spacing, alignment, and size claims to be **measured** — against design tokens in `Theme.kt` or in pixels on a screenshot. `uimeasure.py` sits next to this file and prints numbers only; judgement against thresholds is yours.

```powershell
python .agents/skills/ui-measure/uimeasure.py <subcommand> --help
```

## Check these four before measuring anything

1. **Is the token actually consumed?** Grep for the token/composable name in `app/src/main/` before trusting prose or comments.
2. **Is there a duplicate/dead component?** Confirm the composable you are reading is the one actually rendered on the screen's call path.
3. **Does Compose/M3 already handle it?** Check library behavior (e.g. `LocalMotionEnabled` in `Motion.kt`, `AutoSizeStepBased` clamping) before building workarounds.
4. **Both themes, every time.** Measure both dark and light schemes in `ui/theme/Theme.kt` — light mode often has lower border/accent contrast than dark mode.

## Contrast

M3 layers alphas, so **composite in the order the UI stacks them** (one step per layer):

```powershell
# Example: container tinted over surface, then border tinted over container
python .agents/skills/ui-measure/uimeasure.py contrast "#1E3A5F" "#121418" --alpha 0.35
python .agents/skills/ui-measure/uimeasure.py contrast "#4C9AFF" "<composited>" --alpha 0.30
python .agents/skills/ui-measure/uimeasure.py contrast "<border>" "#121418"
```

Thresholds: **4.5:1** normal text, **7.0:1** critical training numbers (kg/reps/RPE/timer), **3.0:1** non-text boundaries (WCAG 1.4.11) and large text (≥ 18pt, or ≥ 14pt bold — check real `Theme.kt` size first: `labelSmall`/`labelMedium` are `12sp`, `bodySmall`/`bodyMedium` are `13sp`, `labelLarge` is `14sp`, `titleLarge` is `18sp`).

- `solve-alpha <fg> <container> <vs> --target 3.0` finds the lowest alpha clearing the bar.
- `ramp <low> <mid> <high> --bg <bg>` reports the worst stop on a 3-stop lerped ramp.

## Pixels (Light & Dark screenshots)

Capture with `run-ironlog` first. Device default scale is **2.75 px/dp** (override with `--px-per-dp`). **Pass `--dark` for dark-theme screenshots** (`#121418` background — in dark mode ink is brighter than background, default threshold `90`; in light mode ink is darker than background, default threshold `170`).

| Question | Subcommand |
|---|---|
| Do labels sit over their values? | `columns [--dark] --bands <header> <row1> <row2> --names …` |
| Is this card's content indented like siblings? | `left-edge [--dark] --band y0:y1 --expect <px>` |
| What sp is this rendered text? | `sp [--dark] --glyph x0:x1:y0:y1 --ref x0:x1:y0:y1 --ref-sp 12` |
| Do sibling sections breathe alike? | `rhythm [--dark] --box x0:x1:y0:y1` |
| How tall/wide is this chip or bar fill? | `fill --color "#4C9AFF" --box …` |
| What exact colour is this pixel? | `probe <x> <y>` |

### Two measurement traps
- **`left-edge` must skip borders:** `IndustrialSectionCard` / `CardHairline` draws a 1dp edge before content; default `--skip 60` clears 16dp padding + border.
- **`sp` sanity check:** measure two references of known size from `Theme.kt` (e.g. `labelSmall = 12sp` and `titleLarge = 18sp`) and verify they yield the same `px/sp`.

## Prefer the token over the pixel

If the claim is simply about a named token's size, reading `Theme.kt` settles it at zero cost. Measure pixels for runtime alpha compositing, layout alignment/rhythm, or independent screen verification. Record all measured numbers in `review-evidence.md` / `qa-report.md` and mark unmeasured claims `[UMÅLT]`.
