#!/usr/bin/env bash
# Tests for scripts/r8-guard.sh (specs/r8-release, AC7).
#
#   scripts/test/r8-guard-test.sh
#
# The mapping cases run a copy of the guard inside a throwaway checkout built from the synthetic
# sources in fixtures/checkout/, so they do not change when the app gains a route or a worker. One
# case runs the guard on the real sources to prove it still reads them. Exits non-zero if any case
# does not behave as expected. R8_GUARD overrides the guard under test.
set -u

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
FIXTURES="$ROOT/scripts/test/r8-guard/fixtures"
MAPPINGS="$FIXTURES/mappings"
GUARD="${R8_GUARD:-$ROOT/scripts/r8-guard.sh}"
ROUTES_REL="shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/ui/navigation"
WORKERS_REL="shared/src/androidMain/kotlin/al/ahgitdevelopment/municion/data/sync"
failures=0

# check <name> <ok|fail|exit code> <text the output must contain, or ""> <cwd> <guard> [mapping]
check() {
  local name="$1" expect="$2" needle="$3" cwd="$4" guard="$5" out rc pass=1
  shift 5
  out="$(cd "$cwd" && "$guard" "$@" 2>&1)"
  rc=$?
  case "$expect" in
    ok) [ "$rc" -eq 0 ] || pass=0 ;;
    fail) [ "$rc" -ne 0 ] || pass=0 ;;
    *) [ "$rc" -eq "$expect" ] || pass=0 ;;
  esac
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

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

# new_checkout <dir>: the guard under test plus the fixture sources, laid out like the repository.
new_checkout() {
  mkdir -p "$1/scripts" "$1/androidApp/fastlane"
  cp "$GUARD" "$1/scripts/r8-guard.sh"
  cp -R "$FIXTURES/checkout/." "$1/"
}

FAKE="$WORK/checkout"
new_checkout "$FAKE"
G="$FAKE/scripts/r8-guard.sh"

# Passing case and the guard's own failure cases.
check "intact mapping passes" ok "" "$FAKE" "$G" "$MAPPINGS/intact.txt"
check "renamed route fails" fail "route al.ahgitdevelopment.municion.ui.navigation.ItemForm" "$FAKE" "$G" \
  "$MAPPINGS/route-renamed.txt"
check "renamed one-line annotated route fails" fail "route al.ahgitdevelopment.municion.ui.navigation.Profile" \
  "$FAKE" "$G" "$MAPPINGS/annotated-route-renamed.txt"
check "missing worker fails" fail "worker al.ahgitdevelopment.municion.data.sync.PurgeWorker" "$FAKE" "$G" \
  "$MAPPINGS/worker-missing.txt"
check "missing mapping fails" fail "$MAPPINGS/absent.txt" "$FAKE" "$G" "$MAPPINGS/absent.txt"

# Sources resolve from the guard's directory, not from the cwd (fastlane runs it from androidApp/fastlane).
cp "$MAPPINGS/intact.txt" "$FAKE/intact.txt"
check "runs from another cwd" ok "" "/" "$G" "$MAPPINGS/intact.txt"
check "relative mapping from androidApp/fastlane" ok "" "$FAKE/androidApp/fastlane" "$G" "../../intact.txt"

# A guard that reads no route or no worker must fail, not pass with nothing checked.
NO_ROUTES="$WORK/no-routes"
new_checkout "$NO_ROUTES"
printf 'package al.ahgitdevelopment.municion.ui.navigation\n\nsealed interface Route\n' > "$NO_ROUTES/$ROUTES_REL/NavRoutes.kt"
check "no route read fails" 2 "read no route" "/" "$NO_ROUTES/scripts/r8-guard.sh" "$MAPPINGS/intact.txt"
NO_WORKERS="$WORK/no-workers"
new_checkout "$NO_WORKERS"
rm -f "$NO_WORKERS/$WORKERS_REL/"*.kt
check "no worker read fails" 2 "read no worker" "/" "$NO_WORKERS/scripts/r8-guard.sh" "$MAPPINGS/intact.txt"

# The real sources still parse: with an empty mapping every route and worker is missing (exit 1),
# whereas reading none of them would be a setup error (exit 2).
: > "$WORK/empty-mapping.txt"
check "real sources: reads the routes" 1 "r8-guard: route al.ahgitdevelopment.municion.ui.navigation." \
  "$ROOT" "$GUARD" "$WORK/empty-mapping.txt"
check "real sources: reads the workers" 1 "r8-guard: worker al.ahgitdevelopment.municion.data.sync." \
  "$ROOT" "$GUARD" "$WORK/empty-mapping.txt"

echo "---"
if [ "$failures" -eq 0 ]; then
  echo "r8-guard-test: all cases passed"
else
  echo "r8-guard-test: $failures case(s) failed"
fi
[ "$failures" -eq 0 ]
