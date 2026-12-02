#!/usr/bin/env bash
# AdminGen generate.sh - same as generate.ps1 for Git Bash / macOS / Linux.
set -euo pipefail
cd "$(dirname "$0")"

SHOWCASE="${1:-all}"
TEMPLATES="${2:-}"
OUTPUT="${3:-}"
HANDWRITTEN="${4:-}"

if [[ ! -f lib/freemarker-2.3.35.jar ]]; then
  echo "Missing lib/freemarker-2.3.35.jar" >&2
  exit 1
fi

JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/javac}"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/java}"
JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"

case "$SHOWCASE" in
  *.xml|all|library|student-office|event-ticketing) ;;
  *) echo "Unknown showcase '$SHOWCASE'. Use: all, library, student-office, event-ticketing, or a .xml model path." >&2
     exit 1 ;;
esac

# The generator uses Java 17 language features (switch expressions, pattern matching).
# "javac 1.8.0_504" -> 8, "javac 21.0.10" -> 21
JAVAC_MAJOR=""
if [[ "$("$JAVAC" -version 2>&1)" =~ javac\ (1\.)?([0-9]+) ]]; then
  JAVAC_MAJOR="${BASH_REMATCH[2]}"
fi
if [[ -n "$JAVAC_MAJOR" && "$JAVAC_MAJOR" -lt 17 ]]; then
  echo "JDK 17+ required, found javac $JAVAC_MAJOR ($JAVAC). Set JAVA_HOME to a JDK 17+." >&2
  exit 1
fi

mkdir -p out
echo "==> Compiling generator..."
# shellcheck disable=SC2046
"$JAVAC" -encoding UTF-8 -cp lib/freemarker-2.3.35.jar -d out $(find src -name '*.java')

SEP=':'
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
esac
CP="out${SEP}lib/freemarker-2.3.35.jar"

run_one() {
  local xml="$1" templates="$2" outdir="$3" hw="${4:-}"
  echo "==> Generating $xml -> $outdir"
  if [[ -n "$hw" ]]; then
    "$JAVA" -cp "$CP" admingen.Generator "$xml" "$templates" "$outdir" "$hw"
  else
    "$JAVA" -cp "$CP" admingen.Generator "$xml" "$templates" "$outdir"
  fi
}

if [[ "$SHOWCASE" == *.xml ]]; then
  TEMPLATES="${TEMPLATES:-templates}"
  OUTPUT="${OUTPUT:-generated/from-magicdraw}"
  run_one "$SHOWCASE" "$TEMPLATES" "$OUTPUT" "${HANDWRITTEN}"
else
  targets=("$SHOWCASE")
  if [[ "$SHOWCASE" == "all" ]]; then
    targets=(library student-office event-ticketing)
  fi
  for name in "${targets[@]}"; do
    run_one "models/${name}.xml" templates "generated/${name}" "handwritten/${name}"
  done
  echo "==> Generating AdminGen hub ..."
  "$JAVA" -cp "$CP" admingen.HubGenerator templates models generated/hub
  echo "Done. ./run.ps1  (or start the backends and generated/hub)"
fi
