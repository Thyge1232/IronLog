#!/usr/bin/env bash
# Hvad er åbent på tværs af ALLE aktive skærmmapper + Token-budget kontrol.
#
# Søger i alle aktive .md-filer under docs/*/ (ignorerer docs/arkiv/, docs/arkitektur/,
# docs/product-review/, docs/system-review/, history/ og maalbillede-v3/),
# og kontrollerer samtidig at ingen aktiv status- eller hovedbogsfil bryder sit linjeloft
# (AGENTS.md §4 "Lofter").
set -uo pipefail
cd "$(dirname "$0")/.." || exit 1

hits=0
section() { printf '\n=== %s ===\n' "$1"; }

# Find aktive skærmmapper (alt under docs/ undtagen arkiv, arkitektur, product-review, system-review)
ACTIVE_LEDGER_FILES=()
ACTIVE_SCAN_FILES=()
for d in docs/*/; do
  d="${d%/}"
  name="$(basename "$d")"
  case "$name" in
    arkiv|arkitektur|product-review|system-review) continue ;;
  esac
  for f in "$d/owner_decisions.md" "$d/implementation_log.md" "$d/qa-report.md"; do
    [ -f "$f" ] && ACTIVE_LEDGER_FILES+=("$f")
  done
  while IFS= read -r f; do
    ACTIVE_SCAN_FILES+=("$f")
  done < <(find "$d" -type f -name '*.md' ! -path '*/history/*' ! -path '*/maalbillede-v3/*' | sort)
done

section "Ejerbeslutninger der venter ([AUTO-BESLUTTET] / [ÅBEN])"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rnE "\[(AUTO-BESLUTTET|ÅBEN)" "${ACTIVE_SCAN_FILES[@]}" 2>/dev/null \
    | grep -v "LUKKET" | cut -c1-160)

section "BLOCKED / afventer"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rn "BLOCKED\|afventer ejer" "${ACTIVE_SCAN_FILES[@]}" 2>/dev/null \
    | grep -i "status" | grep -v "LUKKET\|var \`BLOCKED\`" | cut -c1-160)

section "QA-domme der ikke er PASS"
while IFS= read -r l; do printf '  %s\n' "$l"; hits=$((hits+1)); done < <(
  grep -rnE "^\| *[A-Za-z0-9./ -]+ *\| *(FAIL|RISK|CANNOT VERIFY|PARTIAL)" "${ACTIVE_SCAN_FILES[@]}" 2>/dev/null \
    | grep -v "LUKKET" | cut -c1-160)

section "Token-budget: Aktive filer over linjeloft (Orkestatorens arkiveringspligt)"
budget_warnings=0
check_cap() {
  local file="$1" max="$2"
  [ -f "$file" ] || return 0
  local lines
  lines=$(wc -l < "$file" | tr -d ' ')
  if [ "$lines" -gt "$max" ]; then
    printf '  OVER LOFT: %-48s %4s linjer (max %s) -> arkivér til docs/arkiv/\n' "$file" "$lines" "$max"
    budget_warnings=$((budget_warnings+1))
  fi
}

check_cap "docs/START-HER.md" 40
check_cap "docs/baseline.md" 50
check_cap "AGENTS.md" 150
for f in "${ACTIVE_LEDGER_FILES[@]}"; do
  check_cap "$f" 150
done
if [ "$budget_warnings" -eq 0 ]; then
  printf '  OK: Alle aktive status- og hovedbogsfiler overholder deres linjeloft.\n'
fi

printf '\n%s åbne kandidater · %s filer over linjeloftet.\n' "$hits" "$budget_warnings"
