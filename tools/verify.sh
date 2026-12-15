#!/usr/bin/env bash
# Check a built jar before anyone installs it:
#  - manifest.json present, valid, Main class inside the jar
#  - every class is Java 21 bytecode or older
#  - every Hytale method/field/class we reference exists in the given server jar (walks superclasses/interfaces)
# Usage: HYTALE_SERVER_JAR=... tools/verify.sh build/Warmind-x.y.z.jar   -> prints "checked=N bad=0" when clean
set -euo pipefail
JAR=$1; : "${HYTALE_SERVER_JAR:?set HYTALE_SERVER_JAR}"
python3 - "$JAR" "$HYTALE_SERVER_JAR" <<'PY'
import sys, zipfile, json, subprocess, re, tempfile, os, functools
jar, server = sys.argv[1], sys.argv[2]
z = zipfile.ZipFile(jar); bad = []
m = json.loads(z.read("manifest.json")); main = m["Main"].replace(".", "/") + ".class"
if main not in z.namelist(): bad.append("Main class missing: " + main)
for k in ("Group", "Name", "Version", "ServerVersion"):
    if k not in m: bad.append("manifest missing " + k)
tmp = tempfile.mkdtemp(); z.extractall(tmp)
classes = [n for n in z.namelist() if n.endswith(".class")]
for n in classes:
    b = z.read(n)
    if (b[6] << 8 | b[7]) > 65: bad.append(f"{n}: class version {b[6]<<8|b[7]} > 65")
out = subprocess.run(["javap", "-c", "-p", "-cp", tmp] + [c[:-6] for c in classes], capture_output=True, text=True).stdout
refs = set(re.findall(r"// (Method|InterfaceMethod|Field) (com/hypixel/[^\s]+)", out))
refs |= {("Class", c) for c in re.findall(r"// class (com/hypixel/[^\s\"]+)", out)}
@functools.lru_cache(None)
def javap(cls):
    r = subprocess.run(["javap", "-p", "-s", "-cp", server, cls.replace("/", ".")], capture_output=True, text=True)
    return r.stdout if r.returncode == 0 else None
def supers(cls):
    t = javap(cls)
    if not t: return []
    head = t.split("{", 1)[0]
    tail = head.split(cls.split("/")[-1], 1)[-1]
    names = re.findall(r"([a-z][\w]*(?:\.[\w$]+)+)", re.sub(r"<[^<>]*>", "", re.sub(r"<[^<>]*>", "", tail)))
    return [s.replace(".", "/") for s in names if not s.startswith("java.")]
def has(cls, name, desc, seen=None):
    seen = seen or set()
    if cls in seen: return False
    seen.add(cls); t = javap(cls)
    if t is None: return False
    if name == "<init>": name = cls.split("/")[-1].split("$")[-1]
    if re.search(r"[ .]" + re.escape(name) + r"[;(].*\n\s*descriptor: " + re.escape(desc) + r"\n", t): return True
    return any(has(s, name, desc, seen) for s in supers(cls))
n = 0
for kind, ref in sorted(refs):
    n += 1
    if kind == "Class":
        if javap(ref) is None: bad.append("missing class " + ref)
        continue
    cls, rest = ref.split(".", 1); name, desc = rest.split(":", 1); name = name.strip('"')
    if javap(cls) is None: bad.append("missing class " + cls); continue
    if not has(cls, name, desc): bad.append(f"missing {kind.lower()} {cls}.{name}{desc}")
for b_ in bad: print("BAD", b_)
print(f"checked={n} bad={len(bad)}")
sys.exit(1 if bad else 0)
PY
