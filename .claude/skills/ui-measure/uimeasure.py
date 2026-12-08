#!/usr/bin/env python3
"""Measurement helpers for IronLog UI claims.

AGENTS.md / ux-review: a claim about contrast, spacing or size
is only valid if it was MEASURED — against design tokens in the code, or in pixels on a screenshot.
This script is the second half of that. It exists because the same four
measurements were re-derived as throwaway scripts once per audit round, and the
re-derivations had bugs: the first attempt at `left-edge` measured the card's
1dp border instead of the text and reported 0.0dp, which looked like "nothing
to fix".

Every subcommand prints numbers only. It does not decide whether a number is
acceptable — that is the reviewer's job, against the acceptance criteria.

Requires Pillow (already present via the toolchain: `python -c "import PIL"`).
"""

import argparse
import sys

# Windows consoles default to cp1252 and will crash on a Greek delta or a
# multiplication sign. Force UTF-8 rather than keeping every label ASCII.
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

# The phone this project targets: a 1080x2400 capture at 2.75 physical pixels
# per dp. Anchored on PrimaryActionHeight (56dp) measuring 154px. Override with
# --px-per-dp if the device changes.
DEFAULT_PX_PER_DP = 2.75


# ─────────────────────────────────────────────────────────────────────
# Colour
# ─────────────────────────────────────────────────────────────────────

def _rgb(h):
    h = h.lstrip("#")
    if len(h) != 6:
        raise ValueError(f"expected a 6-digit hex colour, got {h!r}")
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))


def _hex(rgb):
    return "#%02X%02X%02X" % tuple(round(c * 255) for c in rgb)


def _lin(c):
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def luminance(h):
    r, g, b = (_lin(c) for c in _rgb(h))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(a, b):
    la, lb = luminance(a), luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)


def composite(fg, alpha, bg):
    """fg drawn at `alpha` over bg. M3 uses .copy(alpha=) everywhere, so a
    token's nominal hex is almost never the colour that reaches the eye."""
    f, b = _rgb(fg), _rgb(bg)
    return _hex(tuple(f[i] * alpha + b[i] * (1 - alpha) for i in range(3)))


def lerp(a, b, t):
    ra, rb = _rgb(a), _rgb(b)
    return _hex(tuple(ra[i] + (rb[i] - ra[i]) * t for i in range(3)))


# ─────────────────────────────────────────────────────────────────────
# Pixels
# ─────────────────────────────────────────────────────────────────────

def _load(path):
    from PIL import Image
    im = Image.open(path).convert("RGB")
    return im.size[0], im.size[1], im.load()


def _gray(px, x, y):
    r, g, b = px[x, y]
    return 0.299 * r + 0.587 * g + 0.114 * b


def _runs(values, gap):
    if not values:
        return []
    out = [[values[0], values[0]]]
    for v in values[1:]:
        if v - out[-1][1] <= gap:
            out[-1][1] = v
        else:
            out.append([v, v])
    return out


def _parse_band(s):
    parts = [int(p) for p in s.split(":")]
    if len(parts) != 2:
        raise ValueError(f"band must be y0:y1, got {s!r}")
    return parts


def _parse_box(s):
    parts = [int(p) for p in s.split(":")]
    if len(parts) != 4:
        raise ValueError(f"box must be x0:x1:y0:y1, got {s!r}")
    return parts


# ─────────────────────────────────────────────────────────────────────
# Subcommands
# ─────────────────────────────────────────────────────────────────────

def cmd_contrast(a):
    fg = a.fg
    if a.alpha is not None:
        fg = composite(a.fg, a.alpha, a.bg)
        print(f"{a.fg} at alpha {a.alpha} over {a.bg} -> {fg}")
    print(f"{fg} vs {a.bg}  =  {contrast(fg, a.bg):.2f}:1")


def cmd_solve_alpha(a):
    """Lowest alpha of `fg` over `container` that reaches `target` against `vs`.

    Used for a border that must clear 3:1 against the surface behind it while
    staying a tint rather than a solid line.
    """
    hit = None
    for i in range(1, 21):
        alpha = i / 20
        c = composite(a.fg, alpha, a.container)
        if contrast(c, a.vs) >= a.target:
            hit = (alpha, c, contrast(c, a.vs))
            break
    if hit:
        print(f"alpha {hit[0]:.2f} -> {hit[1]}  vs {a.vs} = {hit[2]:.2f}:1  (target {a.target})")
    else:
        print(f"no alpha up to 1.00 reaches {a.target}:1 against {a.vs}")


