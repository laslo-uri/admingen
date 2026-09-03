#!/usr/bin/env bash
# AdminGen generate.sh — same as generate.ps1 for Git Bash / macOS / Linux.
set -euo pipefail
cd "$(dirname "$0")"

SHOWCASE="${1:-all}"
TEMPLATES="${2:-}"
OUTPUT="${3:-}"
HANDWRITTEN="${4:-}"

if [[ ! -f lib/freemarker-2.3.32.jar ]]; then
  echo "Missing lib/freemarker-2.3.32.jar" >&2
  exit 1
fi

JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/javac}"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/java}"
JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"

mkdir -p out
echo "==> Compiling generator..."
# shellcheck disable=SC2046
"$JAVAC" -encoding UTF-8 -cp lib/freemarker-2.3.32.jar -d out $(find src -name '*.java')

SEP=':'
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
esac
CP="out${SEP}lib/freemarker-2.3.32.jar"

run_one() {
  local xml="$1" outdir="$2" hw="${3:-}"
  echo "==> Generating $xml -> $outdir"
  "$JAVA" -cp "$CP" admingen.Generator "$xml" templates "$outdir" $hw
}

if [[ "$SHOWCASE" == *.xml ]]; then
  TEMPLATES="${TEMPLATES:-templates}"
  OUTPUT="${OUTPUT:-generated/from-magicdraw}"
  run_one "$SHOWCASE" "$OUTPUT" "${HANDWRITTEN}"
else
  targets=("$SHOWCASE")
  if [[ "$SHOWCASE" == "all" ]]; then
    targets=(library student-office event-ticketing)
  fi
  for name in "${targets[@]}"; do
    run_one "models/${name}.xml" "generated/${name}" "handwritten/${name}"
  done
  echo "==> Generating AdminGen hub ..."
  "$JAVA" -cp "$CP" admingen.HubGenerator templates models generated/hub
  echo "Done. ./run.ps1  (or start the backends and generated/hub)"
fi
