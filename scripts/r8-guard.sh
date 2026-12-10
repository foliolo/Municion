#!/usr/bin/env bash
# Fails when R8 renamed or removed a class whose name the release app needs at runtime:
#   - navigation routes (every `Route` in NavRoutes.kt): the UI matches the current screen by
#     class name, so an obfuscated route breaks bars, FABs and the banner (specs/r8-release AC4);
#   - WorkManager workers (`*Worker` in shared/src/androidMain): WorkManager persists the class
#     name, so work enqueued by an older version must still resolve after an update (AC5).
#
#   scripts/r8-guard.sh [mapping.txt]   (default: the release mapping of :androidApp)
#
# Exit codes: 0 all names kept, 1 a class was renamed or is missing, 2 nothing to check.
# Sources are resolved from this script's directory, so it runs from any cwd (fastlane included).
# Tests: scripts/test/r8-guard-test.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ROUTES_FILE="$ROOT/shared/src/commonMain/kotlin/al/ahgitdevelopment/municion/ui/navigation/NavRoutes.kt"
WORKERS_DIR="$ROOT/shared/src/androidMain"
MAPPING="${1:-$ROOT/androidApp/build/outputs/mapping/release/mapping.txt}"

fail_setup() {
  echo "r8-guard: $1" >&2
  exit 2
}

[ -f "$MAPPING" ] || fail_setup "no R8 mapping at $MAPPING (build :androidApp:assembleRelease with minify on)"
[ -f "$ROUTES_FILE" ] || fail_setup "no routes file at $ROUTES_FILE"

# Top-level classes whose supertype list names Route, either on the declaration line
# (`data object Login : Route`, annotations in front allowed) or on the line closing the primary
# constructor (`) : Route`).
routes="$(awk '
  /^package / { pkg = $2 }
  /^(@[A-Za-z0-9_.]+(\([^)]*\))? +)*([a-z]+ )*(object|class) [A-Za-z0-9_]+/ {
    match($0, /(object|class) [A-Za-z0-9_]+/)
    cur = substr($0, RSTART, RLENGTH)
    sub(/^(object|class) /, "", cur)
  }
  cur != "" && /:[^:]*[^A-Za-z0-9_]Route([^A-Za-z0-9_]|$)/ { print pkg "." cur; cur = "" }
' "$ROUTES_FILE")"

# Concrete top-level `*Worker` classes of the Android source set.
workers="$(find "$WORKERS_DIR" -name '*.kt' -exec awk '
  FNR == 1 { pkg = "" }
  /^package / { pkg = $2 }
  /^(internal |open )?class [A-Za-z0-9_]+Worker([^A-Za-z0-9_]|$)/ {
    match($0, /class [A-Za-z0-9_]+Worker/)
    name = substr($0, RSTART + 6, RLENGTH - 6)
    print pkg "." name
  }
' {} + 2>/dev/null || true)"

[ -n "$routes" ] || fail_setup "read no route from $ROUTES_FILE; the parser no longer matches it"
[ -n "$workers" ] || fail_setup "read no worker under $WORKERS_DIR; the parser no longer matches them"

problems=0
check() {
  # $1 = kind, $2 = original class name. Class lines of an R8 mapping: `original -> obfuscated:`.
  local kind="$1" class="$2" target
  target="$(awk -v c="$class" '/^[^ \t#]/ && $1 == c && $2 == "->" { t = $3; sub(/:$/, "", t); print t; exit }' "$MAPPING")"
  if [ -z "$target" ]; then
    echo "r8-guard: $kind $class is missing from the mapping (removed or merged by R8)" >&2
    problems=$((problems + 1))
  elif [ "$target" != "$class" ]; then
    echo "r8-guard: $kind $class was renamed to $target" >&2
    problems=$((problems + 1))
  fi
}

for class in $routes; do check route "$class"; done
for class in $workers; do check worker "$class"; done

if [ "$problems" -gt 0 ]; then
  echo "r8-guard: FAILED — $problems class(es) lost their name in $MAPPING; fix the keep rules before uploading" >&2
  exit 1
fi
echo "r8-guard: OK — $(echo "$routes" | wc -l | tr -d ' ') routes and $(echo "$workers" | wc -l | tr -d ' ') workers keep their names in $MAPPING"
