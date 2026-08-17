#!/usr/bin/env python3
"""
reach_sweep.py — finder logik der beregnes, men aldrig naar brugeren.

Skrevet til produktreviewets Fase 1, hvor kategorien "findes i domain/, men naar
aldrig frem til UI" er det mest vaerdifulde fund en koersel kan lave — og hvor
rapportens egen evidensregel siger at "'mangler' er den paastand der lettest
fabrikeres". Denne sweep goer soegningen maalt frem for gennemlaest.

DET ER IKKE EN DEAD-CODE-DETEKTOR. R8 og detekt finder symboler ingen refererer.
Denne finder symboler der ER refereret — tildelt, baaret paa state, genberegnet —
men hvis referencer aldrig forlader data-/domaenelaget. `fatigueStatus` var fuldt
reachable og blev alligevel aldrig vist; R8 ville aldrig have flaget den.

    python reach_sweep.py [projektrod] [--include-migrations] [--all]

Tre spande i outputtet:

  NAAR ALDRIG UI      refereret i main/, men nul referencer fra ui/.
                      Den dyre kategori. Hver linje er en kandidat til at
                      blive vist ELLER slettet — begge dele er svar.

  KUN EGEN FIL        refereret i sin egen fil, men ingen andre steder.
                      Typisk en DAO-row-type der returneres af en @Query og
                      konsumeres via typeinferens (`val x = dao.getFoo()`).
                      Som regel FALSK POSITIV. Efterproev i kilden.

  HELT UDEN REFERENCE nul referencer nogen steder uden for erklaeringen.
                      Foraeldreloese row-typer og ubrugte queries.

RESULTATET ER EN KANDIDATLISTE, IKKE EVIDENS. Efterproev hvert hit i kilden,
foer det bliver til et fund. Se `docs/product-review/` for hvorfor den regel
staar her: PR-08 blev skrevet, testet og committet paa en udledning der aldrig
blev efterproevet, og maatte rulles helt tilbage.
"""
import argparse
import re
import sys
from collections import defaultdict
from pathlib import Path

PKG = "app/src/main/java/com/example/mymenuapp"
TEST_PKG = "app/src/test/java/com/example/mymenuapp"

# Hvor vi leder efter erklaeringer. UI-laget er med vilje ikke med: en composable
# der ikke kaldes er et andet problem end en beregning der ikke vises.
SCAN_DIRS = ["domain", "data/local", "data/models"]

RE_FUN = re.compile(r"^\s*(?:public\s+|internal\s+|private\s+)?(?:suspend\s+)?fun\s+([A-Za-z_]\w*)\s*\(")
RE_VAL = re.compile(r"^\s*(?:public\s+|internal\s+|private\s+)?(?:override\s+)?va[lr]\s+([A-Za-z_]\w*)\s*[:=]")
RE_TYPE = re.compile(r"^\s*(?:public\s+|internal\s+|private\s+)?(?:data\s+|sealed\s+|value\s+)?(?:class|object|interface)\s+([A-Z]\w*)")

# Aabner en blok hvis linjen erklaerer en funktion. Bruges til at skelne en
# klasse-property fra en mellemregning inde i en funktionskrop — det var den
# stoerste stoejkilde i foerste udgave, hvor `acuteMean` og `slotsToDelete`
# stod side om side med rigtige capabilities.
RE_FUN_ANY = re.compile(r"\bfun\s+[A-Za-z_]\w*\s*\(")

# For korte eller for generiske navne giver ubrugelig stoej uanset laget.
SKIP = {
    "id", "name", "type", "date", "value", "index", "main", "get", "set", "copy",
    "invoke", "toString", "equals", "hashCode", "compute", "from", "start", "end",
    "weight", "reps", "rpe", "notes", "sets", "count", "size", "list", "map",
}


def scope_aware_declarations(path: Path):
    """
    Yield (symbol, kind) for erklaeringer paa fil- eller klasseniveau.

    Springer alt inde i en funktionskrop over. En `val` dybt inde i en
    beregning er en mellemregning, ikke en capability, og den udgjorde
    stoerstedelen af stoejen foer denne funktion fandtes.
    """
    fun_depth = None
    depth = 0
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        stripped = line.strip()
        if stripped.startswith("//") or stripped.startswith("*"):
            depth += line.count("{") - line.count("}")
            continue

        inside_fun = fun_depth is not None
        if not inside_fun:
            for rx, kind in ((RE_TYPE, "type"), (RE_FUN, "fun"), (RE_VAL, "val")):
                m = rx.match(line)
                if m:
                    sym = m.group(1)
                    if len(sym) >= 4 and sym not in SKIP:
                        yield sym, kind
                    break

        opens, closes = line.count("{"), line.count("}")
        if fun_depth is None and RE_FUN_ANY.search(line) and opens > closes:
            fun_depth = depth
        depth += opens - closes
        if fun_depth is not None and depth <= fun_depth:
            fun_depth = None


