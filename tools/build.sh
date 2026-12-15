#!/usr/bin/env bash
# Build the Warmind plugin jar with JDK 21 (--release 21; Hytale's Java 25 runtime loads it).
# Needs the server jar: HYTALE_SERVER_JAR=/path/to/HytaleServer.jar tools/build.sh
set -euo pipefail
cd "$(dirname "$0")/.."
: "${HYTALE_SERVER_JAR:?set HYTALE_SERVER_JAR to the path of HytaleServer.jar}"
VERSION=$(python3 -c 'import json;print(json.load(open("plugin/src/main/resources/manifest.json"))["Version"])')
mkdir -p build
CJ=build/HytaleServer-compile21.jar
if [ ! -f "$CJ" ] || [ "$HYTALE_SERVER_JAR" -nt "$CJ" ]; then python3 tools/make-compile-jar.py "$HYTALE_SERVER_JAR" "$CJ"; fi
rm -rf build/classes && mkdir -p build/classes
javac --release 21 -nowarn -encoding UTF-8 -cp "$CJ" -d build/classes $(find plugin/src/main/java -name '*.java')
cp -r plugin/src/main/resources/. build/classes/
OUT="build/Warmind-$VERSION.jar"
rm -f "$OUT"; (cd build/classes && zip -q -r -X "../$(basename "$OUT")" .)
echo "built $OUT"
