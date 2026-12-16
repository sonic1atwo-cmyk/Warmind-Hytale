#!/usr/bin/env bash
# Pure-logic tests that need no running game. Build first (tools/build.sh), then run this.
set -euo pipefail
export PYTHONUTF8=1 # reports contain arrows; Windows consoles default to cp1252
cd "$(dirname "$0")/../.."
OUT=$(mktemp -d)
javac --release 21 -nowarn -cp build/classes -d "$OUT" tools/tests/*.java
for t in tools/tests/*Test.java; do n=$(basename "$t" .java); echo "== $n"; java -cp "$OUT:build/classes" "$n"; done
python3 tools/tests/test_analyze.py
python3 tools/tests/test_registration.py