def cmd_ramp(a):
    """Worst stop on a three-colour lerped ramp against one background.

    A ramp is only as good as its weakest stop, and the weakest is rarely an
    endpoint — it is wherever the lerp passes closest to the background.
    """
    worst = (999, None, None)
    for i in range(0, 101):
        t = i / 100
        c = lerp(a.low, a.mid, t * 2) if t < 0.5 else lerp(a.mid, a.high, (t - 0.5) * 2)
        r = contrast(c, a.bg)
        if r < worst[0]:
            worst = (r, c, t)
        if i % 10 == 0:
            print(f"  {i:3d}%  {c}  {r:5.2f}:1")
    print(f"worst stop: {worst[1]} at {worst[2] * 100:.0f}%  =  {worst[0]:.2f}:1")


def cmd_probe(a):
    _, _, px = _load(a.image)
    r, g, b = px[a.x, a.y]
    print(f"({a.x},{a.y}) = #{r:02X}{g:02X}{b:02X}")


def _is_ink(px, x, y, a):
    g = _gray(px, x, y)
    thresh = a.threshold if a.threshold is not None else (90.0 if a.dark else 170.0)
    return g > thresh if a.dark else g < thresh


def cmd_columns(a):
    """Horizontal centre of each text run, per band, and the spread between bands.

    This is the alignment measurement: a header band and one band per row. If a
    label does not sit over its value, the spread is the error.
    """
    W, _, px = _load(a.image)
    bands = [_parse_band(b) for b in a.bands]
    per_band = []
    for y0, y1 in bands:
        xs = [x for x in range(W)
              if any(_is_ink(px, x, y, a) for y in range(y0, y1))]
        runs = [r for r in _runs(xs, a.gap) if r[1] - r[0] >= a.min_width]
        per_band.append(runs)

    names = a.names.split(",") if a.names else None
    count = max(len(r) for r in per_band) if per_band else 0
    for i in range(count):
        label = names[i] if names and i < len(names) else f"col{i + 1}"
        centres = []
        for runs in per_band:
            centres.append((runs[i][0] + runs[i][1]) / 2 if i < len(runs) else None)
        got = [c for c in centres if c is not None]
        spread = max(got) - min(got) if len(got) > 1 else 0.0
        cells = " ".join(f"{c:8.1f}" if c is not None else f"{'-':>8s}" for c in centres)
        print(f"  {label:10s} {cells}   spread {spread:5.1f}px = {spread / a.px_per_dp:.2f}dp")


def cmd_left_edge(a):
    """Leftmost dark pixel in a band, skipping the first `skip` px.

    THE TRAP: IndustrialSectionCard draws a 1dp CardHairline border. Scanning
    from x=0 finds the border, reports the same x for every card, and hides a
    real indent. Skip past the border before believing anything. Default 60px
    clears the 16dp screen padding plus the border on this device.
    """
    W, _, px = _load(a.image)
    y0, y1 = _parse_band(a.band)
    for x in range(a.skip, W):
        if any(_is_ink(px, x, y, a) for y in range(y0, y1)):
            rel = ""
            if a.expect is not None:
                rel = f"   {(x - a.expect) / a.px_per_dp:+.1f}dp vs expected {a.expect}px"
            print(f"left edge x = {x}{rel}")
            return
    print("no ink pixel found in band")


def cmd_sp(a):
    """Derive a glyph's sp from another glyph of known sp in the SAME image.

    Two references beat one: if labelSmall(12sp) and titleLarge(18sp) both give
    the same px-per-sp, the derived size is trustworthy. If they disagree, the
    bands are wrong, not the app.
    """
    _, _, px = _load(a.image)

    def cap(box):
        x0, x1, y0, y1 = box
        ys = [y for y in range(y0, y1)
              if any(_is_ink(px, x, y, a) for x in range(x0, x1))]
        if not ys:
            return None
        return ys[-1] - ys[0] + 1

    ref_h = cap(_parse_box(a.ref))
    if ref_h is None:
        print("reference band contains no glyph")
        return
    scale = ref_h / a.ref_sp
    print(f"reference: {ref_h}px at {a.ref_sp}sp  ->  {scale:.2f} px/sp")
    tgt_h = cap(_parse_box(a.glyph))
    if tgt_h is None:
        print("target band contains no glyph")
        return
    print(f"target:    {tgt_h}px  ->  {tgt_h / scale:.1f}sp")


def cmd_rhythm(a):
    """Vertical runs of content inside a box, and the gaps between them.

    Used for label-to-content spacing across sibling sections. Sections that
    look alike should measure alike; one that does not has something in it the
    others lack (a 48dp IconButton, usually).
    """
    _, _, px = _load(a.image)
    x0, x1, y0, y1 = _parse_box(a.box)
    ys = [y for y in range(y0, y1)
          if any(_is_ink(px, x, y, a) for x in range(x0, x1))]
    bands = _runs(ys, a.gap)
    prev_end = None
    for i, (s, e) in enumerate(bands):
        gap = f"   gap above {s - prev_end:4d}px = {(s - prev_end) / a.px_per_dp:5.1f}dp" if prev_end else ""
        print(f"  band {i + 1}: y {s}-{e}  height {e - s + 1:4d}px = {(e - s + 1) / a.px_per_dp:5.1f}dp{gap}")
        prev_end = e


