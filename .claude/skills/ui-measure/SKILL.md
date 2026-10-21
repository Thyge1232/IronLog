---
name: ui-measure
description: Measure a UI claim instead of estimating it — WCAG contrast on real token values with alpha compositing, and pixel measurement of alignment, text size, spacing and fill extent on a device screenshot. Use whenever a review, handoff or audit asserts something about contrast, padding, size or alignment, and before accepting or rejecting such a claim from an external plan.
---

# Measuring a UI claim

`AGENTS.md` and `ux-review` require it: *"En påstand om kontrast, afstand eller størrelse er kun
gyldig hvis den er MÅLT — mod design-tokens i koden eller i pixels på et
screenshot."* This skill is the tooling half. The judgement half is yours.

`uimeasure.py` sits next to this file and prints numbers only. It never says
whether a number passes — that is the acceptance criterion's job.

```
python .claude/skills/ui-measure/uimeasure.py <subcommand> --help
```

## Check these five before measuring anything

Each of them has invalidated a whole page of an external audit in this repo.

1. **Is `dynamicColor` off?** `IronLogTheme` takes `dynamicColor: Boolean = false`
   and nothing overrides it, so the hardcoded schemes really are what ships. If
   that ever changes, every hex-based contrast claim in every document is void,
   because the colours come from the user's wallpaper instead.
2. **Is the token actually consumed?** A comment saying a token replaced
   something is not evidence that anything uses it. `IronLogCellValue` sat in
   `Theme.kt` with a comment about replacing `bodyLarge` in the set cell and had
   zero consumers. Grep for the name before believing the prose.
3. **Does the framework already do it?** Before building infrastructure, read the
   dependency's own sources — they are in the Gradle cache and can be unzipped:
   `~/.gradle/caches/modules-2/files-2.1/<group>/<artifact>/<ver>/*/…-sources.jar`.
   A whole reduced-motion work item was correctly rejected this way: Compose
   installs a live `MotionDurationScale` from `ANIMATOR_DURATION_SCALE` and snaps
   animations itself.
4. **Is there a second copy of the component?** `CompactTimerButton` existed
   twice — one live, one dead with a *better* explanatory comment. Fixing the
   dead one would have changed nothing on screen.
5. **Both themes, every time.** Not "dark is probably the problem". The secondary
   button's border measured 1.63:1 in light and 1.70:1 in dark; the audit called
   it a dark-mode issue and light was the worse of the two.

## Contrast

M3 layers alphas, so **composite in the order the UI stacks them**. A border
tinted onto a container that is itself tinted onto a surface is two steps, and
collapsing it into one gives a different (wrong) answer:

```
# container = primaryContainer @0.35 over surface
python … contrast "#1E3A5F" "#1A1A1A" --alpha 0.35        # -> #1B2532
# border = primary @0.30 over THAT, judged against the surface behind it
python … contrast "#3B82F6" "#1B2532" --alpha 0.30        # -> #25416D
python … contrast "#25416D" "#1A1A1A"                     # -> 1.70:1
```

Thresholds: **4.5:1** for text, **3:1** for non-text boundaries (WCAG 1.4.11) and
for text that is ≥18pt, or ≥14pt bold. Check the token's real size before
claiming the large-text exemption — `labelMedium` is 12sp here, so bold does not
buy it.

`solve-alpha` answers "what alpha would clear the bar", which beats guessing:

```
python … solve-alpha "#3B82F6" "#1B2532" "#1A1A1A" --target 3.0
```

`ramp` walks a three-stop lerped ramp and reports its **worst** stop against one
background. A ramp is only as good as that stop, and it is often not an endpoint.

## Pixels

Get a capture with the `run-ironlog` skill first. The scale on this device is
**2.75 px/dp** (anchored on `PrimaryActionHeight` = 56dp = 154px); pass
`--px-per-dp` if that ever changes.

| Question | Subcommand |
|---|---|
| Do labels sit over their values? | `columns --bands <header> <row1> <row2> --names …` |
| Is this card's content indented like the others? | `left-edge --band y0:y1 --expect <px>` |
| Is this text really ≥20sp? | `sp --glyph … --ref … --ref-sp 11` |
| Do sibling sections breathe alike? | `rhythm --box x0:x1:y0:y1` |
| How tall/wide is this chip or bar fill? | `fill --color "#DBEAFE" --box …` |
| What colour is this pixel actually? | `probe <x> <y>` |

### The two traps that produced wrong answers here

**`left-edge` must skip any border.** Bordered components (`IndustrialStepper`
draws a 1dp `CardHairline`) put an edge before the content. Scanning from x=0 finds the border, reports an identical x for
every card, and a real 4dp indent reads as 0.0dp — "nothing to fix". The default
`--skip 60` clears it; raise it if the layout is inset further.

**`sp` needs a tight band and a sanity check.** The printed `px/sp` line is the
check: measure two references of different known sizes and confirm they agree
before trusting the derived number. `labelSmall` (11sp) and `bodyMedium` (14sp)
both gave exactly 2.00 px/sp on the log screen, which is what made "20.5sp"
believable. A band one row too tall shifts the answer by half an sp.

## Prefer the token over the pixel

If the claim is "this text is ≥20sp" and the style is a named token, reading
`IronLogCellValue.fontSize` settles it at zero cost. Measure pixels when the
value is composed at runtime (alpha over alpha), when the layout is what is in
question (alignment, rhythm), or when you want independent evidence that the
code you just read is really what reached the screen.

## Write the numbers down

Findings go in `docs/<skærm>/review-evidence.md` (or `qa-report.md` for a QA verdict), with the measured value beside the
threshold, and with a `[UMÅLT]` marker on anything asserted without a
measurement (`AGENTS.md` §4.15). A number in chat is gone by the next session; the
whole reason `docs/baseline.md` exists is that this already happened with the
test count.
