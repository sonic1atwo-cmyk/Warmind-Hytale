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
rm -f "$OUT"
# Package like mods the Hytale client already lists (e.g. LivingPatrols): manifest.json as the FIRST entry, no
# directory entries. Our first jar (zip -r) had 13 directory entries and the manifest last, and the client's mods
# screen didn't list it even though the server loaded it.
python3 - "$OUT" <<'PY'
import os, sys, zipfile
out = sys.argv[1]; root = "build/classes"
files = sorted(os.path.relpath(os.path.join(d, f), root).replace(os.sep, "/") for d, _, fs in os.walk(root) for f in fs)
files.remove("manifest.json")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for name in ["manifest.json"] + files:
        z.write(os.path.join(root, name), name)
PY
echo "built $OUT"
