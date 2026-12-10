#!/usr/bin/env bash
# Tests for scripts/r8-guard.sh (specs/r8-release, AC7) against small synthetic mapping excerpts.
#
#   scripts/test/r8-guard-test.sh
#
# Exits non-zero if any case does not behave as expected. R8_GUARD overrides the guard under test.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
FIXTURES="$ROOT/scripts/test/r8-guard/fixtures"
GUARD="${R8_GUARD:-$ROOT/scripts/r8-guard.sh}"
ROUTES_REL="shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/ui/navigation"
WORKERS_REL="shared/src/androidMain/kotlin/al/ahgitdevelopment/municion/data/sync"
failures=0

# check <name> <ok|fail> <text the output must contain, or ""> <cwd> <guard> [mapping]
check() {
  local name="$1" expect="$2" needle="$3" cwd="$4" guard="$5" out rc pass=1
  shift 5
  out="$(cd "$cwd" && "$guard" "$@" 2>&1)"
  rc=$?
  if [ "$expect" = ok ] && [ "$rc" -ne 0 ]; then pass=0; fi
  if [ "$expect" = fail ] && [ "$rc" -eq 0 ]; then pass=0; fi
  # A failure must come from the guard and name the culprit, not from a missing or broken script.
  if [ "$rc" -eq 126 ] || [ "$rc" -eq 127 ]; then pass=0; fi
  if [ -n "$needle" ] && ! grep -qF -- "$needle" <<<"$out"; then pass=0; fi
  if [ "$pass" -eq 1 ]; then
    echo "PASS  $name (exit $rc)"
  else
    echo "FAIL  $name (exit $rc)"
    printf '%s\n' "$out" | sed 's/^/      /'
    failures=$((failures + 1))
  fi
}

# Passing case and the guard's own failure cases.
check "intact mapping passes" ok "" "$ROOT" "$GUARD" "$FIXTURES/intact.txt"
check "renamed route fails" fail "ui.navigation.Compras" "$ROOT" "$GUARD" "$FIXTURES/route-renamed.txt"
check "missing worker fails" fail "TombstoneCleanupWorker" "$ROOT" "$GUARD" "$FIXTURES/worker-missing.txt"
check "missing mapping fails" fail "$FIXTURES/absent.txt" "$ROOT" "$GUARD" "$FIXTURES/absent.txt"

# Sources resolve from the guard's directory, not from the cwd (fastlane runs it from androidApp/fastlane).
check "runs from another cwd" ok "" "/" "$GUARD" "$FIXTURES/intact.txt"
check "relative mapping from androidApp/fastlane" ok "" "$ROOT/androidApp/fastlane" "$GUARD" \
  "../../scripts/test/r8-guard/fixtures/intact.txt"

# A guard that reads no route or no worker must fail, not pass with nothing checked: run a copy of it
# inside a fake checkout whose sources have none.
FAKE="$(mktemp -d)"
trap 'rm -rf "$FAKE"' EXIT
mkdir -p "$FAKE/scripts" "$FAKE/$ROUTES_REL" "$FAKE/$WORKERS_REL"
cp "$GUARD" "$FAKE/scripts/r8-guard.sh"
printf 'package al.ahgitdevelopment.municion.ui.navigation\n\nsealed interface Route\n' > "$FAKE/$ROUTES_REL/NavRoutes.kt"
cp "$ROOT/$WORKERS_REL/"*Worker.kt "$FAKE/$WORKERS_REL/"
check "no route read fails" fail "route" "/" "$FAKE/scripts/r8-guard.sh" "$FIXTURES/intact.txt"
cp "$ROOT/$ROUTES_REL/NavRoutes.kt" "$FAKE/$ROUTES_REL/"
rm -f "$FAKE/$WORKERS_REL/"*Worker.kt
check "no worker read fails" fail "worker" "/" "$FAKE/scripts/r8-guard.sh" "$FIXTURES/intact.txt"

echo "---"
if [ "$failures" -eq 0 ]; then
  echo "r8-guard-test: all cases passed"
else
  echo "r8-guard-test: $failures case(s) failed"
fi
[ "$failures" -eq 0 ]
