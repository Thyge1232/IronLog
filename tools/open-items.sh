#!/usr/bin/env bash
# Hvad er åbent, på tværs af ALLE skærme.
#
# Findes fordi "hvad er der tilbage?" blev besvaret forkert 2026-08-19: én mappes
# beslutningsfil blev læst og kaldt hele billedet, mens docs/settings/ havde to åbne
# poster. Samme dag stod fem fund som åbne i dokumenterne efter at koden havde lukket
# dem. Begge fejl er billige at gentage og dyre at opdage.
#
# Søger med ÉN kommando, i alle skærmmapper, efter hvert af de markører repoet
# faktisk bruger — de er ikke ensrettede, og at ensrette dem ville kræve at skrive
# elleve filer om. Derfor møder scriptet vokabularet hvor det er.
#
# Et hit er en KANDIDAT, ikke et faktum. Efterprøv i kilden før du rapporterer det
# videre eller sender en agent efter det (agent-preamble regel 9).
set -uo pipefail
cd "$(dirname "$0")/.." || exit 1

hits=0
section() { printf '\n=== %s ===\n' "$1"; }

section "Ejerbeslutninger der venter"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rn "AUTO-BESLUTTET" docs/*/owner_decisions.md 2>/dev/null \
    | grep -i "status" | cut -c1-160)

section "BLOCKED / afventer"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rn "BLOCKED\|afventer ejer" docs/*/owner_decisions.md docs/*/implementation_log.md 2>/dev/null \
    | grep -i "status" | cut -c1-160)

section "QA-domme der ikke er PASS"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rnE "^\| *[A-Za-z0-9./ -]+ *\| *(FAIL|RISK|CANNOT VERIFY|PARTIAL)" docs/*/qa-report.md 2>/dev/null \
    | cut -c1-160)

section "Ikke besluttet"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rn "^## Ikke besluttet" -A 6 docs/*/owner_decisions.md 2>/dev/null \
    | grep -E "^\S+[-:][0-9]+[-:]\*\*" | cut -c1-160)

printf '\n%s kandidater. Hver enkelt skal efterprøves i kilden — dokumenterne er\n' "$hits"
printf 'gaaet forud for koden fem gange paa en dag.\n'
