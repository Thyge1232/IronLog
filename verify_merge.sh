#!/usr/bin/env bash
# Efterprøver en merge på ux/fase-1, FØR den committes.
#
# Findes fordi checklisten blev kørt fem gange i hånden 2026-08-17, og fordi to af
# punkterne kun fangede noget dén gang de blev kørt: baseline-tallet var forkert på
# begge parallelle grene, og en tidligere skødesløs merge i dette repo slettede en hel
# værktøjsmappe uden at nogen opdagede det før længe efter (CLAUDE.md regel 2).
#
# Brug:   ./verify_merge.sh <base-sha>
#   fx    ./verify_merge.sh 44d720e
#
# Kører IKKE selve merge'en og committer ikke. Den siger kun til.

set -uo pipefail
BASE="${1:-}"
FAIL=0

say()  { printf '\n=== %s ===\n' "$1"; }
bad()  { printf '  FEJL: %s\n' "$1"; FAIL=1; }
ok()   { printf '  OK: %s\n' "$1"; }

[ -z "$BASE" ] && { echo "brug: $0 <base-sha>"; exit 2; }

say "1. Konfliktmarkører tilbage i træet?"
# Kun sporede tekstfiler. -I springer binære over, så goldens ikke falsk-rammer.
if git grep -I -n -E '^(<<<<<<< |>>>>>>> |={7}$)' -- . >/dev/null 2>&1; then
  git grep -I -n -E '^(<<<<<<< |>>>>>>> )' -- . | head -20
  bad "konfliktmarkører står stadig i sporede filer"
else
  ok "ingen konfliktmarkører"
fi

say "2. Er filer forsvundet siden $BASE?"
DELETED=$(git diff --diff-filter=D --name-only "$BASE" HEAD 2>/dev/null)
if [ -n "$DELETED" ]; then
  echo "$DELETED" | sed 's/^/    /'
  bad "filer slettet — regel 2. Er det MENT, så skriv det i commit-beskeden"
else
  ok "ingen filer slettet"
fi

say "3. Testtallet, målt efter clean"
./gradlew cleanTestDebugUnitTest testDebugUnitTest >/dev/null 2>&1 \
  || bad "testDebugUnitTest fejlede"
COUNT_LINE=$(./gradlew printTestCount 2>/dev/null | grep -iE 'tests=' | head -1)
echo "  $COUNT_LINE"
MEASURED=$(printf '%s' "$COUNT_LINE" | sed -n 's/.*tests=\([0-9]\+\).*/\1/p')
SUITES=$(printf '%s'  "$COUNT_LINE" | sed -n 's/.*suites=\([0-9]\+\).*/\1/p')
printf '%s' "$COUNT_LINE" | grep -q 'failures=0 errors=0' || bad "der er failures eller errors"
# Et lavt suite-tal betyder en filtreret kørsel, som husreglerne advarer om.
if [ -n "${SUITES:-}" ] && [ "$SUITES" -lt 40 ]; then
  bad "kun $SUITES suites — det ligner en --tests-filtreret kørsel, ikke hele suiten"
else
  ok "${SUITES:-?} suites"
fi

say "4. Stemmer baseline.md med det målte?"
BASELINE=$(grep -oE '^\| [0-9-]+ \| \*\*[0-9]+\*\*' docs/baseline.md | tail -1 | grep -oE '[0-9]+' | tail -1)
echo "  baseline.md siger: ${BASELINE:-<tomt>}   målt: ${MEASURED:-?}"
if [ -z "${BASELINE:-}" ]; then
  bad "sidste række har intet absolut tal — udfyld den med det målte (se filens egen note om +N)"
elif [ "${BASELINE}" != "${MEASURED}" ]; then
  bad "uenige. En grens eget tal er forkert efter merge — ret rækken til det MÅLTE, ikke omvendt"
else
  ok "enige"
fi

say "5. assembleDebug"
./gradlew assembleDebug >/dev/null 2>&1 && ok "grøn" || bad "assembleDebug fejlede"

say "6. verifyDesign — kun hvis runden rører UI"
UI=$(git diff --name-only "$BASE" HEAD -- \
      'app/src/main/java/**/ui/**' 'app/src/main/res/**' 2>/dev/null)
if [ -n "$UI" ]; then
  echo "  UI rørt:"; echo "$UI" | head -8 | sed 's/^/    /'
  ./gradlew verifyDesign >/dev/null 2>&1 && ok "verifyDesign grøn" || bad "verifyDesign fejlede"
  CHANGED_GOLDENS=$(git diff --diff-filter=M --name-only "$BASE" HEAD -- 'app/src/test/screenshots/**')
  if [ -n "$CHANGED_GOLDENS" ]; then
    echo "$CHANGED_GOLDENS" | sed 's/^/    /'
    bad "eksisterende goldens er ÆNDRET. En fornyet golden cementerer fejlen — bevis at det er ment"
  else
    ok "ingen eksisterende golden ændret"
  fi
else
  ok "ingen UI rørt — verifyDesign med rette sprunget over"
fi

say "RESULTAT"
[ "$FAIL" -eq 0 ] && { echo "  Alt grønt. Merge kan committes."; exit 0; }
echo "  Noget fejlede. Ret det før du committer."; exit 1