def cmd_fill(a):
    """Extent of an exact fill colour — chip height, bar fill vs track.

    Filled elements are easier to measure than outlined ones: match the token's
    hex instead of guessing a luminance threshold.
    """
    W, H, px = _load(a.image)
    x0, x1, y0, y1 = _parse_box(a.box) if a.box else (0, W, 0, H)
    target = tuple(round(c * 255) for c in _rgb(a.color))

    def match(x, y):
        c = px[x, y]
        return all(abs(c[i] - target[i]) <= a.tolerance for i in range(3))

    rows = [y for y in range(y0, y1) if any(match(x, y) for x in range(x0, x1))]
    if not rows:
        print(f"{a.color} not found in box")
        return
    for i, (s, e) in enumerate(_runs(rows, a.gap)):
        mid = (s + e) // 2
        cols = [x for x in range(x0, x1) if match(x, mid)]
        h, w = e - s + 1, (cols[-1] - cols[0] + 1) if cols else 0
        print(f"  run {i + 1}: y {s}-{e}  {h}px = {h / a.px_per_dp:.1f}dp tall,"
              f" {w}px = {w / a.px_per_dp:.1f}dp wide")


# ─────────────────────────────────────────────────────────────────────

def main():
    p = argparse.ArgumentParser(description=__doc__,
                                formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)

    def pixel_args(sp):
        sp.add_argument("image")
        sp.add_argument("--dark", action="store_true",
                        help="dark theme screenshot (ink is brighter than background)")
        sp.add_argument("--threshold", type=float, default=None,
                        help="grayscale ink threshold (default 170 light, 90 with --dark)")
        sp.add_argument("--px-per-dp", type=float, default=DEFAULT_PX_PER_DP)

    c = sub.add_parser("contrast", help="WCAG ratio, with optional alpha compositing")
    c.add_argument("fg"); c.add_argument("bg")
    c.add_argument("--alpha", type=float, help="composite fg over bg at this alpha first")
    c.set_defaults(func=cmd_contrast)

    c = sub.add_parser("solve-alpha", help="lowest alpha reaching a target ratio")
    c.add_argument("fg"); c.add_argument("container"); c.add_argument("vs")
    c.add_argument("--target", type=float, default=3.0)
    c.set_defaults(func=cmd_solve_alpha)

    c = sub.add_parser("ramp", help="worst stop on a 3-colour lerped ramp")
    c.add_argument("low"); c.add_argument("mid"); c.add_argument("high")
    c.add_argument("--bg", required=True)
    c.set_defaults(func=cmd_ramp)

    c = sub.add_parser("probe", help="hex colour at one pixel")
    c.add_argument("image"); c.add_argument("x", type=int); c.add_argument("y", type=int)
    c.set_defaults(func=cmd_probe)

    c = sub.add_parser("columns", help="column centres per band + spread")
    pixel_args(c)
    c.add_argument("--bands", nargs="+", required=True, metavar="y0:y1")
    c.add_argument("--names", help="comma-separated column names")
    c.add_argument("--gap", type=int, default=22, help="px gap that splits two columns")
    c.add_argument("--min-width", type=int, default=3)
    c.set_defaults(func=cmd_columns)

    c = sub.add_parser("left-edge", help="text left edge, skipping the card border")
    pixel_args(c)
    c.add_argument("--band", required=True, metavar="y0:y1")
    c.add_argument("--skip", type=int, default=60, help="px to skip (clears the card border)")
    c.add_argument("--expect", type=int, help="px the content should start at")
    c.set_defaults(func=cmd_left_edge)

    c = sub.add_parser("sp", help="derive sp from a known-size glyph in the same image")
    pixel_args(c)
    c.add_argument("--glyph", required=True, metavar="x0:x1:y0:y1")
    c.add_argument("--ref", required=True, metavar="x0:x1:y0:y1")
    c.add_argument("--ref-sp", type=float, required=True)
    c.set_defaults(func=cmd_sp)

    c = sub.add_parser("rhythm", help="vertical content bands and the gaps between")
    pixel_args(c)
    c.add_argument("--box", required=True, metavar="x0:x1:y0:y1")
    c.add_argument("--gap", type=int, default=8, help="px gap that splits two bands")
    c.set_defaults(func=cmd_rhythm)

    c = sub.add_parser("fill", help="extent of an exact fill colour")
    pixel_args(c)
    c.add_argument("--color", required=True)
    c.add_argument("--box", metavar="x0:x1:y0:y1")
    c.add_argument("--tolerance", type=int, default=10)
    c.add_argument("--gap", type=int, default=3)
    c.set_defaults(func=cmd_fill)

    a = p.parse_args()
    a.func(a)


if __name__ == "__main__":
    main()