def layer_of(rel: str) -> str:
    if rel.startswith("ui/") or rel.startswith("nav/"):
        return "ui"
    if rel.startswith("domain"):
        return "domain"
    if rel.startswith("data/repository"):
        return "repo"
    return "data"


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("root", nargs="?", default=".", help="projektrod (default: .)")
    ap.add_argument("--include-migrations", action="store_true",
                    help="tag migrationer med. De naar aldrig UI by design, saa de er ude som standard")
    ap.add_argument("--all", action="store_true", help="vis ogsaa spanden KUN EGEN FIL")
    args = ap.parse_args()

    root = Path(args.root).resolve()
    main_tree, test_tree = root / PKG, root / TEST_PKG
    if not main_tree.exists():
        print(f"Fandt ikke {main_tree}. Kor scriptet fra projektroden.", file=sys.stderr)
        return 1

    decls: dict[str, tuple[Path, str]] = {}
    for d in SCAN_DIRS:
        base = main_tree / d
        if not base.exists():
            continue
        for f in sorted(base.rglob("*.kt")):
            if not args.include_migrations and "migrations" in f.parts:
                continue
            for sym, kind in scope_aware_declarations(f):
                decls.setdefault(sym, (f, kind))

    if not decls:
        print("Ingen erklaeringer fundet.", file=sys.stderr)
        return 1

    patterns = {s: re.compile(r"\b" + re.escape(s) + r"\b") for s in decls}
    counts: dict[str, defaultdict] = {s: defaultdict(int) for s in decls}

    for tree, forced in ((main_tree, None), (test_tree, "test")):
        if not tree.exists():
            continue
        for f in tree.rglob("*.kt"):
            text = f.read_text(encoding="utf-8", errors="replace")
            lay = forced or layer_of(f.relative_to(main_tree).as_posix())
            for sym, rx in patterns.items():
                own = forced is None and f == decls[sym][0]
                n = len(rx.findall(text))
                if not n:
                    continue
                # Referencer i egen fil taelles saerskilt: en DAO-row-type der kun
                # naevnes i sin egen fil er naesten altid en @Query-returtype,
                # konsumeret via typeinferens andre steder. Det er en falsk positiv,
                # og den skal kunne skelnes frem for at forsvinde i totalen.
                counts[sym]["own" if own else lay] += n

    unreached, own_only, orphan = [], [], []
    for sym, (f, kind) in decls.items():
        c = counts[sym]
        ui = c.get("ui", 0)
        ext = sum(v for k, v in c.items() if k not in ("test", "own"))
        rel = f.relative_to(main_tree).as_posix()
        row = (ext, c.get("own", 0), c.get("test", 0), sym, kind, rel)
        if ui:
            continue
        if ext:
            unreached.append(row)
        elif c.get("own", 0) > 1:
            own_only.append(row)
        else:
            orphan.append(row)

    def dump(title, note, rows, key):
        print("=" * 82)
        print(title)
        print(note)
        print("=" * 82)
        print(f"{'symbol':<36} {'ext':>4} {'egen':>5} {'test':>5}  fil")
        for ext, own, test, sym, kind, rel in sorted(rows, key=key):
            print(f"{sym:<36} {ext:>4} {own:>5} {test:>5}  {rel}")
        print()

    dump("NAAR ALDRIG UI — refereret i main/, nul referencer fra ui/",
         "Den dyre kategori. Vis den, eller slet den. Begge dele er svar.",
         unreached, lambda r: -r[0])

    if args.all:
        dump("KUN EGEN FIL — som regel falsk positiv (typeinferens)",
             "En @Query-returtype konsumeret som `val x = dao.getFoo()` naevnes aldrig ved navn.",
             own_only, lambda r: -r[1])

    dump("HELT UDEN REFERENCE — foraeldreloese typer og ubrugte queries",
         "Naermest altid rigtige. Efterproev alligevel i kilden.",
         orphan, lambda r: (-r[2], r[3]))

    print(f"Scannet {len(decls)} erklaeringer i {', '.join(SCAN_DIRS)}"
          f"{'' if args.include_migrations else ' (migrationer udeladt)'}")
    print(f"  {len(unreached)} naar aldrig ui/ · {len(own_only)} kun egen fil · {len(orphan)} helt uden reference")
    print()
    print("KANDIDATLISTE, IKKE EVIDENS. Efterproev hvert hit i kilden foer det bliver et fund.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
